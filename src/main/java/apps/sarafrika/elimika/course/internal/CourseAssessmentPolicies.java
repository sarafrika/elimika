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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * A course's assessment policy with its defaults filled in. The pass mark lives on the course row;
 * the rest on {@code course_assessment_policies}, absent until first saved. The defaults enforce
 * nothing beyond the pass mark: no attendance gate, must-pass tasks block the result, unlimited
 * attempts, latest attempt stands, no cap.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class CourseAssessmentPolicies {

    private static final BigDecimal NO_CAP = new BigDecimal("100.00");

    private final CourseAssessmentPolicyRepository policyRepository;
    private final CourseRepository courseRepository;

    /** The policy as the gradebook applies it. */
    public record Effective(BigDecimal passMarkPercentage, BigDecimal minimumAttendancePercentage,
                            MandatoryTaskFailure mandatoryTaskFailure, Integer maxAttempts,
                            SelectedAttempt selectedAttempt, BigDecimal reassessmentCapPercentage,
                            MissingWorkRule missingRequiredTask, OptionalWorkRule optionalTaskWithoutScore,
                            MandatoryTaskFailure mandatoryCriterionFailure) {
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
    }

    @Transactional(readOnly = true)
    public Effective effective(UUID courseUuid) {
        BigDecimal passMark = courseRepository.findByUuid(courseUuid).map(Course::getPassMark).orElse(null);
        return policyRepository.findByCourseUuid(courseUuid)
                .map(policy -> new Effective(passMark, policy.getMinimumAttendancePercentage(),
                        policy.getMandatoryTaskFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : policy.getMandatoryTaskFailure(),
                        policy.getMaxAttempts(),
                        policy.getSelectedAttempt() == null ? SelectedAttempt.LATEST : policy.getSelectedAttempt(),
                        policy.getReassessmentCapPercentage() == null ? NO_CAP : policy.getReassessmentCapPercentage(),
                        policy.getMissingRequiredTask() == null ? MissingWorkRule.HOLD_INCOMPLETE : policy.getMissingRequiredTask(),
                        policy.getOptionalTaskWithoutScore() == null ? OptionalWorkRule.LEAVE_OUT : policy.getOptionalTaskWithoutScore(),
                        policy.getMandatoryCriterionFailure() == null ? MandatoryTaskFailure.BLOCK_COMPLETION : policy.getMandatoryCriterionFailure()))
                .orElseGet(() -> new Effective(passMark, null, MandatoryTaskFailure.BLOCK_COMPLETION, null, SelectedAttempt.LATEST, NO_CAP,
                        MissingWorkRule.HOLD_INCOMPLETE, OptionalWorkRule.LEAVE_OUT, MandatoryTaskFailure.BLOCK_COMPLETION));
    }

    @Transactional(readOnly = true)
    public CourseAssessmentPolicyDTO read(UUID courseUuid) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        return policyRepository.findByCourseUuid(courseUuid)
                .map(policy -> toDto(course, policy))
                .orElseGet(() -> {
                    Effective defaults = effective(courseUuid);
                    return new CourseAssessmentPolicyDTO(courseUuid, course.getPassMark(), defaults.minimumAttendancePercentage(),
                            defaults.mandatoryTaskFailure(), defaults.maxAttempts(), defaults.selectedAttempt(),
                            defaults.reassessmentCapPercentage(), defaults.missingRequiredTask(), defaults.optionalTaskWithoutScore(),
                            defaults.mandatoryCriterionFailure(), false, null);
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
        return toDto(course, policyRepository.saveAndFlush(policy));
    }

    private static CourseAssessmentPolicyDTO toDto(Course course, CourseAssessmentPolicy policy) {
        return new CourseAssessmentPolicyDTO(course.getUuid(), course.getPassMark(), policy.getMinimumAttendancePercentage(),
                policy.getMandatoryTaskFailure(), policy.getMaxAttempts(), policy.getSelectedAttempt(),
                policy.getReassessmentCapPercentage(), policy.getMissingRequiredTask(), policy.getOptionalTaskWithoutScore(),
                policy.getMandatoryCriterionFailure(), true, policy.getLastModifiedDate());
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}
