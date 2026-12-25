package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.dto.CourseEnrollmentFeedbackDTO;
import apps.sarafrika.elimika.course.dto.CourseGradeBandDTO;
import apps.sarafrika.elimika.course.internal.LineItemGradedEvent;
import apps.sarafrika.elimika.course.internal.GradeBands;
import apps.sarafrika.elimika.course.model.CourseEnrollmentFeedback;
import apps.sarafrika.elimika.course.model.CourseGradeBand;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentFeedbackRepository;
import apps.sarafrika.elimika.course.repository.CourseGradeBandRepository;
import apps.sarafrika.elimika.course.dto.CourseAssessmentGradeRevisionDTO;
import apps.sarafrika.elimika.course.internal.GradeRevisionRecorder;
import apps.sarafrika.elimika.course.model.CourseAssessmentGradeRevision;
import apps.sarafrika.elimika.course.repository.CourseAssessmentGradeRevisionRepository;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationRowDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationSetDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemScoreDTO;
import apps.sarafrika.elimika.course.dto.CourseGradeBookDTO;
import apps.sarafrika.elimika.course.factory.CourseAssessmentFactory;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemFactory;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemRubricEvaluationFactory;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemRubricEvaluationRowFactory;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemScoreFactory;
import apps.sarafrika.elimika.course.factory.CourseAssessmentScoreFactory;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.internal.CourseResultService;
import apps.sarafrika.elimika.course.internal.EffectiveRubrics;
import apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import java.util.stream.Stream;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
import apps.sarafrika.elimika.course.util.enums.SelectedAttempt;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluation;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluationRow;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemScore;
import apps.sarafrika.elimika.course.model.CourseAssessmentScore;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRowRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.service.CourseGradeBookService;
import apps.sarafrika.elimika.course.util.enums.AttemptStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.AttendanceMethod;
import apps.sarafrika.elimika.course.util.enums.CourseAttendanceStatus;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.spi.ClassDefinitionLookupService;
import apps.sarafrika.elimika.shared.spi.SessionReportLockLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseGradeBookServiceImpl implements CourseGradeBookService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal ATTENDANCE_MAX_SCORE = BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal ATTENDANCE_PRESENT_SCORE = BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal ATTENDANCE_ABSENT_SCORE = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final int DIVISION_SCALE = 4;
    private static final String ASSESSMENT_NOT_FOUND_TEMPLATE = "Course assessment %s was not found in course %s";
    private static final String LINE_ITEM_NOT_FOUND_TEMPLATE = "Gradebook line item %s was not found in assessment %s";
    private static final String ENROLLMENT_NOT_FOUND_TEMPLATE = "Course enrollment %s was not found in course %s";

    private final CourseAssessmentRepository courseAssessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository lineItemCriterionRepository;
    private final CourseAssessmentLineItemEvidenceRepository lineItemEvidenceRepository;
    private final CourseLearningOutcomeRepository learningOutcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository learningOutcomeCompetencyRepository;
    private final CompetencyAttainmentService competencyAttainmentService;
    private final CourseAssessmentLineItemScoreRepository lineItemScoreRepository;
    private final CourseAssessmentScoreRepository courseAssessmentScoreRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final QuizRepository quizRepository;
    private final LessonRepository lessonRepository;
    private final CourseAssessmentLineItemRubricEvaluationRepository rubricEvaluationRepository;
    private final CourseAssessmentLineItemRubricEvaluationRowRepository rubricEvaluationRowRepository;
    private final AssessmentRubricRepository assessmentRubricRepository;
    private final RubricCriteriaRepository rubricCriteriaRepository;
    private final RubricScoringLevelRepository rubricScoringLevelRepository;
    private final ClassDefinitionLookupService classDefinitionLookupService;
    private final CourseResultService courseResultService;
    private final GradeRevisionRecorder gradeRevisionRecorder;
    private final CourseAssessmentGradeRevisionRepository gradeRevisionRepository;
    private final CourseGradeBandRepository gradeBandRepository;
    private final CourseEnrollmentFeedbackRepository enrollmentFeedbackRepository;
    private final ObjectProvider<SessionReportLockLookup> sessionReportLocks;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final OutcomeLinkedRubrics outcomeLinkedRubrics;
    private final CourseAssessmentPolicies assessmentPolicies;

    @Override
    public CourseAssessmentLineItemDTO createLineItem(UUID courseUuid, UUID assessmentUuid, CourseAssessmentLineItemDTO lineItemDTO) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = CourseAssessmentLineItemFactory.toEntity(lineItemDTO);
        lineItem.setCourseAssessmentUuid(assessment.getUuid());
        applyCreateDefaults(lineItem);
        validateLineItem(assessment, courseUuid, lineItem, null);
        // A line item may repeat its component's rubrics; anything else must be linked to an outcome.
        outcomeLinkedRubrics.requireLinked(courseUuid, lineItem.getRubricUuids(), assessment.getRubricUuids());

        CourseAssessmentLineItem savedLineItem = lineItemRepository.save(lineItem);
        if (lineItemDTO.criteria() != null) {
            replaceLineItemCriteria(assessment, savedLineItem, lineItemDTO.criteria());
        }
        if (lineItemDTO.evidence() != null) {
            replaceLineItemEvidence(courseUuid, assessment, savedLineItem, lineItemDTO.evidence());
        }
        mirrorRubricOntoTask(assessment, savedLineItem);
        recalculateAssessmentForCourseEnrollments(courseUuid, assessment.getUuid());
        return lineItemDto(savedLineItem);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssessmentLineItemDTO> getLineItems(UUID courseUuid, UUID assessmentUuid) {
        getAssessmentOrThrow(courseUuid, assessmentUuid);
        return lineItemDtos(lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessmentUuid));
    }

    @Override
    public CourseAssessmentLineItemDTO updateLineItem(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            CourseAssessmentLineItemDTO lineItemDTO
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem existingLineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        Set<UUID> attachedRubricUuids = new HashSet<>(existingLineItem.getRubricUuids());
        attachedRubricUuids.addAll(assessment.getRubricUuids());

        // Validate a transient copy: the checks query the database, and a dirty managed entity would be
        // flushed first, so a refused change (say, a lesson cell another item holds) would surface as a
        // constraint violation instead of the rule that refuses it.
        CourseAssessmentLineItem candidate = new CourseAssessmentLineItem();
        copyLineItemState(existingLineItem, candidate);
        updateLineItemFields(candidate, lineItemDTO);
        if (candidate.getCourseAssessmentUuid() == null) {
            candidate.setCourseAssessmentUuid(assessmentUuid);
        }
        if (candidate.getDisplayOrder() == null) {
            candidate.setDisplayOrder(nextDisplayOrder(assessmentUuid));
        }
        if (candidate.getActive() == null) {
            candidate.setActive(Boolean.TRUE);
        }

        validateLineItem(assessment, courseUuid, candidate, existingLineItem.getUuid());
        outcomeLinkedRubrics.requireLinked(courseUuid, candidate.getRubricUuids(), attachedRubricUuids);

        copyLineItemState(candidate, existingLineItem);
        CourseAssessmentLineItem updatedLineItem = lineItemRepository.save(existingLineItem);
        if (lineItemDTO.criteria() != null) {
            replaceLineItemCriteria(assessment, updatedLineItem, lineItemDTO.criteria());
        } else {
            // The rubric list may have changed under an existing selection; drop rows whose rubric is gone.
            pruneLineItemCriteria(assessment, updatedLineItem);
        }
        if (lineItemDTO.evidence() != null) {
            replaceLineItemEvidence(courseUuid, assessment, updatedLineItem, lineItemDTO.evidence());
        } else {
            pruneLineItemEvidence(assessment, updatedLineItem);
        }
        mirrorRubricOntoTask(assessment, updatedLineItem);
        recalculateAssessmentForCourseEnrollments(courseUuid, assessment.getUuid());
        return lineItemDto(updatedLineItem);
    }

    @Override
    public void deleteLineItem(UUID courseUuid, UUID assessmentUuid, UUID lineItemUuid) {
        getAssessmentOrThrow(courseUuid, assessmentUuid);
        getLineItemOrThrow(assessmentUuid, lineItemUuid);
        lineItemRepository.deleteByUuid(lineItemUuid);
        recalculateAssessmentForCourseEnrollments(courseUuid, assessmentUuid);
    }

    @Override
    public CourseAssessmentLineItemScoreDTO upsertLineItemScore(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid,
            CourseAssessmentLineItemScoreDTO scoreDTO
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        CourseEnrollment enrollment = getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        if (!EffectiveRubrics.of(assessment, lineItem).isEmpty()) {
            throw new IllegalArgumentException("This line item is scored with a rubric; record a rubric evaluation instead of a raw score");
        }
        requireLessonOpen(courseUuid, lineItem, enrollment);

        CourseAssessmentLineItemScore savedScore = saveLineItemScore(
                lineItem,
                enrollmentUuid,
                scoreDTO.score(),
                scoreDTO.maxScore(),
                scoreDTO.comments(),
                scoreDTO.gradedAt(),
                scoreDTO.gradedByUuid(),
                null,
                scoreDTO.submittedAt()
        );
        recalculateAssessmentForEnrollment(enrollmentUuid, assessment);
        recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollmentUuid);
        return CourseAssessmentLineItemScoreFactory.toDTO(savedScore);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssessmentLineItemRubricEvaluationDTO getLineItemRubricEvaluation(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid,
            UUID rubricUuid
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);

        UUID evaluatedRubricUuid = resolveEvaluatedRubric(EffectiveRubrics.of(assessment, lineItem), rubricUuid, false);
        return buildRubricEvaluationDTO(lineItemUuid, enrollmentUuid, evaluatedRubricUuid);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssessmentLineItemRubricEvaluationSetDTO getLineItemRubricEvaluations(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);

        List<UUID> rubricUuids = EffectiveRubrics.of(assessment, lineItem);
        requireRubrics(rubricUuids);
        return buildRubricEvaluationSetDTO(lineItemUuid, enrollmentUuid, rubricUuids);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssessmentGradeRevisionDTO> getLineItemRevisions(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid
    ) {
        getAssessmentOrThrow(courseUuid, assessmentUuid);
        getLineItemOrThrow(assessmentUuid, lineItemUuid);
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        return gradeRevisionRepository.findByLineItemUuidAndEnrollmentUuidOrderByRevisionNumberAsc(lineItemUuid, enrollmentUuid)
                .stream()
                .map(CourseAssessmentGradeRevisionDTO::from)
                .toList();
    }

    @Override
    public CourseAssessmentLineItemRubricEvaluationDTO upsertLineItemRubricEvaluation(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid,
            CourseAssessmentLineItemRubricEvaluationDTO evaluationDTO
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        CourseEnrollment enrollment = getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        requireLessonOpen(courseUuid, lineItem, enrollment);

        List<UUID> rubricUuids = EffectiveRubrics.of(assessment, lineItem);
        UUID rubricUuid = resolveEvaluatedRubric(rubricUuids, evaluationDTO == null ? null : evaluationDTO.rubricUuid(), true);
        saveRubricEvaluation(lineItemUuid, enrollmentUuid, rubricUuid, evaluationDTO);
        settleRubricLineItem(assessment, lineItem, enrollment, rubricUuids);

        return buildRubricEvaluationDTO(lineItemUuid, enrollmentUuid, rubricUuid);
    }

    @Override
    public CourseAssessmentLineItemRubricEvaluationSetDTO upsertLineItemRubricEvaluations(
            UUID courseUuid,
            UUID assessmentUuid,
            UUID lineItemUuid,
            UUID enrollmentUuid,
            CourseAssessmentLineItemRubricEvaluationSetDTO evaluationSetDTO
    ) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        CourseAssessmentLineItem lineItem = getLineItemOrThrow(assessmentUuid, lineItemUuid);
        CourseEnrollment enrollment = getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        requireLessonOpen(courseUuid, lineItem, enrollment);

        List<UUID> rubricUuids = EffectiveRubrics.of(assessment, lineItem);
        requireRubrics(rubricUuids);
        List<CourseAssessmentLineItemRubricEvaluationDTO> evaluations = evaluationSetDTO == null || evaluationSetDTO.evaluations() == null
                ? List.of()
                : evaluationSetDTO.evaluations();
        if (evaluations.isEmpty()) {
            throw new IllegalArgumentException("At least one rubric evaluation is required");
        }
        Map<UUID, CourseAssessmentLineItemRubricEvaluationDTO> evaluationsByRubric = new LinkedHashMap<>();
        for (CourseAssessmentLineItemRubricEvaluationDTO evaluation : evaluations) {
            UUID rubricUuid = resolveEvaluatedRubric(rubricUuids, evaluation.rubricUuid(), true);
            if (evaluationsByRubric.put(rubricUuid, evaluation) != null) {
                throw new IllegalArgumentException("Each rubric can be evaluated only once per save");
            }
        }
        evaluationsByRubric.forEach((rubricUuid, evaluation) ->
                saveRubricEvaluation(lineItemUuid, enrollmentUuid, rubricUuid, evaluation));
        settleRubricLineItem(assessment, lineItem, enrollment, rubricUuids);

        return buildRubricEvaluationSetDTO(lineItemUuid, enrollmentUuid, rubricUuids);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseGradeBookDTO getEnrollmentGradeBook(UUID courseUuid, UUID enrollmentUuid) {
        CourseEnrollment enrollment = getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        // Inactive components and line items count for nothing in the final grade, so they are left out here too.
        List<CourseAssessment> assessments = courseAssessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid)
                .stream()
                .filter(assessment -> !Boolean.FALSE.equals(assessment.getActive()))
                .toList();
        List<UUID> assessmentUuids = assessments.stream()
                .map(CourseAssessment::getUuid)
                .toList();

        List<CourseAssessmentLineItem> lineItems = assessmentUuids.isEmpty()
                ? List.of()
                : lineItemRepository.findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(assessmentUuids)
                .stream()
                .filter(lineItem -> !Boolean.FALSE.equals(lineItem.getActive()))
                .toList();
        Map<UUID, List<CourseAssessmentLineItem>> lineItemsByAssessment = lineItems.stream()
                .collect(Collectors.groupingBy(
                        CourseAssessmentLineItem::getCourseAssessmentUuid,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<UUID> lineItemUuids = lineItems.stream()
                .map(CourseAssessmentLineItem::getUuid)
                .toList();
        Map<UUID, CourseAssessmentLineItemScore> lineItemScoresByItemUuid = lineItemUuids.isEmpty()
                ? Map.of()
                : lineItemScoreRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, lineItemUuids).stream()
                .collect(Collectors.toMap(CourseAssessmentLineItemScore::getLineItemUuid, Function.identity()));

        Map<UUID, CourseAssessmentScore> componentScoresByAssessmentUuid = assessmentUuids.isEmpty()
                ? Map.of()
                : courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuidIn(enrollmentUuid, assessmentUuids).stream()
                .collect(Collectors.toMap(CourseAssessmentScore::getAssessmentUuid, Function.identity()));

        List<CourseGradeBookDTO.ComponentDTO> components = new ArrayList<>();
        BigDecimal configuredWeightPercentage = BigDecimal.ZERO;
        BigDecimal gradedWeightPercentage = BigDecimal.ZERO;
        Map<UUID, CourseAssessmentLineItemDTO> lineItemDtosByUuid = lineItemDtos(lineItemsByAssessment.values().stream()
                .flatMap(List::stream).toList()).stream()
                .collect(Collectors.toMap(CourseAssessmentLineItemDTO::uuid, Function.identity()));

        for (CourseAssessment assessment : assessments) {
            BigDecimal componentWeight = defaultWeight(assessment.getWeightPercentage());
            configuredWeightPercentage = configuredWeightPercentage.add(componentWeight);

            CourseAssessmentScore aggregateScore = componentScoresByAssessmentUuid.get(assessment.getUuid());
            if (aggregateScore != null && aggregateScore.getPercentage() != null) {
                gradedWeightPercentage = gradedWeightPercentage.add(componentWeight);
            }

            List<CourseGradeBookDTO.LineItemEntryDTO> entries = lineItemsByAssessment
                    .getOrDefault(assessment.getUuid(), List.of())
                    .stream()
                    .sorted(Comparator.comparing(CourseAssessmentLineItem::getDisplayOrder, Comparator.nullsLast(Integer::compareTo))
                            .thenComparing(CourseAssessmentLineItem::getCreatedDate, Comparator.nullsLast(LocalDateTime::compareTo)))
                    .map(lineItem -> new CourseGradeBookDTO.LineItemEntryDTO(
                            lineItemDtosByUuid.get(lineItem.getUuid()),
                            CourseAssessmentLineItemScoreFactory.toDTO(lineItemScoresByItemUuid.get(lineItem.getUuid()))
                    ))
                    .toList();

            BigDecimal lineItemWeightTotal = lineItemsByAssessment
                    .getOrDefault(assessment.getUuid(), List.of())
                    .stream()
                    .map(CourseAssessmentLineItem::getWeightPercentage)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            List<CourseAssessmentLineItemScore> gradedScores = lineItemsByAssessment
                    .getOrDefault(assessment.getUuid(), List.of())
                    .stream()
                    .map(lineItem -> lineItemScoresByItemUuid.get(lineItem.getUuid()))
                    .filter(score -> score != null && score.getScore() != null)
                    .toList();

            components.add(new CourseGradeBookDTO.ComponentDTO(
                    CourseAssessmentFactory.toDTO(assessment),
                    CourseAssessmentScoreFactory.toDTO(aggregateScore),
                    lineItemWeightTotal,
                    averageScore(gradedScores),
                    sharedMaxScore(gradedScores),
                    entries
            ));
        }

        return new CourseGradeBookDTO(
                enrollment.getCourseUuid(),
                enrollment.getUuid(),
                enrollment.getFinalGrade(),
                GradeBands.labelFor(gradeBandRepository.findByCourseUuidOrderByMinPercentageDesc(enrollment.getCourseUuid()),
                        enrollment.getFinalGrade()),
                courseResultService.passMarkOf(enrollment.getCourseUuid()),
                enrollment.getResultStatus(),
                enrollmentFeedbackRepository.findFirstByEnrollmentUuidOrderByCreatedDateDescIdDesc(enrollment.getUuid())
                        .map(CourseEnrollmentFeedback::getComments)
                        .orElse(null),
                gradedWeightPercentage,
                configuredWeightPercentage,
                components
        );
    }

    /** Refuses changes to a lesson whose session report has locked. */
    private void requireLessonOpen(UUID courseUuid, CourseAssessmentLineItem lineItem, CourseEnrollment enrollment) {
        SessionReportLockLookup locks = sessionReportLocks.getIfAvailable();
        if (locks != null && lineItem.getLessonUuid() != null
                && locks.isLessonLocked(enrollment.getStudentUuid(), courseUuid, lineItem.getLessonUuid())) {
            throw new IllegalStateException("This lesson's session report is locked; its scores can no longer be changed.");
        }
    }

    private static BigDecimal averageScore(List<CourseAssessmentLineItemScore> gradedScores) {
        if (gradedScores.isEmpty()) {
            return null;
        }
        return gradedScores.stream()
                .map(CourseAssessmentLineItemScore::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(gradedScores.size()), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal sharedMaxScore(List<CourseAssessmentLineItemScore> gradedScores) {
        List<BigDecimal> maxima = gradedScores.stream()
                .map(CourseAssessmentLineItemScore::getMaxScore)
                .filter(Objects::nonNull)
                .map(BigDecimal::stripTrailingZeros)
                .distinct()
                .toList();
        return maxima.size() == 1 ? maxima.getFirst().setScale(2, RoundingMode.HALF_UP) : null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseGradeBandDTO> getGradeBands(UUID courseUuid) {
        return gradeBandRepository.findByCourseUuidOrderByMinPercentageDesc(courseUuid).stream()
                .map(CourseGradeBandDTO::from)
                .toList();
    }

    @Override
    public List<CourseGradeBandDTO> replaceGradeBands(UUID courseUuid, List<CourseGradeBandDTO> bands) {
        List<CourseGradeBandDTO> requested = bands == null ? List.of() : bands;
        if (requested.stream().map(band -> band.name().trim().toLowerCase(Locale.ROOT)).distinct().count() != requested.size()
                || requested.stream().map(band -> band.minPercentage().stripTrailingZeros()).distinct().count() != requested.size()) {
            throw new IllegalArgumentException("Grade bands need distinct names and distinct minimum percentages");
        }
        gradeBandRepository.deleteAllByCourseUuid(courseUuid);
        List<CourseGradeBand> saved = gradeBandRepository.saveAll(requested.stream()
                .map(band -> {
                    CourseGradeBand entity = new CourseGradeBand();
                    entity.setCourseUuid(courseUuid);
                    entity.setName(band.name().trim());
                    entity.setMinPercentage(band.minPercentage().setScale(2, RoundingMode.HALF_UP));
                    entity.setDisplayOrder(band.displayOrder() != null ? band.displayOrder() : 0);
                    return entity;
                })
                .toList());
        return saved.stream()
                .sorted(Comparator.comparing(CourseGradeBand::getMinPercentage).reversed())
                .map(CourseGradeBandDTO::from)
                .toList();
    }

    @Override
    public CourseEnrollmentFeedbackDTO addEnrollmentFeedback(UUID courseUuid, UUID enrollmentUuid, String comments,
                                                             UUID authorUserUuid) {
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        if (comments == null || comments.isBlank()) {
            throw new IllegalArgumentException("Feedback needs some text");
        }
        CourseEnrollmentFeedback feedback = new CourseEnrollmentFeedback();
        feedback.setEnrollmentUuid(enrollmentUuid);
        feedback.setComments(comments.trim());
        feedback.setAuthorUserUuid(authorUserUuid);
        return CourseEnrollmentFeedbackDTO.from(enrollmentFeedbackRepository.save(feedback));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseEnrollmentFeedbackDTO> getEnrollmentFeedback(UUID courseUuid, UUID enrollmentUuid) {
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        return enrollmentFeedbackRepository.findByEnrollmentUuidOrderByCreatedDateDescIdDesc(enrollmentUuid).stream()
                .map(CourseEnrollmentFeedbackDTO::from)
                .toList();
    }

    @Override
    public void recalculateCourseAssessment(UUID courseUuid, UUID assessmentUuid) {
        recalculateAssessmentForCourseEnrollments(courseUuid, assessmentUuid);
    }

    @Override
    public void syncAssignmentGrade(
            UUID assignmentUuid,
            UUID enrollmentUuid,
            BigDecimal score,
            BigDecimal maxScore,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid
    ) {
        if (assignmentUuid == null || enrollmentUuid == null || score == null || maxScore == null) {
            return;
        }

        syncAssignmentGrade(assignmentUuid, enrollmentUuid, score, maxScore, comments, gradedAt, gradedByUuid, null);
    }

    @Override
    public void syncAssignmentGrade(
            UUID assignmentUuid,
            UUID enrollmentUuid,
            BigDecimal score,
            BigDecimal maxScore,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            LocalDateTime submittedAt
    ) {
        if (assignmentUuid == null || enrollmentUuid == null || score == null || maxScore == null) {
            return;
        }

        CourseAssessmentLineItem lineItem = ensureAssignmentLineItem(assignmentUuid, maxScore);
        if (lineItem != null) {
            applyGradeToLineItem(lineItem, enrollmentUuid, score, maxScore, comments, gradedAt, gradedByUuid, submittedAt);
        }
    }

    @Override
    public void syncQuizAttemptGrade(
            UUID quizUuid,
            UUID enrollmentUuid,
            BigDecimal score,
            BigDecimal maxScore,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            AttemptStatus status
    ) {
        syncQuizAttemptGrade(quizUuid, enrollmentUuid, score, maxScore, comments, gradedAt, gradedByUuid, status, null);
    }

    @Override
    public void syncQuizAttemptGrade(
            UUID quizUuid,
            UUID enrollmentUuid,
            BigDecimal score,
            BigDecimal maxScore,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            AttemptStatus status,
            LocalDateTime submittedAt
    ) {
        if (status == null || !status.isGraded() || quizUuid == null || enrollmentUuid == null || score == null || maxScore == null) {
            return;
        }

        CourseAssessmentLineItem lineItem = ensureQuizLineItem(quizUuid, maxScore);
        if (lineItem != null) {
            applyGradeToLineItem(lineItem, enrollmentUuid, score, maxScore, comments, gradedAt, gradedByUuid, submittedAt);
        }
    }

    @Override
    public void syncAttendanceMark(
            UUID scheduledInstanceUuid,
            UUID classDefinitionUuid,
            UUID studentUuid,
            String classTitle,
            LocalDateTime markedAt,
            CourseAttendanceStatus attendanceStatus,
            Integer sessionNumber,
            UUID lessonUuid
    ) {
        syncAttendanceMark(scheduledInstanceUuid, classDefinitionUuid, studentUuid, classTitle, markedAt, attendanceStatus,
                sessionNumber, lessonUuid, null, null, null);
    }

    @Override
    public void syncAttendanceMark(
            UUID scheduledInstanceUuid,
            UUID classDefinitionUuid,
            UUID studentUuid,
            String classTitle,
            LocalDateTime markedAt,
            CourseAttendanceStatus attendanceStatus,
            Integer sessionNumber,
            UUID lessonUuid,
            Boolean late,
            Integer minutesAttended,
            Integer sessionMinutes
    ) {
        if (scheduledInstanceUuid == null || classDefinitionUuid == null || studentUuid == null || attendanceStatus == null) {
            return;
        }

        UUID courseUuid = classDefinitionLookupService.findByUuid(classDefinitionUuid)
                .map(ClassDefinitionLookupService.ClassDefinitionSnapshot::courseUuid)
                .orElse(null);
        if (courseUuid == null) {
            return;
        }

        CourseAssessment attendanceAssessment = courseAssessmentRepository
                .findByCourseUuidAndSyncClassAttendanceTrueOrderByCreatedDateAsc(courseUuid)
                .stream()
                .findFirst()
                .orElse(null);
        if (attendanceAssessment == null) {
            return;
        }

        CourseEnrollment enrollment = courseEnrollmentRepository.findByStudentUuidAndCourseUuid(studentUuid, courseUuid)
                .orElse(null);
        if (enrollment == null) {
            return;
        }

        CourseAssessmentLineItem attendanceLineItem;
        if (Boolean.TRUE.equals(attendanceAssessment.getPerLesson())) {
            Lesson lesson = resolveSessionLesson(courseUuid, lessonUuid, sessionNumber);
            attendanceLineItem = lesson == null ? null : resolveLessonAttendanceCell(attendanceAssessment, lesson);
            // No cell means the evaluation plan does not grade attendance for this lesson.
            if (attendanceLineItem == null) {
                return;
            }
            // Attending any session of a lesson counts, so a later absence or excusal never undoes it.
            if (attendanceStatus != CourseAttendanceStatus.ATTENDED && attendedLesson(attendanceLineItem, enrollment.getUuid())) {
                return;
            }
        } else {
            attendanceLineItem = resolveOrCreateAttendanceLineItem(
                    attendanceAssessment,
                    scheduledInstanceUuid,
                    classTitle,
                    markedAt
            );
        }

        if (attendanceStatus == CourseAttendanceStatus.EXCUSED) {
            markExcused(attendanceLineItem, enrollment.getUuid(), markedAt);
            recalculateAssessmentForEnrollment(enrollment.getUuid(), attendanceAssessment);
            recalculateCourseFinalGrade(courseUuid, enrollment.getUuid());
            return;
        }

        List<UUID> effectiveRubricUuids = EffectiveRubrics.of(attendanceAssessment, attendanceLineItem);
        if (effectiveRubricUuids.isEmpty()) {
            // The session's credit: present in full, late at the policy's late credit, minutes attended over the
            // session's minutes when recorded. Under the minutes method the session weighs its length.
            CourseAssessmentPolicies.Effective rules = assessmentPolicies.effective(courseUuid);
            BigDecimal credit = attendanceCredit(rules, attendanceStatus, late, minutesAttended, sessionMinutes);
            BigDecimal maxScore = rules.attendanceMethod() == AttendanceMethod.MINUTES && sessionMinutes != null && sessionMinutes > 0
                    ? BigDecimal.valueOf(sessionMinutes).setScale(2, RoundingMode.HALF_UP)
                    : ATTENDANCE_MAX_SCORE;
            if (Boolean.TRUE.equals(attendanceAssessment.getPerLesson()) && attendanceStatus == CourseAttendanceStatus.ATTENDED) {
                // The lesson keeps the best session: a partial credit never lowers a fuller one.
                BigDecimal existing = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(attendanceLineItem.getUuid(), enrollment.getUuid())
                        .map(CourseAssessmentLineItemScore::getPercentage).orElse(null);
                if (existing != null && existing.compareTo(credit.multiply(ONE_HUNDRED)) >= 0) {
                    return;
                }
            }
            saveLineItemScore(
                    attendanceLineItem,
                    enrollment.getUuid(),
                    maxScore.multiply(credit).setScale(2, RoundingMode.HALF_UP),
                    maxScore,
                    buildAttendanceAutoScoreComment(attendanceStatus, late, minutesAttended, sessionMinutes),
                    markedAt != null ? markedAt : LocalDateTime.now(ZoneOffset.UTC),
                    null,
                    null
            );
            recalculateAssessmentForEnrollment(enrollment.getUuid(), attendanceAssessment);
            recalculateCourseFinalGrade(courseUuid, enrollment.getUuid());
            return;
        }

        ensureRubricPendingAttendanceEvaluation(
                attendanceAssessment,
                attendanceLineItem,
                enrollment,
                effectiveRubricUuids,
                attendanceStatus
        );
    }

    private void ensureRubricPendingAttendanceEvaluation(
            CourseAssessment assessment,
            CourseAssessmentLineItem lineItem,
            CourseEnrollment enrollment,
            List<UUID> rubricUuids,
            CourseAttendanceStatus attendanceStatus
    ) {
        boolean reopened = false;
        for (UUID rubricUuid : rubricUuids) {
            CourseAssessmentLineItemRubricEvaluation evaluation = rubricEvaluationRepository
                    .findByLineItemUuidAndEnrollmentUuidAndRubricUuid(lineItem.getUuid(), enrollment.getUuid(), rubricUuid)
                    .orElseGet(CourseAssessmentLineItemRubricEvaluation::new);

            if (evaluation.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED) {
                if (evaluation.getAttendanceStatus() != attendanceStatus) {
                    evaluation.setAttendanceStatus(attendanceStatus);
                    rubricEvaluationRepository.save(evaluation);
                }
                continue;
            }

            evaluation.setLineItemUuid(lineItem.getUuid());
            evaluation.setEnrollmentUuid(enrollment.getUuid());
            evaluation.setRubricUuid(rubricUuid);
            evaluation.setStatus(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
            evaluation.setAttendanceStatus(attendanceStatus);
            evaluation.setScore(null);
            evaluation.setMaxScore(null);
            evaluation.setPercentage(null);
            if (evaluation.getComments() == null || evaluation.getComments().isBlank()) {
                evaluation.setComments("Attendance recorded; rubric evaluation pending");
            }
            evaluation.setGradedAt(null);
            evaluation.setGradedByUuid(null);
            rubricEvaluationRepository.save(evaluation);
            reopened = true;
        }
        if (!reopened) {
            return;
        }

        lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollment.getUuid())
                .ifPresent(lineItemScoreRepository::delete);
        recalculateAssessmentForEnrollment(enrollment.getUuid(), assessment);
        recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollment.getUuid());
    }

    /** Settles the cell without a score: excused sessions are left out of the average, never scored zero. */
    private void markExcused(CourseAssessmentLineItem lineItem, UUID enrollmentUuid, LocalDateTime markedAt) {
        rubricEvaluationRepository.deleteAll(rubricEvaluationRepository.findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollmentUuid)
                .stream()
                .filter(evaluation -> evaluation.getStatus() != CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED)
                .toList());
        CourseAssessmentLineItemScore score = lineItemScoreRepository
                .findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollmentUuid)
                .orElseGet(CourseAssessmentLineItemScore::new);
        score.setLineItemUuid(lineItem.getUuid());
        score.setEnrollmentUuid(enrollmentUuid);
        score.setScore(null);
        score.setMaxScore(null);
        score.setPercentage(null);
        score.setExcused(Boolean.TRUE);
        score.setComments("Excused: not counted toward attendance");
        score.setGradedAt(markedAt != null ? markedAt : LocalDateTime.now(ZoneOffset.UTC));
        score.setGradedByUuid(null);
        lineItemScoreRepository.save(score);
    }

    private CourseAssessmentLineItemScore saveLineItemScore(
            CourseAssessmentLineItem lineItem,
            UUID enrollmentUuid,
            BigDecimal scoreValue,
            BigDecimal maxScoreValue,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            List<CourseAssessmentGradeRevision.Criterion> criteria
    ) {
        return saveLineItemScore(lineItem, enrollmentUuid, scoreValue, maxScoreValue, comments, gradedAt, gradedByUuid, criteria, null);
    }

    private CourseAssessmentLineItemScore saveLineItemScore(
            CourseAssessmentLineItem lineItem,
            UUID enrollmentUuid,
            BigDecimal scoreValue,
            BigDecimal maxScoreValue,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            List<CourseAssessmentGradeRevision.Criterion> criteria,
            LocalDateTime submittedAt
    ) {
        CourseAssessmentLineItemScore score = lineItemScoreRepository
                .findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollmentUuid)
                .orElseGet(CourseAssessmentLineItemScore::new);

        // Reassessment rules: every recorded grade is an attempt, the first included.
        CourseAssessmentPolicies.Effective policy = courseAssessmentRepository.findByUuid(lineItem.getCourseAssessmentUuid())
                .map(assessment -> assessmentPolicies.effective(assessment.getCourseUuid()))
                .orElse(null);
        int attempt = gradeRevisionRepository.findLatestRevisionNumber(lineItem.getUuid(), enrollmentUuid) + 1;
        if (attempt > 1 && (Boolean.FALSE.equals(lineItem.getAllowReassessment())
                || courseAssessmentRepository.findByUuid(lineItem.getCourseAssessmentUuid())
                .map(assessment -> Boolean.FALSE.equals(assessment.getAllowReassessment())).orElse(false))) {
            throw new IllegalArgumentException("\"" + lineItem.getTitle() + "\" cannot be retaken: reassessment is not allowed for it");
        }
        if (policy != null && policy.maxAttempts() != null && attempt > policy.maxAttempts()) {
            throw new IllegalArgumentException("This course allows " + policy.maxAttempts() + " attempt"
                    + (policy.maxAttempts() == 1 ? "" : "s") + " at a task; attempt " + attempt + " is not permitted");
        }
        BigDecimal previousScore = score.getScore();
        BigDecimal previousMax = score.getMaxScore();
        BigDecimal previousPercentage = score.getPercentage();

        score.setLineItemUuid(lineItem.getUuid());
        score.setEnrollmentUuid(enrollmentUuid);
        score.setComments(comments);
        score.setGradedAt(gradedAt != null ? gradedAt : LocalDateTime.now(ZoneOffset.UTC));
        score.setGradedByUuid(gradedByUuid);
        score.setExcused(Boolean.FALSE);
        score.setCriteriaGateFailed(Boolean.FALSE);
        score.setSubmittedAt(submittedAt);
        score.setLate(Boolean.FALSE);
        score.setLatePenaltyPoints(null);
        applyScoreValues(score, scoreValue, maxScoreValue, lineItem.getMaxScore());
        // Late work: submitted after the task's due date, the policy's points come off the percentage.
        if (policy != null && policy.penalisesLateWork() && submittedAt != null && lineItem.getDueAt() != null
                && submittedAt.isAfter(lineItem.getDueAt()) && score.getPercentage() != null) {
            BigDecimal penalised = score.getPercentage().subtract(policy.latePenaltyPoints()).max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            score.setPercentage(penalised);
            score.setScore(score.getMaxScore().multiply(penalised).divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP));
            score.setLate(Boolean.TRUE);
            score.setLatePenaltyPoints(policy.latePenaltyPoints());
            score.setComments(appendNote(comments, "Submitted late: " + policy.latePenaltyPoints().stripTrailingZeros().toPlainString()
                    + " points deducted"));
        }
        if (policy != null && attempt > 1) {
            if (policy.capsReassessments() && score.getPercentage() != null
                    && score.getPercentage().compareTo(policy.reassessmentCapPercentage()) > 0) {
                score.setPercentage(policy.reassessmentCapPercentage().setScale(2, RoundingMode.HALF_UP));
                score.setScore(score.getMaxScore().multiply(policy.reassessmentCapPercentage())
                        .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP));
                score.setComments(appendNote(score.getComments(), "Reassessment capped at " + policy.reassessmentCapPercentage().stripTrailingZeros().toPlainString() + "%"));
            }
            if (policy.selectedAttempt() == SelectedAttempt.BEST && previousPercentage != null
                    && score.getPercentage() != null && previousPercentage.compareTo(score.getPercentage()) > 0) {
                score.setScore(previousScore);
                score.setMaxScore(previousMax);
                score.setPercentage(previousPercentage);
                score.setComments(appendNote(score.getComments(), "Earlier attempt kept as the best"));
            }
        }
        CourseAssessmentLineItemScore saved = lineItemScoreRepository.save(score);
        gradeRevisionRecorder.record(lineItem, saved, criteria);
        if (saved.getPercentage() != null) {
            eventPublisher.publishEvent(new LineItemGradedEvent(enrollmentUuid, lineItem.getUuid(),
                    lineItem.getCourseAssessmentUuid(), saved.getGradedAt()));
        }
        return saved;
    }

    /** The session's named lesson when it belongs to the course, else the lesson at the session's position. */
    private Lesson resolveSessionLesson(UUID courseUuid, UUID lessonUuid, Integer sessionNumber) {
        List<Lesson> lessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid).stream()
                .filter(lesson -> !Boolean.FALSE.equals(lesson.getActive()))
                .toList();
        if (lessonUuid != null) {
            Optional<Lesson> named = lessons.stream().filter(lesson -> lessonUuid.equals(lesson.getUuid())).findFirst();
            if (named.isPresent()) {
                return named.get();
            }
        }
        if (sessionNumber == null || sessionNumber < 1 || sessionNumber > lessons.size()) {
            return null;
        }
        return lessons.get(sessionNumber - 1);
    }

    /** The lesson's attendance cell; created on first use only while the component has no cells planned yet. */
    private CourseAssessmentLineItem resolveLessonAttendanceCell(CourseAssessment assessment, Lesson lesson) {
        Optional<CourseAssessmentLineItem> cell = lineItemRepository.findByCourseAssessmentUuidAndLessonUuid(
                assessment.getUuid(), lesson.getUuid()).stream().findFirst();
        if (cell.isPresent()) {
            return Boolean.FALSE.equals(cell.get().getActive()) ? null : cell.get();
        }
        if (!lineItemRepository.findByCourseAssessmentUuidInAndLessonUuidIsNotNull(List.of(assessment.getUuid())).isEmpty()) {
            return null;
        }
        CourseAssessmentLineItem lineItem = new CourseAssessmentLineItem();
        lineItem.setCourseAssessmentUuid(assessment.getUuid());
        lineItem.setLessonUuid(lesson.getUuid());
        lineItem.setTitle("Lesson " + lesson.getLessonNumber() + " attendance");
        lineItem.setDescription("Attendance for " + lesson.getTitle());
        lineItem.setItemType(CourseAssessmentLineItemType.ATTENDANCE);
        lineItem.setRubricUuids(assessment.getRubricUuids());
        lineItem.setMaxScore(resolveAttendanceLineItemMaxScore(assessment.getRubricUuids()));
        lineItem.setDisplayOrder(lesson.getLessonNumber() == null ? nextDisplayOrder(assessment.getUuid()) : lesson.getLessonNumber());
        lineItem.setActive(Boolean.TRUE);
        return lineItemRepository.save(lineItem);
    }

    private boolean attendedLesson(CourseAssessmentLineItem cell, UUID enrollmentUuid) {
        boolean scoredPresent = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(cell.getUuid(), enrollmentUuid)
                .map(score -> score.getScore() != null && score.getScore().compareTo(BigDecimal.ZERO) > 0)
                .orElse(false);
        return scoredPresent || rubricEvaluationRepository.findByLineItemUuidAndEnrollmentUuid(cell.getUuid(), enrollmentUuid)
                .stream()
                .anyMatch(evaluation -> evaluation.getAttendanceStatus() == CourseAttendanceStatus.ATTENDED);
    }

    private CourseAssessmentLineItem resolveOrCreateAttendanceLineItem(
            CourseAssessment assessment,
            UUID scheduledInstanceUuid,
            String classTitle,
            LocalDateTime markedAt
    ) {
        return lineItemRepository.findByCourseAssessmentUuidAndScheduledInstanceUuid(assessment.getUuid(), scheduledInstanceUuid)
                .orElseGet(() -> {
                    CourseAssessmentLineItem lineItem = new CourseAssessmentLineItem();
                    lineItem.setCourseAssessmentUuid(assessment.getUuid());
                    lineItem.setTitle(buildAttendanceLineItemTitle(classTitle, markedAt, scheduledInstanceUuid));
                    lineItem.setDescription("Auto-generated from class attendance");
                    lineItem.setItemType(CourseAssessmentLineItemType.ATTENDANCE);
                    lineItem.setRubricUuids(assessment.getRubricUuids());
                    lineItem.setScheduledInstanceUuid(scheduledInstanceUuid);
                    lineItem.setMaxScore(resolveAttendanceLineItemMaxScore(assessment.getRubricUuids()));
                    lineItem.setDisplayOrder(nextDisplayOrder(assessment.getUuid()));
                    lineItem.setActive(Boolean.TRUE);
                    lineItem.setDueAt(markedAt);
                    return lineItemRepository.save(lineItem);
                });
    }

    private BigDecimal resolveAttendanceLineItemMaxScore(List<UUID> rubricUuids) {
        return rubricUuids.isEmpty() ? ATTENDANCE_MAX_SCORE : rubricsMaxScore(rubricUuids);
    }

    private String buildAttendanceLineItemTitle(String classTitle, LocalDateTime markedAt, UUID scheduledInstanceUuid) {
        String resolvedTitle = classTitle != null && !classTitle.isBlank() ? classTitle.trim() : null;
        LocalDate attendanceDate = markedAt != null ? markedAt.toLocalDate() : null;

        if (resolvedTitle != null && attendanceDate != null) {
            return "Attendance - " + resolvedTitle + " - " + attendanceDate;
        }
        if (resolvedTitle != null) {
            return "Attendance - " + resolvedTitle;
        }
        if (attendanceDate != null) {
            return "Attendance - " + attendanceDate;
        }
        return "Attendance - " + scheduledInstanceUuid;
    }

    private String buildAttendanceAutoScoreComment(CourseAttendanceStatus attendanceStatus) {
        return attendanceStatus == CourseAttendanceStatus.ATTENDED
                ? "Auto-scored from class attendance mark: attended"
                : "Auto-scored from class attendance mark: absent";
    }

    private String buildAttendanceAutoScoreComment(CourseAttendanceStatus attendanceStatus, Boolean late,
                                                   Integer minutesAttended, Integer sessionMinutes) {
        String base = buildAttendanceAutoScoreComment(attendanceStatus);
        if (attendanceStatus != CourseAttendanceStatus.ATTENDED) {
            return base;
        }
        if (minutesAttended != null && sessionMinutes != null && sessionMinutes > 0) {
            return base + " (" + minutesAttended + " of " + sessionMinutes + " minutes)";
        }
        return Boolean.TRUE.equals(late) ? base + " (late)" : base;
    }

    /** The share of a session a mark earns, 0 to 1: absent 0, present 1, late the policy's credit, minutes when recorded. */
    static BigDecimal attendanceCredit(CourseAssessmentPolicies.Effective rules, CourseAttendanceStatus status,
                                       Boolean late, Integer minutesAttended, Integer sessionMinutes) {
        if (status != CourseAttendanceStatus.ATTENDED) {
            return BigDecimal.ZERO;
        }
        if (minutesAttended != null && sessionMinutes != null && sessionMinutes > 0) {
            BigDecimal fraction = BigDecimal.valueOf(Math.max(0, minutesAttended))
                    .divide(BigDecimal.valueOf(sessionMinutes), 4, RoundingMode.HALF_UP);
            return fraction.min(BigDecimal.ONE);
        }
        return Boolean.TRUE.equals(late) ? rules.lateCreditFraction() : BigDecimal.ONE;
    }

    private CourseAssessmentLineItemRubricEvaluationDTO buildRubricEvaluationDTO(
            UUID lineItemUuid,
            UUID enrollmentUuid,
            UUID rubricUuid
    ) {
        CourseAssessmentLineItemRubricEvaluation evaluation = rubricEvaluationRepository
                .findByLineItemUuidAndEnrollmentUuidAndRubricUuid(lineItemUuid, enrollmentUuid, rubricUuid)
                .orElse(null);
        if (evaluation == null) {
            return new CourseAssessmentLineItemRubricEvaluationDTO(
                    null,
                    lineItemUuid,
                    enrollmentUuid,
                    rubricUuid,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    List.of()
            );
        }

        Map<UUID, RubricCriteria> criteriaByUuid = getRubricCriteria(rubricUuid).stream()
                .collect(Collectors.toMap(RubricCriteria::getUuid, Function.identity()));
        Map<UUID, RubricScoringLevel> scoringLevelsByUuid = getRubricScoringLevels(rubricUuid).stream()
                .collect(Collectors.toMap(RubricScoringLevel::getUuid, Function.identity()));

        List<CourseAssessmentLineItemRubricEvaluationRowDTO> rowDTOs = rubricEvaluationRowRepository
                .findByEvaluationUuid(evaluation.getUuid())
                .stream()
                .map(row -> CourseAssessmentLineItemRubricEvaluationRowFactory.toDTO(
                        row,
                        criteriaByUuid.get(row.getCriteriaUuid()),
                        scoringLevelsByUuid.get(row.getScoringLevelUuid())
                ))
                .toList();

        return CourseAssessmentLineItemRubricEvaluationFactory.toDTO(evaluation, rowDTOs);
    }

    /** Every rubric's evaluation in marking order, with the line item's combined score once all are completed. */
    private CourseAssessmentLineItemRubricEvaluationSetDTO buildRubricEvaluationSetDTO(
            UUID lineItemUuid,
            UUID enrollmentUuid,
            List<UUID> rubricUuids
    ) {
        List<CourseAssessmentLineItemRubricEvaluationDTO> evaluations = rubricUuids.stream()
                .map(rubricUuid -> buildRubricEvaluationDTO(lineItemUuid, enrollmentUuid, rubricUuid))
                .toList();
        boolean allCompleted = evaluations.stream()
                .allMatch(evaluation -> evaluation.status() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        boolean started = evaluations.stream().anyMatch(evaluation -> evaluation.uuid() != null);
        CourseAssessmentLineItemRubricEvaluationStatus status = allCompleted
                ? CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED
                : started ? CourseAssessmentLineItemRubricEvaluationStatus.PENDING : null;

        CourseAssessmentLineItemScore score = allCompleted
                ? lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(lineItemUuid, enrollmentUuid).orElse(null)
                : null;
        return new CourseAssessmentLineItemRubricEvaluationSetDTO(
                lineItemUuid,
                enrollmentUuid,
                status,
                score == null ? null : score.getScore(),
                score == null ? null : score.getMaxScore(),
                score == null ? null : score.getPercentage(),
                evaluations
        );
    }

    private static void requireRubrics(List<UUID> rubricUuids) {
        if (rubricUuids.isEmpty()) {
            throw new IllegalArgumentException("This gradebook line item does not have a rubric configured");
        }
    }

    /**
     * The rubric an evaluation is for. A caller may name any of the line item's rubrics; with one
     * rubric it may leave it out, and reads default to the first.
     */
    private static UUID resolveEvaluatedRubric(List<UUID> rubricUuids, UUID requestedRubricUuid, boolean write) {
        requireRubrics(rubricUuids);
        if (requestedRubricUuid != null) {
            if (!rubricUuids.contains(requestedRubricUuid)) {
                throw new IllegalArgumentException(String.format(
                        "Rubric %s is not attached to this gradebook line item", requestedRubricUuid));
            }
            return requestedRubricUuid;
        }
        if (rubricUuids.size() == 1 || !write) {
            return rubricUuids.getFirst();
        }
        throw new IllegalArgumentException(
                "This line item is marked against several rubrics; set rubric_uuid to the rubric being evaluated");
    }

    /** Saves one rubric's evaluation. A completed one must score every criterion; a draft holds whatever is scored so far. */
    private void saveRubricEvaluation(
            UUID lineItemUuid,
            UUID enrollmentUuid,
            UUID rubricUuid,
            CourseAssessmentLineItemRubricEvaluationDTO evaluationDTO
    ) {
        getRubricOrThrow(rubricUuid);
        List<CourseAssessmentLineItemCriterion> taskCriteria = selectedCriteria(lineItemUuid, rubricUuid);
        List<RubricCriteria> criteria = restrictToSelection(getRubricCriteria(rubricUuid), taskCriteria);
        List<RubricScoringLevel> scoringLevels = getRubricScoringLevels(rubricUuid);
        if (evaluationDTO != null && evaluationDTO.status() == CourseAssessmentLineItemRubricEvaluationStatus.PENDING) {
            saveDraftEvaluation(lineItemUuid, enrollmentUuid, rubricUuid, criteria, scoringLevels, evaluationDTO);
            return;
        }
        List<ValidatedRubricSelection> validatedSelections = validateRubricSelections(criteria, scoringLevels, evaluationDTO, true);

        BigDecimal score;
        BigDecimal maxScore;
        if (taskCriteria.isEmpty()) {
            score = validatedSelections.stream()
                    .map(selection -> selection.scoringLevel().getPoints())
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            maxScore = resolveRubricMaxScore(criteria, scoringLevels);
        } else {
            // Task-specific weights: each criterion contributes its share of the top level's points.
            BigDecimal topPoints = topPoints(scoringLevels);
            Map<UUID, BigDecimal> weights = taskCriteria.stream()
                    .collect(Collectors.toMap(CourseAssessmentLineItemCriterion::getCriteriaUuid,
                            CourseAssessmentLineItemCriterion::getWeightPercentage));
            score = BigDecimal.ZERO;
            maxScore = BigDecimal.ZERO;
            for (ValidatedRubricSelection selection : validatedSelections) {
                BigDecimal share = weights.get(selection.criteria().getUuid()).divide(ONE_HUNDRED, DIVISION_SCALE, RoundingMode.HALF_UP);
                score = score.add(share.multiply(selection.scoringLevel().getPoints()));
                maxScore = maxScore.add(share.multiply(topPoints));
            }
            score = score.setScale(2, RoundingMode.HALF_UP);
            maxScore = maxScore.setScale(2, RoundingMode.HALF_UP);
            if (maxScore.signum() <= 0) {
                throw new IllegalStateException("Cannot score a task whose selected criteria carry no weight");
            }
        }
        BigDecimal percentage = score
                .divide(maxScore, DIVISION_SCALE, RoundingMode.HALF_UP)
                .multiply(ONE_HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);

        CourseAssessmentLineItemRubricEvaluation evaluation = rubricEvaluationRepository
                .findByLineItemUuidAndEnrollmentUuidAndRubricUuid(lineItemUuid, enrollmentUuid, rubricUuid)
                .orElseGet(CourseAssessmentLineItemRubricEvaluation::new);

        evaluation.setLineItemUuid(lineItemUuid);
        evaluation.setEnrollmentUuid(enrollmentUuid);
        evaluation.setRubricUuid(rubricUuid);
        evaluation.setStatus(CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        evaluation.setScore(score);
        evaluation.setMaxScore(maxScore);
        evaluation.setPercentage(percentage);
        evaluation.setComments(evaluationDTO.comments());
        evaluation.setGradedAt(evaluationDTO.gradedAt() != null ? evaluationDTO.gradedAt() : LocalDateTime.now(ZoneOffset.UTC));
        evaluation.setGradedByUuid(evaluationDTO.gradedByUuid());

        CourseAssessmentLineItemRubricEvaluation savedEvaluation = rubricEvaluationRepository.save(evaluation);
        persistEvaluationRows(savedEvaluation.getUuid(), validatedSelections);
    }

    /**
     * A line item marked with rubrics is graded once every one of them has a completed evaluation:
     * its score is the points across all of them over the sum of their maximums. Until then it holds
     * no score, so aggregation and the result treat it as ungraded.
     */
    private void settleRubricLineItem(
            CourseAssessment assessment,
            CourseAssessmentLineItem lineItem,
            CourseEnrollment enrollment,
            List<UUID> rubricUuids
    ) {
        UUID enrollmentUuid = enrollment.getUuid();
        Map<UUID, CourseAssessmentLineItemRubricEvaluation> completedByRubric = rubricEvaluationRepository
                .findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollmentUuid)
                .stream()
                .filter(evaluation -> evaluation.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED)
                .collect(Collectors.toMap(CourseAssessmentLineItemRubricEvaluation::getRubricUuid, Function.identity()));

        if (!completedByRubric.keySet().containsAll(rubricUuids)) {
            Optional<CourseAssessmentLineItemScore> staleScore = lineItemScoreRepository
                    .findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollmentUuid);
            if (staleScore.isPresent()) {
                lineItemScoreRepository.delete(staleScore.get());
                recalculateAssessmentForEnrollment(enrollmentUuid, assessment);
                recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollmentUuid);
            }
            return;
        }

        List<CourseAssessmentLineItemRubricEvaluation> evaluations = rubricUuids.stream()
                .map(completedByRubric::get)
                .toList();
        BigDecimal score = evaluations.stream()
                .map(CourseAssessmentLineItemRubricEvaluation::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maxScore = evaluations.stream()
                .map(CourseAssessmentLineItemRubricEvaluation::getMaxScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        CourseAssessmentLineItemRubricEvaluation latest = evaluations.stream()
                .max(Comparator.comparing(CourseAssessmentLineItemRubricEvaluation::getGradedAt,
                        Comparator.nullsFirst(LocalDateTime::compareTo)))
                .orElseThrow();
        String comments = evaluations.stream()
                .map(CourseAssessmentLineItemRubricEvaluation::getComments)
                .filter(comment -> comment != null && !comment.isBlank())
                .collect(Collectors.joining("\n\n"));

        CourseAssessmentLineItemScore saved = saveLineItemScore(
                lineItem,
                enrollmentUuid,
                score,
                maxScore,
                comments.isEmpty() ? null : comments,
                latest.getGradedAt(),
                latest.getGradedByUuid(),
                evaluations.stream().flatMap(evaluation -> revisionCriteria(evaluation).stream()).toList()
        );
        boolean gateFailed = evaluations.stream().anyMatch(evaluation -> belowCriterionMinimum(lineItem, evaluation));
        if (!Objects.equals(saved.getCriteriaGateFailed(), gateFailed)) {
            saved.setCriteriaGateFailed(gateFailed);
            lineItemScoreRepository.save(saved);
        }
        recalculateAssessmentForEnrollment(enrollmentUuid, assessment);
        recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollmentUuid);
    }

    /**
     * The task's criterion gate: a rating whose points fall below the points of the minimum level the task sets for
     * that criterion (its own selection, else the criterion's master minimum). Levels may run either way, so the
     * comparison is by points.
     */
    private boolean belowCriterionMinimum(CourseAssessmentLineItem lineItem, CourseAssessmentLineItemRubricEvaluation evaluation) {
        Map<UUID, Integer> minimums = new HashMap<>();
        List<CourseAssessmentLineItemCriterion> selection = lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItem.getUuid());
        if (selection.isEmpty()) {
            for (RubricCriteria criterion : getRubricCriteria(evaluation.getRubricUuid())) {
                if (criterion.getMinimumLevelOrder() != null) {
                    minimums.put(criterion.getUuid(), criterion.getMinimumLevelOrder());
                }
            }
        } else {
            for (CourseAssessmentLineItemCriterion row : selection) {
                if (evaluation.getRubricUuid().equals(row.getRubricUuid()) && row.getMinimumLevelOrder() != null) {
                    minimums.put(row.getCriteriaUuid(), row.getMinimumLevelOrder());
                }
            }
        }
        if (minimums.isEmpty()) {
            return false;
        }
        Map<Integer, BigDecimal> pointsByOrder = new HashMap<>();
        for (RubricScoringLevel level : getRubricScoringLevels(evaluation.getRubricUuid())) {
            if (level.getLevelOrder() != null && level.getPoints() != null) {
                pointsByOrder.put(level.getLevelOrder(), level.getPoints());
            }
        }
        for (CourseAssessmentLineItemRubricEvaluationRow row : rubricEvaluationRowRepository.findByEvaluationUuid(evaluation.getUuid())) {
            Integer minimum = minimums.get(row.getCriteriaUuid());
            BigDecimal floor = minimum == null ? null : pointsByOrder.get(minimum);
            if (floor != null && row.getPoints() != null && row.getPoints().compareTo(floor) < 0) {
                return true;
            }
        }
        return false;
    }

    /** The evaluation's per-criterion picks, in the rubric's criterion order, for the grade revision. */
    private List<CourseAssessmentGradeRevision.Criterion> revisionCriteria(CourseAssessmentLineItemRubricEvaluation evaluation) {
        Map<UUID, RubricScoringLevel> levelsByUuid = getRubricScoringLevels(evaluation.getRubricUuid()).stream()
                .collect(Collectors.toMap(RubricScoringLevel::getUuid, Function.identity()));
        Map<UUID, CourseAssessmentLineItemRubricEvaluationRow> rowsByCriterion = rubricEvaluationRowRepository
                .findByEvaluationUuid(evaluation.getUuid())
                .stream()
                .collect(Collectors.toMap(CourseAssessmentLineItemRubricEvaluationRow::getCriteriaUuid, Function.identity()));
        return getRubricCriteria(evaluation.getRubricUuid()).stream()
                .filter(criterion -> rowsByCriterion.containsKey(criterion.getUuid()))
                .map(criterion -> {
                    CourseAssessmentLineItemRubricEvaluationRow row = rowsByCriterion.get(criterion.getUuid());
                    RubricScoringLevel level = levelsByUuid.get(row.getScoringLevelUuid());
                    return new CourseAssessmentGradeRevision.Criterion(
                            criterion.getUuid(), criterion.getComponentName(),
                            row.getScoringLevelUuid(), level == null ? null : level.getName(),
                            row.getPoints(), row.getComments());
                })
                .toList();
    }

    /**
     * Updates criterion rows in place: deleting then re-inserting in one flush breaks the
     * (evaluation, criterion) unique key, because IDENTITY inserts run before queued deletes.
     */
    private void persistEvaluationRows(
            UUID evaluationUuid,
            List<ValidatedRubricSelection> validatedSelections
    ) {
        Map<UUID, CourseAssessmentLineItemRubricEvaluationRow> existingByCriteria = rubricEvaluationRowRepository
                .findByEvaluationUuid(evaluationUuid)
                .stream()
                .collect(Collectors.toMap(CourseAssessmentLineItemRubricEvaluationRow::getCriteriaUuid,
                        Function.identity(), (first, second) -> first, HashMap::new));
        List<CourseAssessmentLineItemRubricEvaluationRow> rows = validatedSelections.stream()
                .map(selection -> {
                    CourseAssessmentLineItemRubricEvaluationRow row = existingByCriteria.remove(selection.criteria().getUuid());
                    if (row == null) {
                        row = new CourseAssessmentLineItemRubricEvaluationRow();
                        row.setEvaluationUuid(evaluationUuid);
                        row.setCriteriaUuid(selection.criteria().getUuid());
                    }
                    row.setScoringLevelUuid(selection.scoringLevel().getUuid());
                    row.setPoints(selection.scoringLevel().getPoints());
                    row.setComments(selection.comments());
                    return row;
                })
                .toList();
        rubricEvaluationRowRepository.deleteAll(existingByCriteria.values());
        rubricEvaluationRowRepository.saveAll(rows);
    }

    /**
     * A draft holds whatever criteria are scored so far for one rubric; the line item stays ungraded
     * until every rubric is submitted. A submitted rubric stays submitted.
     */
    private void saveDraftEvaluation(
            UUID lineItemUuid,
            UUID enrollmentUuid,
            UUID rubricUuid,
            List<RubricCriteria> criteria,
            List<RubricScoringLevel> scoringLevels,
            CourseAssessmentLineItemRubricEvaluationDTO evaluationDTO
    ) {
        List<ValidatedRubricSelection> selections = validateRubricSelections(criteria, scoringLevels, evaluationDTO, false);
        CourseAssessmentLineItemRubricEvaluation evaluation = rubricEvaluationRepository
                .findByLineItemUuidAndEnrollmentUuidAndRubricUuid(lineItemUuid, enrollmentUuid, rubricUuid)
                .orElseGet(CourseAssessmentLineItemRubricEvaluation::new);
        if (evaluation.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED) {
            throw new IllegalArgumentException(
                    "A submitted lesson score cannot go back to draft; submit the corrected scores instead");
        }
        evaluation.setLineItemUuid(lineItemUuid);
        evaluation.setEnrollmentUuid(enrollmentUuid);
        evaluation.setRubricUuid(rubricUuid);
        evaluation.setStatus(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
        evaluation.setScore(null);
        evaluation.setMaxScore(null);
        evaluation.setPercentage(null);
        evaluation.setComments(evaluationDTO.comments());
        evaluation.setGradedByUuid(evaluationDTO.gradedByUuid());
        CourseAssessmentLineItemRubricEvaluation saved = rubricEvaluationRepository.save(evaluation);
        persistEvaluationRows(saved.getUuid(), selections);
    }

    private List<ValidatedRubricSelection> validateRubricSelections(
            List<RubricCriteria> criteria,
            List<RubricScoringLevel> scoringLevels,
            CourseAssessmentLineItemRubricEvaluationDTO evaluationDTO,
            boolean requireEveryCriterion
    ) {
        if (criteria.isEmpty()) {
            throw new IllegalArgumentException("Rubric evaluations require at least one rubric criterion");
        }
        if (scoringLevels.isEmpty()) {
            throw new IllegalArgumentException("Rubric evaluations require at least one rubric scoring level");
        }
        boolean noSelections = evaluationDTO == null || evaluationDTO.criteriaSelections() == null
                || evaluationDTO.criteriaSelections().isEmpty();
        if (noSelections) {
            if (requireEveryCriterion) {
                throw new IllegalArgumentException("Rubric evaluations require one scoring selection for each criterion");
            }
            return List.of();
        }

        Map<UUID, RubricCriteria> criteriaByUuid = criteria.stream()
                .collect(Collectors.toMap(RubricCriteria::getUuid, Function.identity()));
        Map<UUID, RubricScoringLevel> scoringLevelsByUuid = scoringLevels.stream()
                .collect(Collectors.toMap(RubricScoringLevel::getUuid, Function.identity()));
        Set<UUID> expectedCriteriaUuids = criteriaByUuid.keySet();

        Map<UUID, Long> criteriaSelectionCounts = evaluationDTO.criteriaSelections().stream()
                .collect(Collectors.groupingBy(CourseAssessmentLineItemRubricEvaluationRowDTO::criteriaUuid, Collectors.counting()));
        List<UUID> duplicateCriteriaUuids = criteriaSelectionCounts.entrySet().stream()
                .filter(entry -> entry.getValue() > 1L)
                .map(Map.Entry::getKey)
                .toList();
        if (!duplicateCriteriaUuids.isEmpty()) {
            throw new IllegalArgumentException("Rubric evaluations cannot select more than one scoring level for the same criterion");
        }

        List<ValidatedRubricSelection> validatedSelections = evaluationDTO.criteriaSelections().stream()
                .map(selection -> {
                    RubricCriteria criterion = criteriaByUuid.get(selection.criteriaUuid());
                    if (criterion == null) {
                        throw new IllegalArgumentException("Rubric evaluation contains a criterion that does not belong to the selected rubric");
                    }
                    RubricScoringLevel scoringLevel = scoringLevelsByUuid.get(selection.scoringLevelUuid());
                    if (scoringLevel == null) {
                        throw new IllegalArgumentException("Rubric evaluation contains a scoring level that does not belong to the selected rubric");
                    }
                    if (scoringLevel.getPoints() == null) {
                        throw new IllegalArgumentException("Rubric scoring levels used in evaluations must have points configured");
                    }
                    return new ValidatedRubricSelection(criterion, scoringLevel, selection.comments());
                })
                .toList();

        Set<UUID> selectedCriteriaUuids = validatedSelections.stream()
                .map(selection -> selection.criteria().getUuid())
                .collect(Collectors.toSet());
        if (requireEveryCriterion && !selectedCriteriaUuids.equals(expectedCriteriaUuids)) {
            throw new IllegalArgumentException("Rubric evaluations must include exactly one scoring selection for every criterion in the rubric");
        }

        return validatedSelections;
    }

    private AssessmentRubric getRubricOrThrow(UUID rubricUuid) {
        return assessmentRubricRepository.findByUuid(rubricUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Assessment rubric with ID %s not found", rubricUuid)));
    }

    private List<RubricCriteria> getRubricCriteria(UUID rubricUuid) {
        return rubricCriteriaRepository.findAllByRubricUuid(rubricUuid, Pageable.unpaged())
                .getContent()
                .stream()
                .sorted(Comparator.comparing(RubricCriteria::getDisplayOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(RubricCriteria::getCreatedDate, Comparator.nullsLast(LocalDateTime::compareTo)))
                .toList();
    }

    private List<RubricScoringLevel> getRubricScoringLevels(UUID rubricUuid) {
        return rubricScoringLevelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid);
    }

    /** Highest level's points × criteria, whatever order the levels are listed in or a stale stored maximum. */
    private BigDecimal resolveRubricMaxScore(
            List<RubricCriteria> criteria,
            List<RubricScoringLevel> scoringLevels
    ) {
        BigDecimal highestPoints = scoringLevels.stream()
                .map(RubricScoringLevel::getPoints)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        if (highestPoints == null || highestPoints.signum() <= 0 || criteria.isEmpty()) {
            throw new IllegalStateException("Cannot determine rubric maximum score without criteria and a positive scoring level");
        }
        return highestPoints
                .multiply(BigDecimal.valueOf(criteria.size()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Applies a derived assignment/quiz grade to its line item. When the item has rubrics
     * (its own, else the assessment's), they are authoritative: the line item is marked
     * pending rubric evaluation instead of taking the raw score, mirroring how
     * attendance defers to a rubric. Otherwise the raw score is stored and totals recalculated.
     */
    private void applyGradeToLineItem(
            CourseAssessmentLineItem lineItem,
            UUID enrollmentUuid,
            BigDecimal scoreValue,
            BigDecimal maxScoreValue,
            String comments,
            LocalDateTime gradedAt,
            UUID gradedByUuid,
            LocalDateTime submittedAt
    ) {
        CourseAssessment assessment = courseAssessmentRepository.findByUuid(lineItem.getCourseAssessmentUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Course assessment with ID %s not found", lineItem.getCourseAssessmentUuid())));
        CourseEnrollment enrollment = courseEnrollmentRepository.findByUuid(enrollmentUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Course enrollment with ID %s not found", enrollmentUuid)));

        List<UUID> rubricUuids = EffectiveRubrics.of(assessment, lineItem);
        if (!rubricUuids.isEmpty()) {
            ensureRubricPendingEvaluation(assessment, lineItem, enrollment, rubricUuids);
            return;
        }

        saveLineItemScore(lineItem, enrollmentUuid, scoreValue, maxScoreValue, comments, gradedAt, gradedByUuid, null, submittedAt);
        recalculateAssessmentForEnrollment(enrollmentUuid, assessment);
        recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollmentUuid);
    }

    /**
     * Marks a line item pending rubric evaluation for an enrollment (unless already completed),
     * clearing any raw score so the rubric evaluation becomes the source of truth for the grade.
     */
    private void ensureRubricPendingEvaluation(
            CourseAssessment assessment,
            CourseAssessmentLineItem lineItem,
            CourseEnrollment enrollment,
            List<UUID> rubricUuids
    ) {
        boolean reopened = false;
        for (UUID rubricUuid : rubricUuids) {
            CourseAssessmentLineItemRubricEvaluation evaluation = rubricEvaluationRepository
                    .findByLineItemUuidAndEnrollmentUuidAndRubricUuid(lineItem.getUuid(), enrollment.getUuid(), rubricUuid)
                    .orElseGet(CourseAssessmentLineItemRubricEvaluation::new);

            if (evaluation.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED) {
                continue;
            }

            evaluation.setLineItemUuid(lineItem.getUuid());
            evaluation.setEnrollmentUuid(enrollment.getUuid());
            evaluation.setRubricUuid(rubricUuid);
            evaluation.setStatus(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
            evaluation.setScore(null);
            evaluation.setMaxScore(null);
            evaluation.setPercentage(null);
            if (evaluation.getComments() == null || evaluation.getComments().isBlank()) {
                evaluation.setComments("Submission graded; rubric evaluation pending");
            }
            evaluation.setGradedAt(null);
            evaluation.setGradedByUuid(null);
            rubricEvaluationRepository.save(evaluation);
            reopened = true;
        }
        if (!reopened) {
            return;
        }

        lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(lineItem.getUuid(), enrollment.getUuid())
                .ifPresent(lineItemScoreRepository::delete);
        recalculateAssessmentForEnrollment(enrollment.getUuid(), assessment);
        recalculateCourseFinalGrade(enrollment.getCourseUuid(), enrollment.getUuid());
    }

    private CourseAssessmentLineItem ensureAssignmentLineItem(UUID assignmentUuid, BigDecimal fallbackMaxScore) {
        Optional<CourseAssessmentLineItem> existing = lineItemRepository.findByAssignmentUuid(assignmentUuid);
        if (existing.isPresent()) {
            return existing.get();
        }
        Assignment assignment = assignmentRepository.findByUuid(assignmentUuid).orElse(null);
        if (assignment == null) {
            return null;
        }
        UUID courseUuid = resolveCourseUuidForAssignment(assignment);
        if (courseUuid == null) {
            return null;
        }
        CourseAssessment assessment = resolveOrCreateDerivedAssessment(courseUuid);
        return createDerivedLineItem(assessment, CourseAssessmentLineItemType.ASSIGNMENT,
                assignment.getTitle(), assignmentUuid, null, fallbackMaxScore);
    }

    private CourseAssessmentLineItem ensureQuizLineItem(UUID quizUuid, BigDecimal fallbackMaxScore) {
        Optional<CourseAssessmentLineItem> existing = lineItemRepository.findByQuizUuid(quizUuid);
        if (existing.isPresent()) {
            return existing.get();
        }
        Quiz quiz = quizRepository.findByUuid(quizUuid).orElse(null);
        if (quiz == null) {
            return null;
        }
        UUID courseUuid = resolveCourseUuidForQuiz(quiz);
        if (courseUuid == null) {
            return null;
        }
        CourseAssessment assessment = resolveOrCreateDerivedAssessment(courseUuid);
        return createDerivedLineItem(assessment, CourseAssessmentLineItemType.QUIZ,
                quiz.getTitle(), null, quizUuid, fallbackMaxScore);
    }

    private UUID resolveCourseUuidForAssignment(Assignment assignment) {
        if (assignment.getLessonUuid() != null) {
            return lessonRepository.findByUuid(assignment.getLessonUuid())
                    .map(Lesson::getCourseUuid)
                    .orElse(null);
        }
        return resolveCourseUuidFromClassDefinition(assignment.getClassDefinitionUuid());
    }

    private UUID resolveCourseUuidForQuiz(Quiz quiz) {
        if (quiz.getLessonUuid() != null) {
            return lessonRepository.findByUuid(quiz.getLessonUuid())
                    .map(Lesson::getCourseUuid)
                    .orElse(null);
        }
        return resolveCourseUuidFromClassDefinition(quiz.getClassDefinitionUuid());
    }

    private UUID resolveCourseUuidFromClassDefinition(UUID classDefinitionUuid) {
        if (classDefinitionUuid == null) {
            return null;
        }
        return classDefinitionLookupService.findByUuid(classDefinitionUuid)
                .map(ClassDefinitionLookupService.ClassDefinitionSnapshot::courseUuid)
                .orElse(null);
    }

    /**
     * Picks the assessment that auto-created quiz/assignment line items attach to: the course's
     * first active, non-attendance assessment; creating a points-sum "General" assessment when
     * the course has none configured, so graded work always reaches the final grade.
     */
    private CourseAssessment resolveOrCreateDerivedAssessment(UUID courseUuid) {
        return courseAssessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .filter(assessment -> !Boolean.FALSE.equals(assessment.getActive()))
                .filter(assessment -> !Boolean.TRUE.equals(assessment.getSyncClassAttendance()))
                .findFirst()
                .orElseGet(() -> {
                    CourseAssessment assessment = new CourseAssessment();
                    assessment.setCourseUuid(courseUuid);
                    assessment.setAssessmentType("general");
                    assessment.setTitle("General");
                    assessment.setDescription("Auto-generated assessment for graded quizzes and assignments");
                    assessment.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
                    assessment.setWeightPercentage(ONE_HUNDRED);
                    assessment.setActive(Boolean.TRUE);
                    assessment.setIsRequired(Boolean.TRUE);
                    return courseAssessmentRepository.save(assessment);
                });
    }

    private CourseAssessmentLineItem createDerivedLineItem(
            CourseAssessment assessment,
            CourseAssessmentLineItemType itemType,
            String title,
            UUID assignmentUuid,
            UUID quizUuid,
            BigDecimal fallbackMaxScore
    ) {
        String label = itemType == CourseAssessmentLineItemType.QUIZ ? "Quiz" : "Assignment";
        CourseAssessmentLineItem lineItem = new CourseAssessmentLineItem();
        lineItem.setCourseAssessmentUuid(assessment.getUuid());
        lineItem.setTitle(title == null || title.isBlank() ? label : title);
        lineItem.setDescription("Auto-generated from " + label.toLowerCase() + " grade");
        lineItem.setItemType(itemType);
        lineItem.setAssignmentUuid(assignmentUuid);
        lineItem.setQuizUuid(quizUuid);
        lineItem.setMaxScore(!assessment.getRubricUuids().isEmpty()
                ? rubricsMaxScore(assessment.getRubricUuids())
                : nonPositiveToDefault(fallbackMaxScore));
        // Points-sum line items ignore weight; leave it NULL to satisfy the weight check
        // constraint (weight must be NULL or within (0, 100]). Weighted assessments require a
        // positive weight, so derive a non-distorting default.
        lineItem.setWeightPercentage(usesWeightedLineItems(assessment)
                ? defaultDerivedWeight(assessment)
                : null);
        lineItem.setDisplayOrder(nextDisplayOrder(assessment.getUuid()));
        lineItem.setActive(Boolean.TRUE);
        return lineItemRepository.save(lineItem);
    }

    /** The most a piece of work can score across all its rubrics. */
    private BigDecimal rubricsMaxScore(List<UUID> rubricUuids) {
        return rubricUuids.stream()
                .map(rubricUuid -> {
                    getRubricOrThrow(rubricUuid);
                    return resolveRubricMaxScore(getRubricCriteria(rubricUuid), getRubricScoringLevels(rubricUuid));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * A non-distorting default weight for an auto-created line item on a weighted-average
     * assessment: the average of the assessment's existing positive weights (100 when none),
     * keeping the new item comparable to its peers. The instructor can rebalance afterward.
     */
    private BigDecimal defaultDerivedWeight(CourseAssessment assessment) {
        List<BigDecimal> weights = lineItemRepository
                .findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())
                .stream()
                .map(CourseAssessmentLineItem::getWeightPercentage)
                .filter(weight -> weight != null && weight.compareTo(BigDecimal.ZERO) > 0)
                .toList();
        if (weights.isEmpty()) {
            return ONE_HUNDRED;
        }
        BigDecimal sum = weights.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(weights.size()), DIVISION_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal nonPositiveToDefault(BigDecimal maxScore) {
        return maxScore != null && maxScore.compareTo(BigDecimal.ZERO) > 0 ? maxScore : BigDecimal.valueOf(100);
    }

    /** Whether a must-pass task's recorded score is below the pass mark it is held to. */
    static boolean belowPassMark(CourseAssessmentPolicies.Effective policy, CourseAssessmentLineItem lineItem,
                                 CourseAssessmentLineItemScore score) {
        if (!Boolean.TRUE.equals(lineItem.getMandatoryPass()) || score == null || score.getPercentage() == null) {
            return false;
        }
        BigDecimal passMark = policy.taskPassMark(lineItem.getPassMarkPercentage());
        return passMark != null && score.getPercentage().compareTo(passMark) < 0;
    }

    private static String appendNote(String comments, String note) {
        return comments == null || comments.isBlank() ? note : comments + " (" + note + ")";
    }

    private void applyScoreValues(
            CourseAssessmentLineItemScore score,
            BigDecimal rawScore,
            BigDecimal suppliedMaxScore,
            BigDecimal defaultMaxScore
    ) {
        BigDecimal resolvedMaxScore = suppliedMaxScore != null ? suppliedMaxScore : defaultMaxScore;
        if (rawScore == null || resolvedMaxScore == null) {
            throw new IllegalArgumentException("Both score and max score are required to record a gradebook score");
        }
        if (resolvedMaxScore.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Maximum score must be greater than zero");
        }
        if (rawScore.compareTo(BigDecimal.ZERO) < 0 || rawScore.compareTo(resolvedMaxScore) > 0) {
            throw new IllegalArgumentException("Score must be between 0 and the maximum score");
        }

        BigDecimal percentage = rawScore
                .divide(resolvedMaxScore, DIVISION_SCALE, RoundingMode.HALF_UP)
                .multiply(ONE_HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);

        score.setScore(rawScore);
        score.setMaxScore(resolvedMaxScore);
        score.setPercentage(percentage);
    }

    private void recalculateAssessmentForCourseEnrollments(UUID courseUuid, UUID assessmentUuid) {
        CourseAssessment assessment = getAssessmentOrThrow(courseUuid, assessmentUuid);
        for (CourseEnrollment enrollment : courseEnrollmentRepository.findByCourseUuid(courseUuid)) {
            recalculateAssessmentForEnrollment(enrollment.getUuid(), assessment);
            recalculateCourseFinalGrade(courseUuid, enrollment.getUuid());
        }
    }

    private CourseAssessmentScore recalculateAssessmentForEnrollment(UUID enrollmentUuid, CourseAssessment assessment) {
        List<CourseAssessmentLineItem> lineItems = lineItemRepository
                .findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())
                .stream()
                .filter(lineItem -> !Boolean.FALSE.equals(lineItem.getActive()))
                .toList();

        if (lineItems.isEmpty()) {
            courseAssessmentScoreRepository.deleteByEnrollmentUuidAndAssessmentUuid(enrollmentUuid, assessment.getUuid());
            return null;
        }

        List<UUID> lineItemUuids = lineItems.stream()
                .map(CourseAssessmentLineItem::getUuid)
                .toList();
        Map<UUID, CourseAssessmentLineItemScore> scoresByLineItemUuid = lineItemScoreRepository
                .findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, lineItemUuids)
                .stream()
                .filter(score -> score.getPercentage() != null)
                .collect(Collectors.toMap(CourseAssessmentLineItemScore::getLineItemUuid, Function.identity()));

        CourseAssessmentPolicies.Effective policy = assessmentPolicies.effective(assessment.getCourseUuid());
        MissingWorkRule missingRule = policy.missingWorkFor(assessment);
        OptionalWorkRule optionalRule = policy.optionalWorkFor(assessment);
        List<ScoredLineItem> scoredLineItems = new ArrayList<>();
        for (CourseAssessmentLineItem lineItem : lineItems) {
            // Formative tasks are practice: no part in the component.
            if (lineItem.isFormativeTask()) {
                continue;
            }
            CourseAssessmentLineItemScore lineItemScore = scoresByLineItemUuid.get(lineItem.getUuid());
            if (lineItemScore == null) {
                // No score yet: a required task holds the component (nothing counted) or counts as zero; an optional
                // task is left out or counts as zero, by the component's rule, else the policy's.
                boolean zero = lineItem.isRequiredTask()
                        ? missingRule == MissingWorkRule.SCORE_ZERO && !Boolean.TRUE.equals(lineItem.getMandatoryPass())
                        : optionalRule == OptionalWorkRule.SCORE_ZERO;
                if (zero) {
                    scoredLineItems.add(new ScoredLineItem(lineItem, zeroScore(lineItem, null)));
                }
                continue;
            }
            // Under the zero_task rule a must-pass task below its pass mark counts as nothing in its component; so does
            // a task whose rating fell below a criterion minimum when the policy zeroes such tasks.
            boolean zeroed = (policy.mandatoryTaskFailure() == MandatoryTaskFailure.ZERO_TASK && belowPassMark(policy, lineItem, lineItemScore))
                    || (policy.mandatoryCriterionFailure() == MandatoryTaskFailure.ZERO_TASK
                    && Boolean.TRUE.equals(lineItemScore.getCriteriaGateFailed()) && !Boolean.TRUE.equals(lineItem.getMandatoryPass()));
            scoredLineItems.add(new ScoredLineItem(lineItem, zeroed ? zeroScore(lineItem, lineItemScore) : lineItemScore));
        }

        if (scoredLineItems.isEmpty()) {
            courseAssessmentScoreRepository.deleteByEnrollmentUuidAndAssessmentUuid(enrollmentUuid, assessment.getUuid());
            return null;
        }

        AggregationResult aggregationResult = aggregateAssessmentScore(assessment, scoredLineItems);
        CourseAssessmentScore aggregateScore = courseAssessmentScoreRepository
                .findByEnrollmentUuidAndAssessmentUuid(enrollmentUuid, assessment.getUuid())
                .orElseGet(CourseAssessmentScore::new);

        aggregateScore.setEnrollmentUuid(enrollmentUuid);
        aggregateScore.setAssessmentUuid(assessment.getUuid());
        aggregateScore.setScore(aggregationResult.score());
        aggregateScore.setMaxScore(aggregationResult.maxScore());
        aggregateScore.setPercentage(aggregationResult.percentage());
        aggregateScore.setComments("Derived from " + scoredLineItems.size() + " graded line items");
        aggregateScore.setGradedAt(aggregationResult.gradedAt());
        aggregateScore.setGradedByUuid(null);

        return courseAssessmentScoreRepository.save(aggregateScore);
    }

    private BigDecimal recalculateCourseFinalGrade(UUID courseUuid, UUID enrollmentUuid) {
        CourseEnrollment enrollment = getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        List<CourseAssessment> assessments = courseAssessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid)
                .stream()
                .filter(assessment -> !Boolean.FALSE.equals(assessment.getActive()))
                .toList();
        if (assessments.isEmpty()) {
            enrollment.setFinalGrade(null);
            courseEnrollmentRepository.save(enrollment);
            return null;
        }

        List<UUID> assessmentUuids = assessments.stream()
                .map(CourseAssessment::getUuid)
                .toList();
        Map<UUID, CourseAssessmentScore> componentScoresByAssessmentUuid = courseAssessmentScoreRepository
                .findByEnrollmentUuidAndAssessmentUuidIn(enrollmentUuid, assessmentUuids)
                .stream()
                .collect(Collectors.toMap(CourseAssessmentScore::getAssessmentUuid, Function.identity()));

        BigDecimal weightedScoreTotal = BigDecimal.ZERO;
        BigDecimal appliedWeightTotal = BigDecimal.ZERO;

        for (CourseAssessment assessment : assessments) {
            CourseAssessmentScore componentScore = componentScoresByAssessmentUuid.get(assessment.getUuid());
            if (componentScore == null || componentScore.getPercentage() == null) {
                continue;
            }

            BigDecimal assessmentWeight = defaultWeight(assessment.getWeightPercentage());
            if (assessmentWeight.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            weightedScoreTotal = weightedScoreTotal.add(componentScore.getPercentage().multiply(assessmentWeight));
            appliedWeightTotal = appliedWeightTotal.add(assessmentWeight);
        }

        BigDecimal finalGrade = null;
        if (appliedWeightTotal.compareTo(BigDecimal.ZERO) > 0) {
            // Rounded to the policy's decimal places.
            finalGrade = assessmentPolicies.effective(courseUuid).round(weightedScoreTotal
                    .divide(appliedWeightTotal, DIVISION_SCALE, RoundingMode.HALF_UP));
        }

        enrollment.setFinalGrade(finalGrade);
        courseEnrollmentRepository.save(enrollment);
        courseResultService.decide(enrollment, assessments);
        return finalGrade;
    }

    /** A zero in place of a score: the task's maximum (or the score's), nothing earned. */
    private static CourseAssessmentLineItemScore zeroScore(CourseAssessmentLineItem lineItem, CourseAssessmentLineItemScore from) {
        CourseAssessmentLineItemScore zero = new CourseAssessmentLineItemScore();
        zero.setLineItemUuid(lineItem.getUuid());
        zero.setEnrollmentUuid(from == null ? null : from.getEnrollmentUuid());
        zero.setScore(BigDecimal.ZERO);
        BigDecimal max = from != null && from.getMaxScore() != null ? from.getMaxScore()
                : lineItem.getMaxScore() != null && lineItem.getMaxScore().signum() > 0 ? lineItem.getMaxScore() : ONE_HUNDRED;
        zero.setMaxScore(max);
        zero.setPercentage(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        zero.setGradedAt(from == null ? null : from.getGradedAt());
        return zero;
    }

    private AggregationResult aggregateAssessmentScore(
            CourseAssessment assessment,
            List<ScoredLineItem> scoredLineItems
    ) {
        CourseAssessmentAggregationStrategy aggregationStrategy = assessment.getAggregationStrategy() != null
                ? assessment.getAggregationStrategy()
                : CourseAssessmentAggregationStrategy.POINTS_SUM;

        return switch (aggregationStrategy) {
            case POINTS_SUM -> aggregatePointsSum(scoredLineItems);
            case WEIGHTED_AVERAGE -> aggregateWeightedAverage(scoredLineItems);
            case EQUAL -> aggregateEqual(scoredLineItems);
        };
    }

    /** Every task counts the same: the mean of the percentages. */
    private AggregationResult aggregateEqual(List<ScoredLineItem> scoredLineItems) {
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (ScoredLineItem scoredLineItem : scoredLineItems) {
            if (scoredLineItem.score().getPercentage() == null) {
                continue;
            }
            total = total.add(scoredLineItem.score().getPercentage());
            count++;
        }
        if (count == 0) {
            throw new IllegalStateException("Cannot aggregate equally without a graded line item");
        }
        BigDecimal percentage = total.divide(BigDecimal.valueOf(count), DIVISION_SCALE, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
        LocalDateTime latestGradedAt = scoredLineItems.stream()
                .map(ScoredLineItem::score)
                .map(CourseAssessmentLineItemScore::getGradedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
        return new AggregationResult(percentage, ONE_HUNDRED, percentage, latestGradedAt);
    }

    private AggregationResult aggregatePointsSum(List<ScoredLineItem> scoredLineItems) {
        BigDecimal totalScore = scoredLineItems.stream()
                .map(ScoredLineItem::score)
                .map(CourseAssessmentLineItemScore::getScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalMaxScore = scoredLineItems.stream()
                .map(ScoredLineItem::score)
                .map(CourseAssessmentLineItemScore::getMaxScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalMaxScore.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Cannot aggregate line items without a positive total maximum score");
        }

        BigDecimal percentage = totalScore
                .divide(totalMaxScore, DIVISION_SCALE, RoundingMode.HALF_UP)
                .multiply(ONE_HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);

        LocalDateTime latestGradedAt = scoredLineItems.stream()
                .map(ScoredLineItem::score)
                .map(CourseAssessmentLineItemScore::getGradedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        return new AggregationResult(totalScore, totalMaxScore, percentage, latestGradedAt);
    }

    private AggregationResult aggregateWeightedAverage(List<ScoredLineItem> scoredLineItems) {
        BigDecimal weightedTotal = BigDecimal.ZERO;
        BigDecimal weightTotal = BigDecimal.ZERO;

        for (ScoredLineItem scoredLineItem : scoredLineItems) {
            BigDecimal lineItemWeight = scoredLineItem.lineItem().getWeightPercentage();
            if (lineItemWeight == null || lineItemWeight.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException(
                        "Weighted line item aggregation requires a positive weight for line item " + scoredLineItem.lineItem().getUuid()
                );
            }

            weightedTotal = weightedTotal.add(scoredLineItem.score().getPercentage().multiply(lineItemWeight));
            weightTotal = weightTotal.add(lineItemWeight);
        }

        if (weightTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Cannot aggregate weighted line items without a positive weight total");
        }

        BigDecimal percentage = weightedTotal
                .divide(weightTotal, DIVISION_SCALE, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);

        LocalDateTime latestGradedAt = scoredLineItems.stream()
                .map(ScoredLineItem::score)
                .map(CourseAssessmentLineItemScore::getGradedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        return new AggregationResult(percentage, ONE_HUNDRED, percentage, latestGradedAt);
    }

    /**
     * The task's own rubric pointer follows its gradebook setup: an assignment or quiz carries the
     * first of the rubrics the line item marks against, so screens that read the task itself (the
     * assignment grading panel, previews) show the rubric the course grades it with.
     */
    private void mirrorRubricOntoTask(CourseAssessment assessment, CourseAssessmentLineItem lineItem) {
        List<UUID> rubrics = EffectiveRubrics.of(assessment, lineItem);
        UUID first = rubrics.isEmpty() ? null : rubrics.getFirst();
        if (first == null) {
            return;
        }
        if (lineItem.getAssignmentUuid() != null) {
            assignmentRepository.findByUuid(lineItem.getAssignmentUuid())
                    .filter(assignment -> !first.equals(assignment.getRubricUuid()))
                    .ifPresent(assignment -> {
                        assignment.setRubricUuid(first);
                        assignmentRepository.save(assignment);
                    });
        }
        if (lineItem.getQuizUuid() != null) {
            quizRepository.findByUuid(lineItem.getQuizUuid())
                    .filter(quiz -> !first.equals(quiz.getRubricUuid()))
                    .ifPresent(quiz -> {
                        quiz.setRubricUuid(first);
                        quizRepository.save(quiz);
                    });
        }
    }

    private void applyCreateDefaults(CourseAssessmentLineItem lineItem) {
        if (lineItem.getMandatoryPass() == null) {
            lineItem.setMandatoryPass(Boolean.FALSE);
        }
        if (lineItem.getFormative() == null) {
            lineItem.setFormative(Boolean.FALSE);
        }
        if (lineItem.getRequired() == null) {
            lineItem.setRequired(Boolean.TRUE);
        }
        if (lineItem.getFinalAssessment() == null) {
            lineItem.setFinalAssessment(Boolean.FALSE);
        }
        if (lineItem.getAllowReassessment() == null) {
            lineItem.setAllowReassessment(Boolean.TRUE);
        }
        if (lineItem.getAcademicOnly() == null) {
            lineItem.setAcademicOnly(Boolean.FALSE);
        }
        if (lineItem.getCumulative() == null) {
            lineItem.setCumulative(Boolean.FALSE);
        }
        if (lineItem.getDeliveryContext() == null) {
            lineItem.setDeliveryContext(TaskDeliveryContext.INDEPENDENT);
        }
        if (lineItem.getDisplayOrder() == null && lineItem.getCourseAssessmentUuid() != null) {
            lineItem.setDisplayOrder(nextDisplayOrder(lineItem.getCourseAssessmentUuid()));
        }
        if (lineItem.getActive() == null) {
            lineItem.setActive(Boolean.TRUE);
        }
    }

    private Integer nextDisplayOrder(UUID assessmentUuid) {
        return lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessmentUuid)
                .stream()
                .map(CourseAssessmentLineItem::getDisplayOrder)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .map(maxOrder -> maxOrder + 1)
                .orElse(1);
    }

    /** The editable state of a line item, without its identity or audit columns. */
    private static void copyLineItemState(CourseAssessmentLineItem from, CourseAssessmentLineItem to) {
        to.setCourseAssessmentUuid(from.getCourseAssessmentUuid());
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setLessonUuid(from.getLessonUuid());
        to.setItemType(from.getItemType());
        to.setAssignmentUuid(from.getAssignmentUuid());
        to.setQuizUuid(from.getQuizUuid());
        to.setRubricUuids(from.getRubricUuids() == null ? new ArrayList<>() : new ArrayList<>(from.getRubricUuids()));
        to.setScheduledInstanceUuid(from.getScheduledInstanceUuid());
        to.setMaxScore(from.getMaxScore());
        to.setWeightPercentage(from.getWeightPercentage());
        to.setDisplayOrder(from.getDisplayOrder());
        to.setActive(from.getActive());
        to.setDueAt(from.getDueAt());
        to.setPassMarkPercentage(from.getPassMarkPercentage());
        to.setMandatoryPass(from.getMandatoryPass());
        to.setFormative(from.getFormative());
        to.setRequired(from.getRequired());
        to.setFinalAssessment(from.getFinalAssessment());
        to.setAllowReassessment(from.getAllowReassessment());
        to.setAcademicOnly(from.getAcademicOnly());
        to.setAcademicOnlyReason(from.getAcademicOnlyReason());
        to.setCumulative(from.getCumulative());
        to.setCumulativeReason(from.getCumulativeReason());
        to.setCumulativeOutcomeUuids(from.getCumulativeOutcomeUuids() == null ? new ArrayList<>() : new ArrayList<>(from.getCumulativeOutcomeUuids()));
        to.setDeliveryContext(from.getDeliveryContext());
        to.setExpectedMinutes(from.getExpectedMinutes());
        to.setInstructions(from.getInstructions());
        to.setSubmissionType(from.getSubmissionType());
        to.setResources(from.getResources());
        to.setSourceLineItemUuid(from.getSourceLineItemUuid());
    }

    private void updateLineItemFields(CourseAssessmentLineItem lineItem, CourseAssessmentLineItemDTO dto) {
        if (dto.courseAssessmentUuid() != null) {
            lineItem.setCourseAssessmentUuid(dto.courseAssessmentUuid());
        }
        if (dto.title() != null) {
            lineItem.setTitle(dto.title());
        }
        if (dto.description() != null) {
            lineItem.setDescription(dto.description());
        }
        if (dto.itemType() != null) {
            lineItem.setItemType(dto.itemType());
        }
        lineItem.setAssignmentUuid(dto.assignmentUuid());
        lineItem.setQuizUuid(dto.quizUuid());
        lineItem.setRubricUuids(dto.requestedRubricUuids());
        lineItem.setScheduledInstanceUuid(dto.scheduledInstanceUuid());
        if (dto.lessonUuid() != null) {
            lineItem.setLessonUuid(dto.lessonUuid());
        }
        if (dto.maxScore() != null) {
            lineItem.setMaxScore(dto.maxScore());
        }
        if (dto.weightPercentage() != null) {
            lineItem.setWeightPercentage(dto.weightPercentage());
        }
        if (dto.displayOrder() != null) {
            lineItem.setDisplayOrder(dto.displayOrder());
        }
        if (dto.passMarkPercentage() != null || dto.mandatoryPass() != null) {
            lineItem.setPassMarkPercentage(dto.passMarkPercentage());
        }
        if (dto.mandatoryPass() != null) {
            lineItem.setMandatoryPass(dto.mandatoryPass());
        }
        if (dto.active() != null) {
            lineItem.setActive(dto.active());
        }
        if (dto.dueAt() != null) {
            lineItem.setDueAt(dto.dueAt());
        }
        if (dto.formative() != null) {
            lineItem.setFormative(dto.formative());
        }
        if (dto.required() != null) {
            lineItem.setRequired(dto.required());
        }
        if (dto.finalAssessment() != null) {
            lineItem.setFinalAssessment(dto.finalAssessment());
        }
        if (dto.allowReassessment() != null) {
            lineItem.setAllowReassessment(dto.allowReassessment());
        }
        if (dto.academicOnly() != null) {
            lineItem.setAcademicOnly(dto.academicOnly());
            lineItem.setAcademicOnlyReason(dto.academicOnly() ? dto.academicOnlyReason() : null);
        } else if (dto.academicOnlyReason() != null) {
            lineItem.setAcademicOnlyReason(dto.academicOnlyReason());
        }
        if (dto.cumulative() != null) {
            lineItem.setCumulative(dto.cumulative());
            if (!dto.cumulative()) {
                lineItem.setCumulativeReason(null);
                lineItem.setCumulativeOutcomeUuids(new ArrayList<>());
            }
        }
        if (dto.cumulativeReason() != null) {
            lineItem.setCumulativeReason(dto.cumulativeReason());
        }
        if (dto.cumulativeOutcomeUuids() != null) {
            lineItem.setCumulativeOutcomeUuids(new ArrayList<>(dto.cumulativeOutcomeUuids()));
        }
        if (dto.deliveryContext() != null) {
            lineItem.setDeliveryContext(dto.deliveryContext());
        }
        if (dto.expectedMinutes() != null) {
            lineItem.setExpectedMinutes(dto.expectedMinutes());
        }
        if (dto.instructions() != null) {
            lineItem.setInstructions(dto.instructions());
        }
        if (dto.submissionType() != null) {
            lineItem.setSubmissionType(dto.submissionType());
        }
        if (dto.resources() != null) {
            lineItem.setResources(dto.resources());
        }
    }

    private void validateLineItem(
            CourseAssessment assessment,
            UUID courseUuid,
            CourseAssessmentLineItem lineItem,
            UUID existingLineItemUuid
    ) {
        if (lineItem.getCourseAssessmentUuid() == null || !lineItem.getCourseAssessmentUuid().equals(assessment.getUuid())) {
            throw new IllegalArgumentException("Gradebook line item must belong to the assessment identified in the route");
        }
        if (lineItem.getItemType() == null) {
            throw new IllegalArgumentException("Line item type is required");
        }
        if (lineItem.getTitle() == null || lineItem.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Line item title is required");
        }
        if (lineItem.getDisplayOrder() == null || lineItem.getDisplayOrder() <= 0) {
            throw new IllegalArgumentException("Display order must be a positive integer");
        }
        if (Boolean.TRUE.equals(usesWeightedLineItems(assessment)) && !lineItem.isFormativeTask()) {
            if (lineItem.getWeightPercentage() == null || lineItem.getWeightPercentage().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Weighted assessment components require a positive line item weight percentage");
            }
        }
        // The studio's classification rules: a formative task carries no weight and cannot be a must-pass task; a
        // must-pass task is required; academic-only and cumulative tasks need a reason.
        if (lineItem.isFormativeTask() && Boolean.TRUE.equals(lineItem.getMandatoryPass())) {
            throw new IllegalArgumentException("A formative task is practice only; it cannot be a must-pass task");
        }
        if (Boolean.TRUE.equals(lineItem.getMandatoryPass()) && !lineItem.isRequiredTask()) {
            throw new IllegalArgumentException("A must-pass task is required to complete the course; it cannot be optional");
        }
        if (Boolean.TRUE.equals(lineItem.getAcademicOnly())
                && (lineItem.getAcademicOnlyReason() == null || lineItem.getAcademicOnlyReason().isBlank())) {
            throw new IllegalArgumentException("An academic-only task needs a reason why it gives no competency evidence");
        }
        if (Boolean.TRUE.equals(lineItem.getCumulative())
                && (lineItem.getCumulativeReason() == null || lineItem.getCumulativeReason().isBlank())) {
            throw new IllegalArgumentException("A cumulative task needs a reason and the earlier outcomes it assesses");
        }
        EffectiveRubrics.requireValid(lineItem.getRubricUuids(), assessmentRubricRepository);

        if (Boolean.TRUE.equals(assessment.getSyncClassAttendance())) {
            if (lineItem.getItemType() != CourseAssessmentLineItemType.ATTENDANCE) {
                throw new IllegalArgumentException("Class attendance sync components only support attendance line items");
            }
            if (lineItem.getAssignmentUuid() != null || lineItem.getQuizUuid() != null) {
                throw new IllegalArgumentException("Class attendance sync line items cannot reference assignments or quizzes");
            }
        }

        if (lineItem.getScheduledInstanceUuid() != null) {
            lineItemRepository.findByCourseAssessmentUuidAndScheduledInstanceUuid(assessment.getUuid(), lineItem.getScheduledInstanceUuid())
                    .filter(existing -> !Objects.equals(existing.getUuid(), existingLineItemUuid))
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException("A gradebook line item for this scheduled class instance already exists in the selected assessment");
                    });
        }

        if (lineItem.getLessonUuid() != null) {
            validateLessonCell(assessment, courseUuid, lineItem, existingLineItemUuid);
        }

        if (lineItem.getAssignmentUuid() != null && lineItem.getQuizUuid() != null) {
            throw new IllegalArgumentException("A gradebook line item cannot reference both an assignment and a quiz");
        }
        if (lineItem.getAssignmentUuid() != null) {
            validateAssignmentLineItem(courseUuid, lineItem, existingLineItemUuid);
        }
        if (lineItem.getQuizUuid() != null) {
            validateQuizLineItem(courseUuid, lineItem, existingLineItemUuid);
        }
    }

    /**
     * A task's lesson belongs to this course and the task links only that lesson's work. A per-lesson component
     * grades each lesson through one cell; any other component may hold several tasks of the same lesson.
     */
    private void validateLessonCell(CourseAssessment assessment, UUID courseUuid, CourseAssessmentLineItem lineItem,
                                    UUID existingLineItemUuid) {
        Lesson lesson = lessonRepository.findByUuid(lineItem.getLessonUuid())
                .filter(found -> Objects.equals(found.getCourseUuid(), courseUuid))
                .orElseThrow(() -> new IllegalArgumentException("The line item's lesson must belong to the same course"));
        lineItemRepository.findByCourseAssessmentUuidAndLessonUuid(assessment.getUuid(), lesson.getUuid()).stream()
                .filter(existing -> Boolean.TRUE.equals(assessment.getPerLesson()) && !Objects.equals(existing.getUuid(), existingLineItemUuid))
                .findFirst()
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("This component already has a cell for lesson " + lesson.getLessonNumber());
                });
        if (lineItem.getQuizUuid() != null && quizRepository.findByUuid(lineItem.getQuizUuid())
                .map(quiz -> !lesson.getUuid().equals(quiz.getLessonUuid())).orElse(false)) {
            throw new IllegalArgumentException("A lesson cell can only link a quiz from that lesson");
        }
        if (lineItem.getAssignmentUuid() != null && assignmentRepository.findByUuid(lineItem.getAssignmentUuid())
                .map(assignment -> !lesson.getUuid().equals(assignment.getLessonUuid())).orElse(false)) {
            throw new IllegalArgumentException("A lesson cell can only link an assignment from that lesson");
        }
    }

    private void validateAssignmentLineItem(UUID courseUuid, CourseAssessmentLineItem lineItem, UUID existingLineItemUuid) {
        if (lineItem.getAssignmentUuid() == null) {
            throw new IllegalArgumentException("Assignment line items must reference an assignment UUID");
        }
        if (lineItem.getQuizUuid() != null) {
            throw new IllegalArgumentException("Assignment line items cannot reference a quiz UUID");
        }

        Assignment assignment = assignmentRepository.findByUuid(lineItem.getAssignmentUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Assignment with ID %s not found", lineItem.getAssignmentUuid())));
        Lesson lesson = lessonRepository.findByUuid(assignment.getLessonUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Lesson with ID %s not found", assignment.getLessonUuid())));
        if (!Objects.equals(lesson.getCourseUuid(), courseUuid)) {
            throw new IllegalArgumentException("Assignment line items must reference assignments from the same course");
        }

        lineItemRepository.findByAssignmentUuid(lineItem.getAssignmentUuid())
                .filter(existing -> !Objects.equals(existing.getUuid(), existingLineItemUuid))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("The selected assignment is already linked to another gradebook line item");
                });
    }

    private void validateQuizLineItem(UUID courseUuid, CourseAssessmentLineItem lineItem, UUID existingLineItemUuid) {
        if (lineItem.getQuizUuid() == null) {
            throw new IllegalArgumentException("Quiz line items must reference a quiz UUID");
        }
        if (lineItem.getAssignmentUuid() != null) {
            throw new IllegalArgumentException("Quiz line items cannot reference an assignment UUID");
        }

        Quiz quiz = quizRepository.findByUuid(lineItem.getQuizUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Quiz with ID %s not found", lineItem.getQuizUuid())));
        Lesson lesson = lessonRepository.findByUuid(quiz.getLessonUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Lesson with ID %s not found", quiz.getLessonUuid())));
        if (!Objects.equals(lesson.getCourseUuid(), courseUuid)) {
            throw new IllegalArgumentException("Quiz line items must reference quizzes from the same course");
        }

        lineItemRepository.findByQuizUuid(lineItem.getQuizUuid())
                .filter(existing -> !Objects.equals(existing.getUuid(), existingLineItemUuid))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("The selected quiz is already linked to another gradebook line item");
                });
    }

    private boolean usesWeightedLineItems(CourseAssessment assessment) {
        return (assessment.getAggregationStrategy() != null
                ? assessment.getAggregationStrategy()
                : CourseAssessmentAggregationStrategy.POINTS_SUM) == CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE;
    }

    private BigDecimal defaultWeight(BigDecimal weightPercentage) {
        return weightPercentage != null ? weightPercentage : BigDecimal.ZERO;
    }

    private CourseAssessment getAssessmentOrThrow(UUID courseUuid, UUID assessmentUuid) {
        return courseAssessmentRepository.findByUuidAndCourseUuid(assessmentUuid, courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ASSESSMENT_NOT_FOUND_TEMPLATE, assessmentUuid, courseUuid)));
    }

    private CourseAssessmentLineItem getLineItemOrThrow(UUID assessmentUuid, UUID lineItemUuid) {
        return lineItemRepository.findByUuidAndCourseAssessmentUuid(lineItemUuid, assessmentUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(LINE_ITEM_NOT_FOUND_TEMPLATE, lineItemUuid, assessmentUuid)));
    }

    private CourseEnrollment getEnrollmentOrThrow(UUID courseUuid, UUID enrollmentUuid) {
        return courseEnrollmentRepository.findByUuidAndCourseUuid(enrollmentUuid, courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ENROLLMENT_NOT_FOUND_TEMPLATE, enrollmentUuid, courseUuid)));
    }

    private record ScoredLineItem(CourseAssessmentLineItem lineItem, CourseAssessmentLineItemScore score) {
    }

    private record AggregationResult(
            BigDecimal score,
            BigDecimal maxScore,
            BigDecimal percentage,
            LocalDateTime gradedAt
    ) {
    }

    // ---------------------------------------------------------------- task-specific criteria

    /** The task's selected criteria for one rubric, in the task's order; empty means every criterion. */
    private List<CourseAssessmentLineItemCriterion> selectedCriteria(UUID lineItemUuid, UUID rubricUuid) {
        return lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItemUuid).stream()
                .filter(row -> rubricUuid.equals(row.getRubricUuid()))
                .toList();
    }

    /** The rubric's criteria narrowed to the task's selection, in the task's order. */
    private static List<RubricCriteria> restrictToSelection(List<RubricCriteria> criteria,
                                                            List<CourseAssessmentLineItemCriterion> selection) {
        if (selection.isEmpty()) {
            return criteria;
        }
        Map<UUID, RubricCriteria> byUuid = criteria.stream()
                .collect(Collectors.toMap(RubricCriteria::getUuid, Function.identity()));
        return selection.stream()
                .map(row -> byUuid.get(row.getCriteriaUuid()))
                .filter(Objects::nonNull)
                .toList();
    }

    private static BigDecimal topPoints(List<RubricScoringLevel> scoringLevels) {
        return scoringLevels.stream()
                .map(RubricScoringLevel::getPoints)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .filter(points -> points.signum() > 0)
                .orElseThrow(() -> new IllegalStateException("Cannot score a rubric without a positive scoring level"));
    }

    /**
     * Replaces the task's criteria selection. Every row names one of the task's rubrics and a criterion
     * of that rubric, each criterion once, and the weights add up to 100.
     */
    private void replaceLineItemCriteria(CourseAssessment assessment, CourseAssessmentLineItem lineItem,
                                         List<CourseAssessmentLineItemCriterionDTO> requested) {
        List<UUID> rubrics = EffectiveRubrics.of(assessment, lineItem);
        Set<UUID> seen = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        List<CourseAssessmentLineItemCriterion> rows = new ArrayList<>();
        for (int index = 0; index < requested.size(); index++) {
            CourseAssessmentLineItemCriterionDTO dto = requested.get(index);
            if (!rubrics.contains(dto.rubricUuid())) {
                throw new IllegalArgumentException("Criterion rubric " + dto.rubricUuid()
                        + " is not one of this task's rubrics; attach the rubric to the task first");
            }
            RubricCriteria criterion = rubricCriteriaRepository.findByUuidAndRubricUuid(dto.criteriaUuid(), dto.rubricUuid())
                    .orElseThrow(() -> new IllegalArgumentException("Criterion " + dto.criteriaUuid()
                            + " does not belong to rubric " + dto.rubricUuid()));
            if (!seen.add(criterion.getUuid())) {
                throw new IllegalArgumentException("A criterion can be selected only once per task");
            }
            total = total.add(dto.weightPercentage());
            rows.add(new CourseAssessmentLineItemCriterion(lineItem.getUuid(), dto.rubricUuid(), criterion.getUuid(),
                    dto.weightPercentage().setScale(2, RoundingMode.HALF_UP), index + 1, dto.minimumLevelOrder()));
        }
        if (!rows.isEmpty() && total.setScale(2, RoundingMode.HALF_UP).compareTo(ONE_HUNDRED) != 0) {
            throw new IllegalArgumentException("Criterion weights must add up to 100%; they add up to " + total.setScale(2, RoundingMode.HALF_UP) + "%");
        }
        lineItemCriterionRepository.deleteByLineItemUuid(lineItem.getUuid());
        lineItemCriterionRepository.flush();
        lineItemCriterionRepository.saveAll(rows);
    }

    /**
     * Replaces the task's competency evidence. A row names a competency of this course and its source:
     * one of the task's rubric criteria (within its selection, when it has one) or the task's own mark.
     */
    private void replaceLineItemEvidence(UUID courseUuid, CourseAssessment assessment, CourseAssessmentLineItem lineItem,
                                         List<CourseAssessmentLineItemEvidenceDTO> requested) {
        if (Boolean.TRUE.equals(lineItem.getAcademicOnly()) && !requested.isEmpty()) {
            throw new IllegalArgumentException("\"" + lineItem.getTitle() + "\" is academic only: it gives no competency evidence");
        }
        Set<UUID> competencies = courseCompetencyUuids(courseUuid);
        Set<UUID> rubrics = new HashSet<>(EffectiveRubrics.of(assessment, lineItem));
        Set<UUID> selected = lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItem.getUuid()).stream()
                .map(CourseAssessmentLineItemCriterion::getCriteriaUuid).collect(Collectors.toSet());
        Set<String> seen = new HashSet<>();
        List<CourseAssessmentLineItemEvidence> rows = new ArrayList<>();
        for (int index = 0; index < requested.size(); index++) {
            CourseAssessmentLineItemEvidenceDTO dto = requested.get(index);
            if (!competencies.contains(dto.competencyUuid())) {
                throw new IllegalArgumentException("Competency " + dto.competencyUuid()
                        + " is not one of this course's outcome competencies");
            }
            UUID rubricUuid = null;
            if (dto.criteriaUuid() != null) {
                RubricCriteria criterion = rubricCriteriaRepository.findByUuid(dto.criteriaUuid())
                        .filter(found -> rubrics.contains(found.getRubricUuid()))
                        .orElseThrow(() -> new IllegalArgumentException("Criterion " + dto.criteriaUuid()
                                + " is not one of this task's rubric criteria"));
                if (!selected.isEmpty() && !selected.contains(criterion.getUuid())) {
                    throw new IllegalArgumentException("Criterion " + criterion.getComponentName()
                            + " is not one of the criteria this task is marked on");
                }
                rubricUuid = criterion.getRubricUuid();
            }
            if (!seen.add(dto.competencyUuid() + "|" + dto.criteriaUuid())) {
                throw new IllegalArgumentException("A task can map each criterion, or its own mark, once per competency");
            }
            rows.add(new CourseAssessmentLineItemEvidence(lineItem.getUuid(), dto.competencyUuid(), rubricUuid, dto.criteriaUuid(),
                    dto.weight().setScale(2, RoundingMode.HALF_UP), dto.isFinal(), index + 1, dto.isRequired(),
                    dto.minimumPercentage() == null ? null : dto.minimumPercentage().setScale(2, RoundingMode.HALF_UP)));
        }
        lineItemEvidenceRepository.deleteByLineItemUuid(lineItem.getUuid());
        lineItemEvidenceRepository.flush();
        lineItemEvidenceRepository.saveAll(rows);
    }

    /** Drops evidence whose criterion the task no longer marks on. */
    private void pruneLineItemEvidence(CourseAssessment assessment, CourseAssessmentLineItem lineItem) {
        Set<UUID> rubrics = new HashSet<>(EffectiveRubrics.of(assessment, lineItem));
        Set<UUID> selected = lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItem.getUuid()).stream()
                .map(CourseAssessmentLineItemCriterion::getCriteriaUuid).collect(Collectors.toSet());
        List<CourseAssessmentLineItemEvidence> stale = lineItemEvidenceRepository
                .findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItem.getUuid()).stream()
                .filter(row -> row.getCriteriaUuid() != null
                        && (!rubrics.contains(row.getRubricUuid()) || (!selected.isEmpty() && !selected.contains(row.getCriteriaUuid()))))
                .toList();
        if (!stale.isEmpty()) {
            lineItemEvidenceRepository.deleteAll(stale);
        }
    }

    private Set<UUID> courseCompetencyUuids(UUID courseUuid) {
        return learningOutcomeCompetencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .map(CourseLearningOutcomeCompetency::getUuid).collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseCompetencyAttainmentDTO> getEnrollmentCompetencyAttainment(UUID courseUuid, UUID enrollmentUuid) {
        getEnrollmentOrThrow(courseUuid, enrollmentUuid);
        return competencyAttainmentService.attainment(courseUuid, enrollmentUuid);
    }

    /** Drops selected criteria whose rubric the task no longer marks against. */
    private void pruneLineItemCriteria(CourseAssessment assessment, CourseAssessmentLineItem lineItem) {
        Set<UUID> rubrics = new HashSet<>(EffectiveRubrics.of(assessment, lineItem));
        List<CourseAssessmentLineItemCriterion> stale = lineItemCriterionRepository
                .findByLineItemUuidOrderByDisplayOrderAscIdAsc(lineItem.getUuid()).stream()
                .filter(row -> !rubrics.contains(row.getRubricUuid()))
                .toList();
        if (!stale.isEmpty()) {
            lineItemCriterionRepository.deleteAll(stale);
        }
    }

    private CourseAssessmentLineItemDTO lineItemDto(CourseAssessmentLineItem lineItem) {
        return lineItemDtos(List.of(lineItem)).getFirst();
    }

    /** Line item DTOs with their criteria selection, named, in one batch. */
    private List<CourseAssessmentLineItemDTO> lineItemDtos(List<CourseAssessmentLineItem> lineItems) {
        if (lineItems.isEmpty()) {
            return List.of();
        }
        List<CourseAssessmentLineItemCriterion> rows = lineItemCriterionRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(
                lineItems.stream().map(CourseAssessmentLineItem::getUuid).toList());
        Map<UUID, String> rubricTitles = rows.isEmpty() ? Map.of() : assessmentRubricRepository
                .findByUuidIn(rows.stream().map(CourseAssessmentLineItemCriterion::getRubricUuid).distinct().toList()).stream()
                .collect(Collectors.toMap(AssessmentRubric::getUuid, rubric -> Objects.toString(rubric.getTitle(), "")));
        List<CourseAssessmentLineItemEvidence> evidence = lineItemEvidenceRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(
                lineItems.stream().map(CourseAssessmentLineItem::getUuid).toList());
        Map<UUID, String> names = new HashMap<>();
        Stream.concat(rows.stream().map(CourseAssessmentLineItemCriterion::getCriteriaUuid),
                        evidence.stream().map(CourseAssessmentLineItemEvidence::getCriteriaUuid))
                .filter(Objects::nonNull).distinct()
                .forEach(criteriaUuid -> rubricCriteriaRepository.findByUuid(criteriaUuid)
                        .ifPresent(c -> names.put(c.getUuid(), c.getComponentName())));
        Map<UUID, String> competencyNames = evidence.isEmpty() ? Map.of() : learningOutcomeCompetencyRepository
                .findByUuidIn(evidence.stream().map(CourseAssessmentLineItemEvidence::getCompetencyUuid).distinct().toList()).stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, CourseLearningOutcomeCompetency::getName));
        Map<UUID, List<CourseAssessmentLineItemCriterionDTO>> byItem = new HashMap<>();
        for (CourseAssessmentLineItemCriterion row : rows) {
            byItem.computeIfAbsent(row.getLineItemUuid(), key -> new ArrayList<>()).add(new CourseAssessmentLineItemCriterionDTO(
                    row.getRubricUuid(), rubricTitles.get(row.getRubricUuid()), row.getCriteriaUuid(), names.get(row.getCriteriaUuid()),
                    row.getWeightPercentage(), row.getMinimumLevelOrder(), row.getDisplayOrder()));
        }
        Map<UUID, List<CourseAssessmentLineItemEvidenceDTO>> evidenceByItem = new HashMap<>();
        for (CourseAssessmentLineItemEvidence row : evidence) {
            evidenceByItem.computeIfAbsent(row.getLineItemUuid(), key -> new ArrayList<>()).add(new CourseAssessmentLineItemEvidenceDTO(
                    row.getCompetencyUuid(), competencyNames.get(row.getCompetencyUuid()), row.getRubricUuid(), row.getCriteriaUuid(),
                    row.getCriteriaUuid() == null ? null : names.get(row.getCriteriaUuid()), row.getEvidenceWeight(),
                    row.getCountsAsFinal(), row.getRequired(), row.getMinimumPercentage(), row.getDisplayOrder()));
        }
        return lineItems.stream()
                .map(item -> CourseAssessmentLineItemFactory.toDTO(item, byItem.getOrDefault(item.getUuid(), List.of()),
                        evidenceByItem.getOrDefault(item.getUuid(), List.of())))
                .toList();
    }

    private record ValidatedRubricSelection(
            RubricCriteria criteria,
            RubricScoringLevel scoringLevel,
            String comments
    ) {
    }
}
