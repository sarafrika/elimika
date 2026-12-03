package apps.sarafrika.elimika.student.service.impl;

import apps.sarafrika.elimika.shared.exceptions.DuplicateResourceException;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.spi.MinorLearnerLookupService;
import apps.sarafrika.elimika.student.dto.ChildPasswordResetRequestDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianChildRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkRequest;
import apps.sarafrika.elimika.student.dto.StudentDTO;
import apps.sarafrika.elimika.student.model.Student;
import apps.sarafrika.elimika.student.model.StudentGuardianLink;
import apps.sarafrika.elimika.student.repository.StudentGuardianLinkRepository;
import apps.sarafrika.elimika.student.repository.StudentRepository;
import apps.sarafrika.elimika.student.service.GuardianAccessService;
import apps.sarafrika.elimika.student.service.GuardianChildService;
import apps.sarafrika.elimika.student.service.StudentService;
import apps.sarafrika.elimika.student.util.enums.GuardianLinkStatus;
import apps.sarafrika.elimika.student.util.enums.GuardianRelationshipType;
import apps.sarafrika.elimika.student.util.enums.GuardianShareScope;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService.LearnerSignIn;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService.ManagedLearnerAccount;
import apps.sarafrika.elimika.tenancy.spi.UserLookupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuardianChildServiceImpl implements GuardianChildService {

    private static final Set<GuardianRelationshipType> CHILD_RELATIONSHIPS =
            EnumSet.of(GuardianRelationshipType.PARENT, GuardianRelationshipType.GUARDIAN);

    private final ManagedLearnerAccountService managedLearnerAccountService;
    private final StudentService studentService;
    private final GuardianAccessService guardianAccessService;
    private final StudentRepository studentRepository;
    private final StudentGuardianLinkRepository guardianLinkRepository;
    private final UserLookupService userLookupService;

    @Override
    @Transactional
    public GuardianStudentLinkDTO addChild(UUID guardianUserUuid, GuardianChildRequestDTO request) {
        if (!CHILD_RELATIONSHIPS.contains(request.relationshipType())) {
            throw new IllegalArgumentException("Relationship must be PARENT or GUARDIAN");
        }
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        if (ageOn(request.dob(), today) >= MinorLearnerLookupService.AGE_OF_MAJORITY) {
            throw new IllegalArgumentException("Learners aged %d or over need their own account. Ask them to invite you as a guardian."
                    .formatted(MinorLearnerLookupService.AGE_OF_MAJORITY));
        }
        // An unknown date of birth counts as an adult, as it does for learners.
        userLookupService.getUserDateOfBirth(guardianUserUuid)
                .filter(dob -> ageOn(dob, today) < MinorLearnerLookupService.AGE_OF_MAJORITY)
                .ifPresent(dob -> {
                    throw new IllegalArgumentException("A guardian must be at least %d years old."
                            .formatted(MinorLearnerLookupService.AGE_OF_MAJORITY));
                });
        requireNotAlreadyAdded(guardianUserUuid, request);

        UUID childUserUuid = managedLearnerAccountService.createManagedLearnerAccount(new ManagedLearnerAccount(
                request.firstName(), request.middleName(), request.lastName(), request.dob(), request.gender()));

        // createStudent applies the learner age gate and grants the child the student domain.
        StudentDTO student = studentService.createStudent(new StudentDTO(null, childUserUuid, null, null,
                null, null, null, null, null, null, null, null, null, null));

        // The database trigger derives full_name on insert, but this transaction still holds the entity without it.
        studentRepository.findByUuid(student.uuid())
                .ifPresent(saved -> saved.setFullName(fullName(request)));

        GuardianStudentLinkDTO link = guardianAccessService.createOrUpdateLink(new GuardianStudentLinkRequest(
                student.uuid(), guardianUserUuid, request.relationshipType(), GuardianShareScope.FULL, true,
                null), guardianUserUuid);
        log.info("Guardian {} added managed learner {}", guardianUserUuid, student.uuid());
        return link;
    }

    /** Not transactional: the account service creates the Keycloak account, then commits on its own. */
    @Override
    public ChildSignInDTO setUpChildSignIn(UUID guardianUserUuid, UUID studentUuid, ChildSignInRequestDTO request) {
        LearnerSignIn signIn = managedLearnerAccountService.setUpSignIn(childUserUuid(studentUuid), guardianUserUuid,
                request.email(), request.password());
        log.info("Guardian {} set up sign-in for learner {}", guardianUserUuid, studentUuid);
        return new ChildSignInDTO(studentUuid, signIn.status(), signIn.email());
    }

    @Override
    public ChildSignInDTO resendChildEmailConfirmation(UUID studentUuid) {
        LearnerSignIn signIn = managedLearnerAccountService.resendEmailConfirmation(childUserUuid(studentUuid));
        return new ChildSignInDTO(studentUuid, signIn.status(), signIn.email());
    }

    @Override
    public ChildSignInDTO resetChildPassword(UUID guardianUserUuid, UUID studentUuid,
                                             ChildPasswordResetRequestDTO request) {
        LearnerSignIn signIn = managedLearnerAccountService.resetPassword(childUserUuid(studentUuid),
                request.password());
        log.info("Guardian {} reset the password of learner {}", guardianUserUuid, studentUuid);
        return new ChildSignInDTO(studentUuid, signIn.status(), signIn.email());
    }

    private UUID childUserUuid(UUID studentUuid) {
        return studentRepository.findByUuid(studentUuid)
                .map(Student::getUserUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
    }

    /** Guards against a double submit: the same name and date of birth among the guardian's linked learners. */
    private void requireNotAlreadyAdded(UUID guardianUserUuid, GuardianChildRequestDTO request) {
        List<UUID> studentUuids = guardianLinkRepository.findByGuardianUserUuidAndStatusIn(guardianUserUuid,
                        EnumSet.of(GuardianLinkStatus.ACTIVE, GuardianLinkStatus.PENDING)).stream()
                .map(StudentGuardianLink::getStudentUuid)
                .toList();
        if (studentUuids.isEmpty()) {
            return;
        }
        String name = normaliseName(request.firstName() + " " + request.lastName());
        boolean duplicate = studentRepository.findByUuidIn(studentUuids).stream()
                .map(Student::getUserUuid)
                .filter(Objects::nonNull)
                .anyMatch(userUuid -> request.dob().equals(userLookupService.getUserDateOfBirth(userUuid).orElse(null))
                        && userLookupService.getUserFullName(userUuid).map(GuardianChildServiceImpl::normaliseName)
                        .filter(name::equals).isPresent());
        if (duplicate) {
            throw new DuplicateResourceException("You have already added this child.");
        }
    }

    /** Same shape as {@code generate_student_full_name_from_user}. */
    private static String fullName(GuardianChildRequestDTO request) {
        String middle = request.middleName() == null || request.middleName().isBlank()
                ? "" : " " + request.middleName().trim();
        return request.firstName().trim() + middle + " " + request.lastName().trim();
    }

    private static int ageOn(LocalDate dob, LocalDate date) {
        return Period.between(dob, date).getYears();
    }

    private static String normaliseName(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
