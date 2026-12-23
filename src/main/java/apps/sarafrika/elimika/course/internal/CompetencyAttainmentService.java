package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluation;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluationRow;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemScore;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRowRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.util.enums.CompetencyAttainmentStatus;
import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Decides where a learner stands on each competency of a course from the evidence its tasks map onto
 * the competency. A piece of evidence is the learner's rating on one rubric criterion (its points over
 * the rubric's top level) or the task's own percentage. Only graded evidence counts; the competency's
 * aggregation turns the pieces into one score. The competency is attained when that score reaches the
 * threshold, at least the minimum number of separate tasks reach the threshold on their own evidence,
 * final evidence is present when required, and every required source reaches its minimum. While some
 * mapped evidence is still ungraded a shortfall is not final (insufficient evidence); once everything
 * is graded it is not attained.
 */
@Component
@RequiredArgsConstructor
public class CompetencyAttainmentService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemScoreRepository scoreRepository;
    private final CourseAssessmentLineItemRubricEvaluationRepository evaluationRepository;
    private final CourseAssessmentLineItemRubricEvaluationRowRepository evaluationRowRepository;
    private final RubricCriteriaRepository criteriaRepository;
    private final RubricScoringLevelRepository scoringLevelRepository;

    @Transactional(readOnly = true)
    public List<CourseCompetencyAttainmentDTO> attainment(UUID courseUuid, UUID enrollmentUuid) {
        List<CourseLearningOutcome> outcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        if (competencies.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidenceByCompetency = evidenceRepository
                .findByCompetencyUuidInOrderByDisplayOrderAscIdAsc(competencies.stream().map(CourseLearningOutcomeCompetency::getUuid).toList())
                .stream().collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getCompetencyUuid));
        Set<UUID> lineItemUuids = evidenceByCompetency.values().stream().flatMap(List::stream)
                .map(CourseAssessmentLineItemEvidence::getLineItemUuid).collect(Collectors.toSet());
        Map<UUID, CourseAssessmentLineItem> lineItems = activeLineItems(courseUuid, lineItemUuids);
        Map<UUID, Graded> taskGrades = taskGrades(enrollmentUuid, lineItems.keySet());
        Map<Key, Graded> criterionGrades = criterionGrades(enrollmentUuid, lineItems.keySet());
        Map<UUID, String> criteriaNames = new HashMap<>();
        evidenceByCompetency.values().stream().flatMap(List::stream)
                .map(CourseAssessmentLineItemEvidence::getCriteriaUuid).filter(Objects::nonNull).distinct()
                .forEach(uuid -> criteriaRepository.findByUuid(uuid)
                        .ifPresent(criterion -> criteriaNames.put(uuid, criterion.getComponentName())));

        List<CourseCompetencyAttainmentDTO> result = new ArrayList<>();
        // In the creator's order.
        for (CourseLearningOutcomeCompetency competency : competencies) {
            List<CourseCompetencyAttainmentDTO.Evidence> pieces = new ArrayList<>();
            for (CourseAssessmentLineItemEvidence row : evidenceByCompetency.getOrDefault(competency.getUuid(), List.of())) {
                CourseAssessmentLineItem item = lineItems.get(row.getLineItemUuid());
                if (item == null) {
                    continue;
                }
                Graded graded = row.getCriteriaUuid() == null
                        ? taskGrades.get(item.getUuid())
                        : criterionGrades.get(new Key(item.getUuid(), row.getCriteriaUuid()));
                pieces.add(new CourseCompetencyAttainmentDTO.Evidence(item.getUuid(), item.getTitle(), row.getRubricUuid(),
                        row.getCriteriaUuid(), row.getCriteriaUuid() == null ? null : criteriaNames.get(row.getCriteriaUuid()),
                        row.getEvidenceWeight(), Boolean.TRUE.equals(row.getCountsAsFinal()) || Boolean.TRUE.equals(item.getFinalAssessment()),
                        row.getRequired(), row.getMinimumPercentage(),
                        graded == null ? null : graded.percentage(), graded == null ? null : graded.gradedAt()));
            }
            result.add(decide(outcomesOf(outcomes, competency), competency, pieces));
        }
        return result;
    }

    /** The competencies a learner must attain to pass the course that are not attained; empty when they all are. */
    @Transactional(readOnly = true)
    public List<CourseCompetencyAttainmentDTO> unattainedRequired(UUID courseUuid, UUID enrollmentUuid) {
        return attainment(courseUuid, enrollmentUuid).stream()
                .filter(row -> Boolean.TRUE.equals(row.requiredForCompletion()))
                .filter(row -> row.status() == CompetencyAttainmentStatus.NOT_ATTAINED)
                .toList();
    }

    /** The outcomes a competency serves, as the DTO names them, in outcome order. */
    public static List<CourseCompetencyAttainmentDTO.Outcome> outcomesOf(List<CourseLearningOutcome> outcomes,
                                                                        CourseLearningOutcomeCompetency competency) {
        return outcomes.stream().filter(outcome -> competency.servesOutcome(outcome.getUuid()))
                .map(outcome -> new CourseCompetencyAttainmentDTO.Outcome(outcome.getUuid(), outcome.getCode(), outcome.getDescription()))
                .toList();
    }

    static CourseCompetencyAttainmentDTO decide(List<CourseCompetencyAttainmentDTO.Outcome> outcomes,
                                                CourseLearningOutcomeCompetency competency,
                                                List<CourseCompetencyAttainmentDTO.Evidence> pieces) {
        List<CourseCompetencyAttainmentDTO.Evidence> graded = pieces.stream().filter(p -> p.percentage() != null).toList();
        boolean allGraded = graded.size() == pieces.size();
        int minimumTasks = competency.getMinimumQualifyingTasks() == null ? 1 : competency.getMinimumQualifyingTasks();
        BigDecimal threshold = competency.getAttainmentThresholdPercentage() == null
                ? new BigDecimal("70.00") : competency.getAttainmentThresholdPercentage();
        // A task qualifies when its own evidence for the competency (its sources, weighted) reaches the threshold.
        Map<UUID, List<CourseCompetencyAttainmentDTO.Evidence>> byTask = graded.stream()
                .collect(Collectors.groupingBy(CourseCompetencyAttainmentDTO.Evidence::lineItemUuid, LinkedHashMap::new, Collectors.toList()));
        int gradedTasks = byTask.size();
        int qualifyingTasks = (int) byTask.values().stream()
                .map(taskPieces -> aggregate(CompetencyEvidenceAggregation.WEIGHTED, taskPieces))
                .filter(taskScore -> taskScore != null && taskScore.compareTo(threshold) >= 0)
                .count();
        boolean finalPresent = graded.stream().anyMatch(p -> Boolean.TRUE.equals(p.countsAsFinal()));
        boolean requiredMet = pieces.stream().filter(p -> Boolean.TRUE.equals(p.required()))
                .allMatch(p -> p.percentage() != null
                        && p.percentage().compareTo(p.minimumPercentage() == null ? threshold : p.minimumPercentage()) >= 0);
        BigDecimal score = aggregate(competency.getEvidenceAggregation(), graded);
        boolean attained = score != null && score.compareTo(threshold) >= 0 && qualifyingTasks >= minimumTasks
                && (!Boolean.TRUE.equals(competency.getFinalEvidenceRequired()) || finalPresent) && requiredMet;
        CompetencyAttainmentStatus status;
        if (pieces.isEmpty()) {
            status = CompetencyAttainmentStatus.NO_EVIDENCE_MAPPED;
        } else if (attained) {
            status = CompetencyAttainmentStatus.ATTAINED;
        } else if (!allGraded) {
            // More evidence is still to come, so the decision is not final.
            status = CompetencyAttainmentStatus.INSUFFICIENT_EVIDENCE;
        } else {
            status = CompetencyAttainmentStatus.NOT_ATTAINED;
        }
        return new CourseCompetencyAttainmentDTO(competency.getUuid(), competency.getName(), competency.getCode(),
                outcomes, threshold, minimumTasks, competency.getEvidenceAggregation(),
                competency.getRequiredForCompletion(), competency.getFinalEvidenceRequired(), competency.getWalletEligible(),
                score, qualifyingTasks, gradedTasks, requiredMet, finalPresent, status, List.copyOf(pieces));
    }

    static BigDecimal aggregate(CompetencyEvidenceAggregation aggregation, List<CourseCompetencyAttainmentDTO.Evidence> graded) {
        if (graded.isEmpty()) {
            return null;
        }
        CompetencyEvidenceAggregation mode = aggregation == null ? CompetencyEvidenceAggregation.WEIGHTED : aggregation;
        return switch (mode) {
            case LATEST -> graded.stream()
                    .max(Comparator.comparing(CourseCompetencyAttainmentDTO.Evidence::gradedAt,
                            Comparator.nullsFirst(Comparator.naturalOrder())))
                    .map(CourseCompetencyAttainmentDTO.Evidence::percentage).orElse(null);
            case MEAN -> graded.stream().map(CourseCompetencyAttainmentDTO.Evidence::percentage)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(graded.size()), 2, RoundingMode.HALF_UP);
            case WEIGHTED -> {
                BigDecimal weighted = BigDecimal.ZERO;
                BigDecimal weights = BigDecimal.ZERO;
                for (CourseCompetencyAttainmentDTO.Evidence piece : graded) {
                    BigDecimal weight = piece.evidenceWeight() == null ? BigDecimal.ONE : piece.evidenceWeight();
                    weighted = weighted.add(piece.percentage().multiply(weight));
                    weights = weights.add(weight);
                }
                yield weights.signum() == 0 ? null : weighted.divide(weights, 2, RoundingMode.HALF_UP);
            }
        };
    }

    private Map<UUID, CourseAssessmentLineItem> activeLineItems(UUID courseUuid, Set<UUID> lineItemUuids) {
        if (lineItemUuids.isEmpty()) {
            return Map.of();
        }
        Set<UUID> activeAssessments = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .filter(assessment -> !Boolean.FALSE.equals(assessment.getActive()))
                .map(CourseAssessment::getUuid).collect(Collectors.toSet());
        Map<UUID, CourseAssessmentLineItem> items = new HashMap<>();
        for (UUID uuid : lineItemUuids) {
            lineItemRepository.findByUuid(uuid)
                    .filter(item -> !Boolean.FALSE.equals(item.getActive()) && activeAssessments.contains(item.getCourseAssessmentUuid()))
                    .ifPresent(item -> items.put(item.getUuid(), item));
        }
        return items;
    }

    /** A task's own mark: its score row's percentage, unless excused. */
    private Map<UUID, Graded> taskGrades(UUID enrollmentUuid, Set<UUID> lineItemUuids) {
        if (lineItemUuids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Graded> grades = new HashMap<>();
        for (CourseAssessmentLineItemScore score : scoreRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, lineItemUuids)) {
            if (score.getPercentage() != null && !Boolean.TRUE.equals(score.getExcused())) {
                grades.put(score.getLineItemUuid(), new Graded(score.getPercentage(), score.getGradedAt()));
            }
        }
        return grades;
    }

    /** A criterion rating as a share of its rubric's top level, from completed evaluations only. */
    private Map<Key, Graded> criterionGrades(UUID enrollmentUuid, Set<UUID> lineItemUuids) {
        if (lineItemUuids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, BigDecimal> topPoints = new HashMap<>();
        Map<Key, Graded> grades = new HashMap<>();
        for (CourseAssessmentLineItemRubricEvaluation evaluation
                : evaluationRepository.findByEnrollmentUuidAndLineItemUuidIn(enrollmentUuid, lineItemUuids)) {
            if (evaluation.getStatus() != CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED) {
                continue;
            }
            BigDecimal top = topPoints.computeIfAbsent(evaluation.getRubricUuid(), rubricUuid ->
                    scoringLevelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid).stream()
                            .map(RubricScoringLevel::getPoints).filter(Objects::nonNull)
                            .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO));
            if (top.signum() <= 0) {
                continue;
            }
            for (CourseAssessmentLineItemRubricEvaluationRow row : evaluationRowRepository.findByEvaluationUuid(evaluation.getUuid())) {
                if (row.getPoints() == null) {
                    continue;
                }
                BigDecimal percentage = row.getPoints().multiply(ONE_HUNDRED).divide(top, 2, RoundingMode.HALF_UP);
                grades.put(new Key(evaluation.getLineItemUuid(), row.getCriteriaUuid()), new Graded(percentage, evaluation.getGradedAt()));
            }
        }
        return grades;
    }

    private record Key(UUID lineItemUuid, UUID criteriaUuid) {
    }

    private record Graded(BigDecimal percentage, LocalDateTime gradedAt) {
    }
}
