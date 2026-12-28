package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.dto.CourseAssessmentPolicyDTO;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessmentPolicy;
import apps.sarafrika.elimika.course.repository.CourseAssessmentPolicyRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.util.enums.SelectedAttempt;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.AttendanceMethod;
import apps.sarafrika.elimika.course.util.enums.CompetencyVerificationMode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * A course's assessment policy with its defaults filled in. The pass mark lives on the course row;
 * the rest on {@code course_assessment_policies}, absent until first saved. The defaults enforce
 * nothing beyond the pass mark: no attendance gate, must-pass tasks block the result, unlimited
 * attempts, latest attempt stands, no cap, two decimal places, no late penalty, sessions counted
 * alike with half credit when late, attendance left out when every session is excused.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class CourseAssessmentPolicies {

    private static final BigDecimal NO_CAP = new BigDecimal("100.00");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal DEFAULT_LATE_CREDIT = new BigDecimal("50.00");
    public static final String DEFAULT_CERTIFICATE_TITLE = "Certificate of completion";
    public static final String DEFAULT_CERTIFICATE_STATEMENT = "has successfully completed the course";

    private final CourseAssessmentPolicyRepository policyRepository;
    private final CourseRepository courseRepository;

    /** The policy as the gradebook applies it. */
    public record Effective(BigDecimal passMarkPercentage, BigDecimal minimumAttendancePercentage,
                            MandatoryTaskFailure mandatoryTaskFailure, Integer maxAttempts,
                            SelectedAttempt selectedAttempt, BigDecimal reassessmentCapPercentage,
                            MissingWorkRule missingRequiredTask, OptionalWorkRule optionalTaskWithoutScore,
                            MandatoryTaskFailure mandatoryCriterionFailure,
                            int decimalPlaces, BigDecimal latePenaltyPoints, AttendanceMethod attendanceMethod,
                            BigDecimal lateCreditPercentage, AllExcusedRule allExcused) {
        /** The rule a component applies to a required task with no score: its own, else the policy's. */
        public MissingWorkRule missingWorkFor(CourseAssessment assessment) {
            MissingWorkRule own = assessment == null ? null : assessment.getMissingWork();
            return own == null || own == MissingWorkRule.INHERIT ? missingRequiredTask : own;
        }

        /** The rule a component applies to an optional task with no score: its own, else the policy's. */
        public OptionalWorkRule optionalWorkFor(CourseAssessment assessment) {
            OptionalWorkRule own = assessment == null ? null : assessment.getOptionalWork();
            return own == null || own == OptionalWorkRule.INHERIT ? optionalTaskWithoutScore : own;
        }

        /** The pass mark a component is held to: its own, else the course's; null means no gate. */
        public BigDecimal componentPassMark(BigDecimal componentPassMark) {
            return componentPassMark != null ? componentPassMark : passMarkPercentage;
        }

        /** The pass mark a task is held to: its own, else the course's; null means no gate. */
        public BigDecimal taskPassMark(BigDecimal lineItemPassMark) {
            return lineItemPassMark != null ? lineItemPassMark : passMarkPercentage;
        }

        public boolean capsReassessments() {
            return reassessmentCapPercentage != null && reassessmentCapPercentage.compareTo(NO_CAP) < 0;
        }

        public boolean penalisesLateWork() {
            return latePenaltyPoints != null && latePenaltyPoints.signum() > 0;
        }

        /** A percentage rounded to the policy's decimal places, kept at scale 2 for storage. */
        public BigDecimal round(BigDecimal percentage) {
            return percentage == null ? null : percentage.setScale(decimalPlaces, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
        }

        /** The share of a session a late arrival earns, 0 to 1. */
        public BigDecimal lateCreditFraction() {
            BigDecimal credit = lateCreditPercentage == null ? DEFAULT_LATE_CREDIT : lateCreditPercentage;
            return credit.divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP);
        }
    }

    @Transactional(readOnly = true)
    public Effective effective(UUID courseUuid) {
        BigDecimal passMark = courseRepository.findByUuid(courseUuid).map(Course::getPassMark).orElse(null);
        return stored(courseUuid)
                .map(policy -> new Effective(passMark, policy.getMinimumAttendancePercentage(),
                        policy.getMandatoryTaskFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : policy.getMandatoryTaskFailure(),
                        policy.getMaxAttempts(),
                        policy.getSelectedAttempt() == null ? SelectedAttempt.LATEST : policy.getSelectedAttempt(),
                        policy.getReassessmentCapPercentage() == null ? NO_CAP : policy.getReassessmentCapPercentage(),
                        policy.getMissingRequiredTask() == null ? MissingWorkRule.HOLD_INCOMPLETE : policy.getMissingRequiredTask(),
                        policy.getOptionalTaskWithoutScore() == null ? OptionalWorkRule.LEAVE_OUT : policy.getOptionalTaskWithoutScore(),
                        policy.getMandatoryCriterionFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : policy.getMandatoryCriterionFailure(),
                        policy.getDecimalPlaces() == null ? 2 : policy.getDecimalPlaces(),
                        policy.getLatePenaltyPoints() == null ? BigDecimal.ZERO : policy.getLatePenaltyPoints(),
                        policy.getAttendanceMethod() == null ? AttendanceMethod.SESSIONS : policy.getAttendanceMethod(),
                        policy.getLateCreditPercentage() == null ? DEFAULT_LATE_CREDIT : policy.getLateCreditPercentage(),
                        policy.getAllExcused() == null ? AllExcusedRule.LEAVE_OUT : policy.getAllExcused()))
                .orElseGet(() -> defaults(passMark));
    }

    /**
     * The course's saved policy. A live course's draft has none of its own (the policy is written to the
     * live course), so a draft reads its live course's.
     */
    private java.util.Optional<CourseAssessmentPolicy> stored(UUID courseUuid) {
        return policyRepository.findByCourseUuid(courseUuid).or(() -> courseRepository.findByUuid(courseUuid)
                .map(Course::getParentCourseUuid)
                .flatMap(policyRepository::findByCourseUuid));
    }

    static Effective defaults(BigDecimal passMark) {
        return new Effective(passMark, null, MandatoryTaskFailure.BLOCK_COMPLETION, null, SelectedAttempt.LATEST, NO_CAP,
                MissingWorkRule.HOLD_INCOMPLETE, OptionalWorkRule.LEAVE_OUT, MandatoryTaskFailure.BLOCK_COMPLETION,
                2, BigDecimal.ZERO, AttendanceMethod.SESSIONS, DEFAULT_LATE_CREDIT, AllExcusedRule.LEAVE_OUT);
    }

    /** Whether a passing result earns a certificate; true until a saved policy says otherwise. */
    @Transactional(readOnly = true)
    public boolean certificateEnabled(UUID courseUuid) {
        return stored(courseUuid)
                .map(policy -> !Boolean.FALSE.equals(policy.getCertificateEnabled()))
                .orElse(true);
    }

    @Transactional(readOnly = true)
    public CourseAssessmentPolicyDTO read(UUID courseUuid) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        return stored(courseUuid)
                .map(policy -> toDto(course, policy, true))
                .orElseGet(() -> {
                    CourseAssessmentPolicy defaults = new CourseAssessmentPolicy();
                    defaults.setCourseUuid(courseUuid);
                    return toDto(course, defaults, false);
                });
    }

    /** Replaces the policy; the pass mark is written to the course. Omitted fields take their defaults. */
    public CourseAssessmentPolicyDTO replace(UUID courseUuid, CourseAssessmentPolicyDTO dto) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        BigDecimal passMark = scale(dto.passMarkPercentage());
        if ((passMark == null && course.getPassMark() != null) || (passMark != null && passMark.compareTo(
                course.getPassMark() == null ? BigDecimal.valueOf(-1) : course.getPassMark()) != 0)) {
            course.setPassMark(passMark);
            courseRepository.save(course);
        }
        CourseAssessmentPolicy policy = policyRepository.findByCourseUuid(courseUuid).orElseGet(CourseAssessmentPolicy::new);
        policy.setCourseUuid(courseUuid);
        policy.setMinimumAttendancePercentage(scale(dto.minimumAttendancePercentage()));
        policy.setMandatoryTaskFailure(dto.mandatoryTaskFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : dto.mandatoryTaskFailure());
        policy.setMaxAttempts(dto.maxAttempts());
        policy.setSelectedAttempt(dto.selectedAttempt() == null ? SelectedAttempt.LATEST : dto.selectedAttempt());
        policy.setReassessmentCapPercentage(dto.reassessmentCapPercentage() == null ? NO_CAP : scale(dto.reassessmentCapPercentage()));
        policy.setMissingRequiredTask(dto.missingRequiredTask() == null || dto.missingRequiredTask() == MissingWorkRule.INHERIT
                ? MissingWorkRule.HOLD_INCOMPLETE : dto.missingRequiredTask());
        policy.setOptionalTaskWithoutScore(dto.optionalTaskWithoutScore() == null || dto.optionalTaskWithoutScore() == OptionalWorkRule.INHERIT
                ? OptionalWorkRule.LEAVE_OUT : dto.optionalTaskWithoutScore());
        policy.setMandatoryCriterionFailure(dto.mandatoryCriterionFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : dto.mandatoryCriterionFailure());
        policy.setDecimalPlaces(dto.decimalPlaces() == null ? 2 : dto.decimalPlaces());
        policy.setLatePenaltyPoints(dto.latePenaltyPoints() == null ? BigDecimal.ZERO.setScale(2) : scale(dto.latePenaltyPoints()));
        policy.setAttendanceMethod(dto.attendanceMethod() == null ? AttendanceMethod.SESSIONS : dto.attendanceMethod());
        policy.setLateCreditPercentage(dto.lateCreditPercentage() == null ? DEFAULT_LATE_CREDIT : scale(dto.lateCreditPercentage()));
        policy.setAllExcused(dto.allExcused() == null ? AllExcusedRule.LEAVE_OUT : dto.allExcused());
        policy.setAllowExemption(dto.allowExemption() == null ? Boolean.TRUE : dto.allowExemption());
        policy.setVerificationMode(dto.verificationMode() == null ? CompetencyVerificationMode.AUTOMATIC : dto.verificationMode());
        policy.setEffectiveFrom(dto.effectiveFrom());
        policy.setWalletRequiresPass(Boolean.TRUE.equals(dto.walletRequiresPass()));
        policy.setCertificateEnabled(dto.certificateEnabled() == null ? Boolean.TRUE : dto.certificateEnabled());
        policy.setCertificateTitle(blankToNull(dto.certificateTitle()));
        policy.setCertificateStatement(blankToNull(dto.certificateStatement()));
        policy.setCertificateSignatoryName(blankToNull(dto.certificateSignatoryName()));
        policy.setCertificateSignatoryRole(blankToNull(dto.certificateSignatoryRole()));
        policy.setCertificateListsCompetencies(dto.certificateListsCompetencies() == null ? Boolean.TRUE : dto.certificateListsCompetencies());
        return toDto(course, policyRepository.saveAndFlush(policy), true);
    }

    private static CourseAssessmentPolicyDTO toDto(Course course, CourseAssessmentPolicy policy, boolean saved) {
        return new CourseAssessmentPolicyDTO(course.getUuid(), course.getPassMark(), policy.getMinimumAttendancePercentage(),
                policy.getMandatoryTaskFailure(), policy.getMaxAttempts(), policy.getSelectedAttempt(),
                policy.getReassessmentCapPercentage(), policy.getMissingRequiredTask(), policy.getOptionalTaskWithoutScore(),
                policy.getMandatoryCriterionFailure(),
                policy.getDecimalPlaces(), policy.getLatePenaltyPoints(), policy.getAttendanceMethod(), policy.getLateCreditPercentage(),
                policy.getAllExcused(), policy.getAllowExemption(), policy.getVerificationMode(), policy.getEffectiveFrom(),
                policy.getWalletRequiresPass(), policy.getCertificateEnabled(),
                policy.getCertificateTitle() == null ? DEFAULT_CERTIFICATE_TITLE : policy.getCertificateTitle(),
                policy.getCertificateStatement() == null ? DEFAULT_CERTIFICATE_STATEMENT : policy.getCertificateStatement(),
                policy.getCertificateSignatoryName(), policy.getCertificateSignatoryRole(), policy.getCertificateListsCompetencies(),
                saved, saved ? policy.getLastModifiedDate() : null);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
