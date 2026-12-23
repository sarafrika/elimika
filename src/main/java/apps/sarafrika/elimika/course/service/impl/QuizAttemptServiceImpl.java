package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.utils.GenericSpecificationBuilder;
import apps.sarafrika.elimika.course.dto.QuizAttemptDTO;
import apps.sarafrika.elimika.course.factory.QuizAttemptFactory;
import apps.sarafrika.elimika.course.internal.LearnerAssessmentScope;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.model.QuizAttempt;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.QuizAttemptRepository;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.service.QuizAttemptService;
import apps.sarafrika.elimika.course.service.CourseGradeBookService;
import apps.sarafrika.elimika.course.spi.AssessmentCompletedNotificationRequestedEvent;
import apps.sarafrika.elimika.course.util.enums.AttemptStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class QuizAttemptServiceImpl implements QuizAttemptService {

    private final QuizAttemptRepository quizAttemptRepository;
    private final GenericSpecificationBuilder<QuizAttempt> specificationBuilder;

    private final QuizRepository quizRepository;
    private final CourseGradeBookService courseGradeBookService;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final LearnerAssessmentScope learnerAssessmentScope;
    private final ApplicationEventPublisher eventPublisher;

    private static final String ATTEMPT_NOT_FOUND_TEMPLATE = "Quiz attempt with ID %s not found";

    @Override
    public QuizAttemptDTO createQuizAttempt(QuizAttemptDTO quizAttemptDTO) {
        QuizAttempt attempt = QuizAttemptFactory.toEntity(quizAttemptDTO);

        // Set defaults based on QuizAttemptDTO business logic
        if (attempt.getStatus() == null) {
            attempt.setStatus(AttemptStatus.IN_PROGRESS);
        }
        if (attempt.getStartedAt() == null) {
            attempt.setStartedAt(LocalDateTime.now(ZoneOffset.UTC));
        }

        QuizAttempt savedAttempt = quizAttemptRepository.save(attempt);
        courseGradeBookService.syncQuizAttemptGrade(
                savedAttempt.getQuizUuid(),
                savedAttempt.getEnrollmentUuid(),
                savedAttempt.getScore(),
                savedAttempt.getMaxScore(),
                null,
                savedAttempt.getSubmittedAt(),
                null,
                savedAttempt.getStatus(),
                savedAttempt.getSubmittedAt()
        );
        publishQuizCompletedNotification(savedAttempt, null);
        return QuizAttemptFactory.toDTO(savedAttempt);
    }

    @Override
    @Transactional(readOnly = true)
    public QuizAttemptDTO getQuizAttemptByUuid(UUID uuid) {
        return quizAttemptRepository.findByUuid(uuid)
                .map(QuizAttemptFactory::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ATTEMPT_NOT_FOUND_TEMPLATE, uuid)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuizAttemptDTO> getAllQuizAttempts(Pageable pageable) {
        specificationBuilder.validateSortProperties(QuizAttempt.class, pageable);
        return quizAttemptRepository.findAll(pageable).map(QuizAttemptFactory::toDTO);
    }

    @Override
    public QuizAttemptDTO updateQuizAttempt(UUID uuid, QuizAttemptDTO quizAttemptDTO) {
        QuizAttempt existingAttempt = quizAttemptRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ATTEMPT_NOT_FOUND_TEMPLATE, uuid)));

        AttemptStatus previousStatus = existingAttempt.getStatus();
        updateAttemptFields(existingAttempt, quizAttemptDTO);

        QuizAttempt updatedAttempt = quizAttemptRepository.save(existingAttempt);
        courseGradeBookService.syncQuizAttemptGrade(
                updatedAttempt.getQuizUuid(),
                updatedAttempt.getEnrollmentUuid(),
                updatedAttempt.getScore(),
                updatedAttempt.getMaxScore(),
                null,
                updatedAttempt.getSubmittedAt(),
                null,
                updatedAttempt.getStatus(),
                updatedAttempt.getSubmittedAt()
        );
        if ((previousStatus == null || !previousStatus.isCompleted())
                && updatedAttempt.getStatus() != null
                && updatedAttempt.getStatus().isCompleted()) {
            publishQuizCompletedNotification(updatedAttempt, null);
        }
        return QuizAttemptFactory.toDTO(updatedAttempt);
    }

    @Override
    public void deleteQuizAttempt(UUID uuid) {
        if (!quizAttemptRepository.existsByUuid(uuid)) {
            throw new ResourceNotFoundException(
                    String.format(ATTEMPT_NOT_FOUND_TEMPLATE, uuid));
        }
        quizAttemptRepository.deleteByUuid(uuid);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuizAttemptDTO> search(Map<String, String> searchParams, Pageable pageable) {
        specificationBuilder.validateSortProperties(QuizAttempt.class, pageable);
        Specification<QuizAttempt> spec = specificationBuilder.buildSpecification(
                QuizAttempt.class, searchParams);
        return quizAttemptRepository.findAll(spec, pageable).map(QuizAttemptFactory::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuizAttemptDTO> searchForCaller(Map<String, String> searchParams, Pageable pageable) {
        specificationBuilder.validateSortProperties(QuizAttempt.class, pageable);
        Specification<QuizAttempt> spec = specificationBuilder.buildSpecification(
                QuizAttempt.class, searchParams);
        return quizAttemptRepository
                .findAll(learnerAssessmentScope.restrictToCaller(spec, "enrollmentUuid"), pageable)
                .map(QuizAttemptFactory::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuizAttemptDTO> getAttemptsForQuiz(UUID quizUuid, Pageable pageable) {
        Specification<QuizAttempt> spec = (root, query, cb) -> cb.equal(root.get("quizUuid"), quizUuid);
        return quizAttemptRepository
                .findAll(learnerAssessmentScope.restrictToCaller(spec, "enrollmentUuid"), pageable)
                .map(QuizAttemptFactory::toDTO);
    }

    private void updateAttemptFields(QuizAttempt existingAttempt, QuizAttemptDTO dto) {
        if (dto.enrollmentUuid() != null) {
            existingAttempt.setEnrollmentUuid(dto.enrollmentUuid());
        }
        if (dto.quizUuid() != null) {
            existingAttempt.setQuizUuid(dto.quizUuid());
        }
        if (dto.attemptNumber() != null) {
            existingAttempt.setAttemptNumber(dto.attemptNumber());
        }
        if (dto.startedAt() != null) {
            existingAttempt.setStartedAt(dto.startedAt());
        }
        if (dto.submittedAt() != null) {
            existingAttempt.setSubmittedAt(dto.submittedAt());
        }
        if (dto.timeTakenMinutes() != null) {
            existingAttempt.setTimeTakenMinutes(dto.timeTakenMinutes());
        }
        if (dto.score() != null) {
            existingAttempt.setScore(dto.score());
        }
        if (dto.maxScore() != null) {
            existingAttempt.setMaxScore(dto.maxScore());
        }
        if (dto.percentage() != null) {
            existingAttempt.setPercentage(dto.percentage());
        }
        if (dto.isPassed() != null) {
            existingAttempt.setIsPassed(dto.isPassed());
        }
        if (dto.status() != null) {
            existingAttempt.setStatus(dto.status());
        }
    }

    private void publishQuizCompletedNotification(QuizAttempt attempt, String fallbackTitle) {
        if (attempt.getStatus() == null || !attempt.getStatus().isCompleted()) {
            return;
        }
        if (attempt.getEnrollmentUuid() == null) {
            return;
        }

        CourseEnrollment enrollment = courseEnrollmentRepository.findByUuid(attempt.getEnrollmentUuid()).orElse(null);
        if (enrollment == null || enrollment.getStudentUuid() == null) {
            return;
        }

        String quizTitle = quizRepository.findByUuid(attempt.getQuizUuid())
                .map(quiz -> quiz.getTitle() == null || quiz.getTitle().isBlank() ? null : quiz.getTitle())
                .orElse(fallbackTitle);
        String title = quizTitle == null ? "Quiz" : quizTitle;

        eventPublisher.publishEvent(new AssessmentCompletedNotificationRequestedEvent(
                enrollment.getStudentUuid(),
                enrollment.getCourseUuid(),
                attempt.getEnrollmentUuid(),
                attempt.getQuizUuid(),
                attempt.getUuid(),
                title,
                "quiz"
        ));
    }
}
