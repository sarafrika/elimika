package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.repository.CourseAssessmentScoreRepository;
import apps.sarafrika.elimika.course.model.CourseAssessmentScore;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluation;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemScore;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import apps.sarafrika.elimika.course.util.enums.EnrollmentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Decides a course result once every required item is graded; a pass completes the enrolment. */
@Component
@RequiredArgsConstructor
@Slf4j
public class CourseResultService {

    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemScoreRepository lineItemScoreRepository;
    private final CourseAssessmentLineItemRubricEvaluationRepository rubricEvaluationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final CompetencyAttainmentService competencyAttainmentService;
    private final CourseAssessmentPolicies assessmentPolicies;
    private final CourseAssessmentScoreRepository courseAssessmentScoreRepository;

    public CourseResultStatus decide(CourseEnrollment enrollment, List<CourseAssessment> activeAssessments) {
        CourseResultStatus previous = enrollment.getResultStatus();
        GradingProgress progress = progressOf(enrollment.getUuid(), activeAssessments);
        CourseResultStatus result = resultFor(enrollment, activeAssessments, progress);
        BigDecimal percentage = progress.percentage();
        boolean progressChanged = percentage != null && (enrollment.getProgressPercentage() == null
                || percentage.compareTo(enrollment.getProgressPercentage()) != 0);
        if (percentage != null) {
            enrollment.setProgressPercentage(percentage);
        }
        if (result == previous) {
            if (progressChanged) {
                courseEnrollmentRepository.save(enrollment);
            }
            publishRecalculated(enrollment, result);
            return result;
        }

        enrollment.setResultStatus(result);
        enrollment.setResultDecidedAt(result == CourseResultStatus.IN_PROGRESS ? null : now());
        if (result == CourseResultStatus.PASSED) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            if (enrollment.getCompletionDate() == null) {
                enrollment.setCompletionDate(now());
            }
        } else if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            // A regrade that undoes a pass also undoes the completion it granted.
            enrollment.setStatus(EnrollmentStatus.ACTIVE);
            enrollment.setCompletionDate(null);
        }
        courseEnrollmentRepository.save(enrollment);
        log.info("Course enrolment {} result is now {}", enrollment.getUuid(), result);
        publishRecalculated(enrollment, result);
        return result;
    }

    private void publishRecalculated(CourseEnrollment enrollment, CourseResultStatus result) {
        eventPublisher.publishEvent(new CourseGradeRecalculatedEvent(enrollment.getUuid(), enrollment.getStudentUuid(),
                enrollment.getCourseUuid(), result));
    }

    public BigDecimal passMarkOf(UUID courseUuid) {
        return courseRepository.findByUuid(courseUuid).map(course -> course.getPassMark()).orElse(null);
    }

    private CourseResultStatus resultFor(CourseEnrollment enrollment, List<CourseAssessment> activeAssessments,
                                         GradingProgress progress) {
        if (activeAssessments.isEmpty() || !progress.complete()) {
            return CourseResultStatus.IN_PROGRESS;
        }
        BigDecimal passMark = passMarkOf(enrollment.getCourseUuid());
        BigDecimal finalGrade = enrollment.getFinalGrade();
        if (passMark != null && (finalGrade == null || finalGrade.compareTo(passMark) < 0)) {
            return CourseResultStatus.FAILED;
        }
        CourseAssessmentPolicies.Effective policy = assessmentPolicies.effective(enrollment.getCourseUuid());
        // Excused from every session: attendance is left out (the component has no score), or the result is held.
        if (policy.allExcused() == AllExcusedRule.HOLD_INCOMPLETE && excusedFromEverySession(enrollment, activeAssessments)) {
            return CourseResultStatus.IN_PROGRESS;
        }
        // A must-pass component below its pass mark (its own, else the course's) is a mandatory fail.
        for (CourseAssessment assessment : activeAssessments) {
            BigDecimal componentPassMark = policy.componentPassMark(assessment.getPassMarkPercentage());
            if (!Boolean.TRUE.equals(assessment.getMustPass()) || componentPassMark == null) {
                continue;
            }
            BigDecimal percentage = courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuid(enrollment.getUuid(), assessment.getUuid())
                    .map(CourseAssessmentScore::getPercentage).orElse(null);
            if (percentage == null || percentage.compareTo(componentPassMark) < 0) {
                return CourseResultStatus.FAILED;
            }
        }
        // Attendance gate: the attendance component's percentage must reach the policy's minimum.
        if (policy.minimumAttendancePercentage() != null) {
            boolean attendanceBelow = activeAssessments.stream()
                    .filter(assessment -> Boolean.TRUE.equals(assessment.getSyncClassAttendance()))
                    .map(assessment -> courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuid(enrollment.getUuid(), assessment.getUuid()))
                    .flatMap(java.util.Optional::stream)
                    .map(CourseAssessmentScore::getPercentage)
                    .filter(Objects::nonNull)
                    .anyMatch(percentage -> percentage.compareTo(policy.minimumAttendancePercentage()) < 0);
            if (attendanceBelow) {
                return CourseResultStatus.FAILED;
            }
        }
        // Must-pass tasks: under block_completion one below its pass mark fails the course (zero_task is applied in the aggregation).
        if (policy.mandatoryTaskFailure() == MandatoryTaskFailure.BLOCK_COMPLETION) {
            List<CourseAssessmentLineItem> mustPass = lineItemRepository
                    .findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(activeAssessments.stream().map(CourseAssessment::getUuid).toList())
                    .stream()
                    .filter(item -> !Boolean.FALSE.equals(item.getActive()) && Boolean.TRUE.equals(item.getMandatoryPass()))
                    .toList();
            if (!mustPass.isEmpty()) {
                Map<UUID, CourseAssessmentLineItemScore> scores = lineItemScoreRepository
                        .findByEnrollmentUuidAndLineItemUuidIn(enrollment.getUuid(), mustPass.stream().map(CourseAssessmentLineItem::getUuid).toList())
                        .stream().collect(Collectors.toMap(CourseAssessmentLineItemScore::getLineItemUuid, score -> score));
                for (CourseAssessmentLineItem item : mustPass) {
                    CourseAssessmentLineItemScore score = scores.get(item.getUuid());
                    BigDecimal taskPassMark = policy.taskPassMark(item.getPassMarkPercentage());
                    if (taskPassMark != null && score != null && score.getPercentage() != null && score.getPercentage().compareTo(taskPassMark) < 0) {
                        return CourseResultStatus.FAILED;
                    }
                }
            }
        }
        // A rating below a criterion minimum a task sets holds the course when the policy says so, and always on a
        // must-pass task (zero_task zeroes the other tasks in the aggregation instead).
        {
            List<CourseAssessmentLineItem> items = lineItemRepository
                    .findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(activeAssessments.stream().map(CourseAssessment::getUuid).toList())
                    .stream().filter(item -> !Boolean.FALSE.equals(item.getActive())).toList();
            Set<UUID> gated = items.stream()
                    .filter(item -> policy.mandatoryCriterionFailure() == MandatoryTaskFailure.BLOCK_COMPLETION || Boolean.TRUE.equals(item.getMandatoryPass()))
                    .map(CourseAssessmentLineItem::getUuid).collect(Collectors.toSet());
            if (!gated.isEmpty() && lineItemScoreRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollment.getUuid(), List.copyOf(gated)).stream()
                    .anyMatch(score -> Boolean.TRUE.equals(score.getCriteriaGateFailed()))) {
                return CourseResultStatus.FAILED;
            }
        }
        // The academic grade passes; a competency the course requires that the evidence judged not attained still fails it.
        // One the evidence cannot judge yet (too few tasks mapped or graded) is a configuration gap, not a learner failure.
        return competencyAttainmentService.unattainedRequired(enrollment.getCourseUuid(), enrollment.getUuid()).isEmpty()
                ? CourseResultStatus.PASSED : CourseResultStatus.FAILED;
    }

    /** Every session recorded for the learner on an attendance component is excused, and there is at least one. */
    private boolean excusedFromEverySession(CourseEnrollment enrollment, List<CourseAssessment> activeAssessments) {
        List<UUID> attendanceUuids = activeAssessments.stream()
                .filter(assessment -> Boolean.TRUE.equals(assessment.getSyncClassAttendance()))
                .map(CourseAssessment::getUuid).toList();
        if (attendanceUuids.isEmpty()) {
            return false;
        }
        List<UUID> sessionUuids = lineItemRepository.findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(attendanceUuids).stream()
                .filter(item -> !Boolean.FALSE.equals(item.getActive())).map(CourseAssessmentLineItem::getUuid).toList();
        if (sessionUuids.isEmpty()) {
            return false;
        }
        List<CourseAssessmentLineItemScore> marks = lineItemScoreRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollment.getUuid(), sessionUuids);
        return !marks.isEmpty() && marks.stream().allMatch(mark -> Boolean.TRUE.equals(mark.getExcused()));
    }

    /** Graded required items out of all required items; course progress is this share. */
    private record GradingProgress(int graded, int required, boolean complete) {
        BigDecimal percentage() {
            return required == 0 ? null : BigDecimal.valueOf(graded * 100L)
                    .divide(BigDecimal.valueOf(required), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    private GradingProgress progressOf(UUID enrollmentUuid, List<CourseAssessment> activeAssessments) {
        List<UUID> requiredAssessments = activeAssessments.stream()
                .filter(assessment -> Boolean.TRUE.equals(assessment.getIsRequired()))
                .map(CourseAssessment::getUuid)
                .toList();
        if (requiredAssessments.isEmpty()) {
            return new GradingProgress(0, 0, true);
        }
        Map<UUID, CourseAssessment> byUuid = activeAssessments.stream()
                .collect(Collectors.toMap(CourseAssessment::getUuid, assessment -> assessment));
        CourseAssessmentPolicies.Effective rules = assessmentPolicies.effective(activeAssessments.getFirst().getCourseUuid());
        // Formative tasks are practice and optional tasks may be left out, so neither holds the result; a required task
        // with no score holds it unless its component (or the policy) scores missing work as zero.
        List<CourseAssessmentLineItem> requiredLineItems = lineItemRepository
                .findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(requiredAssessments)
                .stream()
                .filter(item -> !Boolean.FALSE.equals(item.getActive()) && !item.isFormativeTask() && item.isRequiredTask())
                .toList();
        Set<UUID> zeroWhenMissing = requiredLineItems.stream()
                .filter(item -> !Boolean.TRUE.equals(item.getMandatoryPass())
                        && rules.missingWorkFor(byUuid.get(item.getCourseAssessmentUuid())) == MissingWorkRule.SCORE_ZERO)
                .map(CourseAssessmentLineItem::getUuid).collect(Collectors.toSet());
        List<UUID> requiredItems = requiredLineItems.stream().map(CourseAssessmentLineItem::getUuid).toList();
        if (requiredItems.isEmpty()) {
            return new GradingProgress(0, 0, false);
        }
        Set<UUID> graded = lineItemScoreRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, requiredItems)
                .stream()
                .filter(score -> score.getPercentage() != null || Boolean.TRUE.equals(score.getExcused()))
                .map(CourseAssessmentLineItemScore::getLineItemUuid)
                .collect(Collectors.toSet());
        // A rubric-marked item is graded once every one of its rubrics has a completed evaluation.
        Map<UUID, Set<UUID>> completedRubrics = rubricEvaluationRepository
                .findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, requiredItems).stream()
                .filter(evaluation -> evaluation.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED)
                .collect(Collectors.groupingBy(CourseAssessmentLineItemRubricEvaluation::getLineItemUuid,
                        Collectors.mapping(CourseAssessmentLineItemRubricEvaluation::getRubricUuid, Collectors.toSet())));
        Map<UUID, CourseAssessment> assessmentsByUuid = activeAssessments.stream()
                .collect(Collectors.toMap(CourseAssessment::getUuid, assessment -> assessment));
        requiredLineItems.stream()
                .filter(item -> {
                    List<UUID> rubrics = EffectiveRubrics.of(assessmentsByUuid.get(item.getCourseAssessmentUuid()), item);
                    return !rubrics.isEmpty() && completedRubrics.getOrDefault(item.getUuid(), Set.of()).containsAll(rubrics);
                })
                .map(CourseAssessmentLineItem::getUuid)
                .forEach(graded::add);
        graded.retainAll(requiredItems);
        int outstanding = (int) requiredItems.stream().filter(uuid -> !graded.contains(uuid) && !zeroWhenMissing.contains(uuid)).count();
        return new GradingProgress(graded.size(), requiredItems.size(), outstanding == 0);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
