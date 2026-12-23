package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentSimulationDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.util.enums.CompetencyAttainmentStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;
import java.util.Locale;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads a course's assessment configuration as one piece, finds its problems, and runs a
 * hypothetical learner through it with the same rules the gradebook applies: component
 * aggregation, the final grade, the policy's gates and the competency rules. A simulated task
 * percentage stands for every criterion rating on it.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseAssessmentPreview {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    /** Builder steps, in builder order; each issue names the one where it is fixed. */
    public static final String COURSE = "course", OUTCOMES = "outcomes", COMPETENCIES = "competencies", EVALUATION = "evaluation",
            STRUCTURE = "structure", LESSONS = "lessons", TASKS = "tasks", POLICY = "policy";
    /** Outcome statements that open with these are hard to observe. */
    private static final Set<String> WEAK_VERBS = Set.of("understand", "know", "learn", "appreciate", "be");

    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository criterionRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final LessonRepository lessonRepository;
    private final AssessmentRubricRepository rubricRepository;
    private final RubricCriteriaRepository rubricCriteriaRepository;
    private final RubricScoringLevelRepository scoringLevelRepository;
    private final CourseAssessmentPolicies policies;
    private final RubricVersions rubricVersions;

    // ------------------------------------------------------------------ preview

    public CourseAssessmentPreviewDTO preview(UUID courseUuid) {
        Loaded loaded = load(courseUuid);
        List<CourseAssessmentPreviewDTO.Issue> issues = new ArrayList<>();
        var policy = policies.read(courseUuid);
        var effective = policies.effective(courseUuid);

        // Components and tasks.
        BigDecimal componentTotal = BigDecimal.ZERO;
        List<CourseAssessmentPreviewDTO.Component> components = new ArrayList<>();
        for (CourseAssessment assessment : loaded.assessments) {
            BigDecimal weight = nz(assessment.getWeightPercentage());
            componentTotal = componentTotal.add(weight);
            List<CourseAssessmentLineItem> items = loaded.itemsByAssessment.getOrDefault(assessment.getUuid(), List.of());
            boolean weighted = assessment.getAggregationStrategy() == CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE;
            boolean equal = assessment.getAggregationStrategy() == CourseAssessmentAggregationStrategy.EQUAL;
            boolean attendance = Boolean.TRUE.equals(assessment.getSyncClassAttendance());
            BigDecimal taskTotal = weighted ? BigDecimal.ZERO : null;
            List<CourseAssessmentPreviewDTO.Task> tasks = new ArrayList<>();
            long summative = items.stream().filter(item -> !item.isFormativeTask()).count();
            BigDecimal pointsTotal = items.stream().filter(item -> !item.isFormativeTask())
                    .map(item -> item.getMaxScore() == null ? BigDecimal.ZERO : item.getMaxScore()).reduce(BigDecimal.ZERO, BigDecimal::add);
            for (CourseAssessmentLineItem item : items) {
                List<UUID> rubrics = EffectiveRubrics.of(assessment, item);
                int criteria = loaded.criteriaByItem.getOrDefault(item.getUuid(), List.of()).size();
                int evidence = loaded.evidenceByItem.getOrDefault(item.getUuid(), List.of()).size();
                // The task's share of its component: its weight, an equal share, or its points over the component's.
                BigDecimal share = item.isFormativeTask() ? BigDecimal.ZERO
                        : weighted ? nz(item.getWeightPercentage())
                        : equal ? (summative == 0 ? BigDecimal.ZERO : ONE_HUNDRED.divide(BigDecimal.valueOf(summative), 4, RoundingMode.HALF_UP))
                        : pointsTotal.signum() == 0 ? BigDecimal.ZERO : nz(item.getMaxScore()).multiply(ONE_HUNDRED).divide(pointsTotal, 4, RoundingMode.HALF_UP);
                BigDecimal contribution = weight.multiply(share).divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
                tasks.add(new CourseAssessmentPreviewDTO.Task(item.getUuid(), item.getTitle(),
                        item.getLessonUuid() == null ? null : loaded.lessonNumbers.get(item.getLessonUuid()),
                        item.getWeightPercentage(), item.getMaxScore(), rubrics.size(), criteria, evidence,
                        Boolean.TRUE.equals(item.getMandatoryPass()), item.getPassMarkPercentage(),
                        item.isFormativeTask(), item.isRequiredTask(), Boolean.TRUE.equals(item.getFinalAssessment()),
                        Boolean.TRUE.equals(item.getAcademicOnly()), contribution));
                if (item.isFormativeTask()) {
                    if (item.getWeightPercentage() != null && item.getWeightPercentage().signum() > 0) {
                        issues.add(warning("FORMATIVE_WEIGHTED", "\"" + item.getTitle() + "\" is formative, so its weight of " + plain(item.getWeightPercentage()) + "% is ignored", "task", item.getUuid(), TASKS));
                    }
                    if (Boolean.TRUE.equals(item.getMandatoryPass())) {
                        issues.add(error("FORMATIVE_MUST_PASS", "\"" + item.getTitle() + "\" is formative and cannot be a must-pass task", "task", item.getUuid(), TASKS));
                    }
                    if (evidence > 0) {
                        issues.add(warning("FORMATIVE_EVIDENCE", "\"" + item.getTitle() + "\" is formative but feeds competency evidence; only graded work counts", "task", item.getUuid(), TASKS));
                    }
                }
                if (Boolean.TRUE.equals(item.getMandatoryPass()) && !item.isRequiredTask()) {
                    issues.add(error("MUST_PASS_OPTIONAL", "\"" + item.getTitle() + "\" must be passed but is marked optional", "task", item.getUuid(), TASKS));
                }
                if (Boolean.TRUE.equals(item.getAcademicOnly())) {
                    if (item.getAcademicOnlyReason() == null || item.getAcademicOnlyReason().isBlank()) {
                        issues.add(error("ACADEMIC_ONLY_NO_REASON", "\"" + item.getTitle() + "\" is academic only but gives no reason", "task", item.getUuid(), TASKS));
                    }
                } else if (evidence == 0 && !attendance && !item.isFormativeTask()) {
                    issues.add(warning("TASK_NO_EVIDENCE", "\"" + item.getTitle() + "\" feeds no competency; mark it academic only with a reason if that is intended", "task", item.getUuid(), TASKS));
                }
                if (Boolean.TRUE.equals(item.getCumulative()) && (item.getCumulativeReason() == null || item.getCumulativeReason().isBlank()
                        || item.getCumulativeOutcomeUuids() == null || item.getCumulativeOutcomeUuids().isEmpty())) {
                    issues.add(error("CUMULATIVE_INCOMPLETE", "\"" + item.getTitle() + "\" is cumulative but names no reason or earlier outcomes", "task", item.getUuid(), TASKS));
                }
                if (weighted && !item.isFormativeTask()) {
                    if (item.getWeightPercentage() == null || item.getWeightPercentage().signum() <= 0) {
                        issues.add(error("TASK_WEIGHT_MISSING", "\"" + item.getTitle() + "\" has no weight under the weighted component \"" + assessment.getTitle() + "\"", "task", item.getUuid(), STRUCTURE));
                    } else {
                        taskTotal = taskTotal.add(item.getWeightPercentage());
                    }
                }
                if (rubrics.isEmpty() && !attendance && (item.getMaxScore() == null || item.getMaxScore().signum() <= 0)) {
                    issues.add(error("TASK_NO_SCALE", "\"" + item.getTitle() + "\" has neither a rubric nor a maximum score", "task", item.getUuid(), TASKS));
                }
                for (UUID rubricUuid : rubrics) {
                    AssessmentRubric rubric = loaded.rubrics.get(rubricUuid);
                    if (rubric == null) {
                        issues.add(error("RUBRIC_MISSING", "\"" + item.getTitle() + "\" marks against a rubric that no longer exists", "task", item.getUuid(), TASKS));
                        continue;
                    }
                    if (rubricCriteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid).isEmpty()
                            || scoringLevelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid).isEmpty()) {
                        issues.add(error("RUBRIC_INCOMPLETE", "Rubric \"" + rubric.getTitle() + "\" (used by \"" + item.getTitle() + "\") has no criteria or no scoring levels", "rubric", rubricUuid, EVALUATION));
                    }
                    if (rubric.getSupersededByUuid() != null) {
                        issues.add(warning("RUBRIC_OUTDATED", "\"" + item.getTitle() + "\" marks against \"" + rubric.getTitle() + "\" v" + RubricVersions.versionOf(rubric) + " while a newer version exists", "rubric", rubricUuid, TASKS));
                    }
                }
                if (Boolean.TRUE.equals(item.getMandatoryPass()) && effective.taskPassMark(item.getPassMarkPercentage()) == null) {
                    issues.add(warning("MUST_PASS_NO_MARK", "\"" + item.getTitle() + "\" must be passed but has no pass mark, and the course has none either", "task", item.getUuid(), TASKS));
                }
            }
            if (Boolean.TRUE.equals(assessment.getIsRequired()) && items.isEmpty() && !attendance) {
                issues.add(error("COMPONENT_EMPTY", "Required component \"" + assessment.getTitle() + "\" has no tasks", "component", assessment.getUuid(), STRUCTURE));
            }
            if (weighted && taskTotal != null && !items.isEmpty() && taskTotal.setScale(2, RoundingMode.HALF_UP).compareTo(ONE_HUNDRED) != 0) {
                issues.add(error("TASK_WEIGHTS_UNBALANCED", "Tasks under \"" + assessment.getTitle() + "\" weigh " + plain(taskTotal) + "%, not 100%", "component", assessment.getUuid(), STRUCTURE));
            }
            if (Boolean.TRUE.equals(assessment.getMustPass()) && effective.componentPassMark(assessment.getPassMarkPercentage()) == null) {
                issues.add(warning("COMPONENT_MUST_PASS_NO_MARK", "\"" + assessment.getTitle() + "\" must be passed but has no pass mark, and the course has none either", "component", assessment.getUuid(), STRUCTURE));
            }
            components.add(new CourseAssessmentPreviewDTO.Component(assessment.getUuid(), assessment.getTitle(), assessment.getWeightPercentage(),
                    assessment.getAggregationStrategy(), Boolean.TRUE.equals(assessment.getIsRequired()), attendance,
                    Boolean.TRUE.equals(assessment.getMustPass()), assessment.getPassMarkPercentage(), tasks, taskTotal));
        }
        if (loaded.assessments.isEmpty()) {
            issues.add(error("NO_COMPONENTS", "The course has no assessment components", "course", courseUuid, STRUCTURE));
        } else if (componentTotal.setScale(2, RoundingMode.HALF_UP).compareTo(ONE_HUNDRED) != 0) {
            issues.add(error("COMPONENT_WEIGHTS_UNBALANCED", "Component weights add up to " + plain(componentTotal) + "%, not 100%", "course", courseUuid, STRUCTURE));
        }
        boolean hasAttendance = loaded.assessments.stream().anyMatch(a -> Boolean.TRUE.equals(a.getSyncClassAttendance()));
        if (effective.minimumAttendancePercentage() != null && !hasAttendance) {
            issues.add(warning("ATTENDANCE_GATE_NO_COMPONENT", "The policy sets a minimum attendance but the course has no attendance component", "policy", courseUuid, POLICY));
        }
        if (!Boolean.TRUE.equals(policy.saved())) {
            issues.add(warning("POLICY_DEFAULT", "No assessment policy saved: only the pass mark applies", "policy", courseUuid, POLICY));
        }
        if (effective.passMarkPercentage() == null) {
            issues.add(warning("NO_PASS_MARK", "The course has no pass mark: any graded result passes", "policy", courseUuid, POLICY));
        }

        // Lessons without a task.
        for (Lesson lesson : loaded.lessons) {
            boolean covered = loaded.itemsByAssessment.values().stream().flatMap(List::stream)
                    .anyMatch(item -> lesson.getUuid().equals(item.getLessonUuid()));
            if (!covered) {
                issues.add(warning("LESSON_NO_TASK", "Lesson " + lesson.getLessonNumber() + " \"" + lesson.getTitle() + "\" has no graded task", "lesson", lesson.getUuid(), TASKS));
            }
        }

        // Competency coverage: planned evidence, not learner attainment.
        List<CourseAssessmentPreviewDTO.Competency> competencies = new ArrayList<>();
        Set<UUID> outcomesWithEvidence = new HashSet<>();
        Set<UUID> outcomesWithCompetency = new HashSet<>();
        for (CourseLearningOutcomeCompetency competency : loaded.competencies) {
            Map<UUID, List<CourseAssessmentLineItemEvidence>> byItem = loaded.evidenceByCompetency.getOrDefault(competency.getUuid(), List.of())
                    .stream().filter(row -> loaded.itemsByUuid.containsKey(row.getLineItemUuid()))
                    .collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getLineItemUuid, LinkedHashMap::new, Collectors.toList()));
            List<CourseAssessmentPreviewDTO.CompetencyTask> tasks = byItem.entrySet().stream()
                    .map(entry -> new CourseAssessmentPreviewDTO.CompetencyTask(entry.getKey(), loaded.itemsByUuid.get(entry.getKey()).getTitle(),
                            entry.getValue().size(), Boolean.TRUE.equals(loaded.itemsByUuid.get(entry.getKey()).getFinalAssessment())
                                    || entry.getValue().stream().anyMatch(row -> Boolean.TRUE.equals(row.getCountsAsFinal()))))
                    .toList();
            boolean finalMapped = tasks.stream().anyMatch(CourseAssessmentPreviewDTO.CompetencyTask::finalEvidence);
            int minimum = competency.getMinimumQualifyingTasks() == null ? 1 : competency.getMinimumQualifyingTasks();
            boolean coverageOk = tasks.size() >= minimum && (!Boolean.TRUE.equals(competency.getFinalEvidenceRequired()) || finalMapped);
            List<CourseLearningOutcome> served = loaded.outcomes.stream().filter(o -> competency.servesOutcome(o.getUuid())).toList();
            served.forEach(o -> outcomesWithCompetency.add(o.getUuid()));
            if (!tasks.isEmpty()) {
                served.forEach(o -> outcomesWithEvidence.add(o.getUuid()));
            }
            if (served.isEmpty()) {
                issues.add(error("COMPETENCY_NO_OUTCOME", "Competency \"" + competency.getName() + "\" serves no learning outcome", "competency", competency.getUuid(), COMPETENCIES));
            }
            if (tasks.isEmpty()) {
                issues.add(Boolean.TRUE.equals(competency.getRequiredForCompletion())
                        ? error("COMPETENCY_UNMAPPED", "Competency \"" + competency.getName() + "\" is required to pass but no task feeds it evidence", "competency", competency.getUuid(), COMPETENCIES)
                        : warning("COMPETENCY_UNMAPPED", "Competency \"" + competency.getName() + "\" has no evidence mapped", "competency", competency.getUuid(), COMPETENCIES));
            } else if (tasks.size() < minimum) {
                issues.add(error("COMPETENCY_TOO_FEW_TASKS", "Competency \"" + competency.getName() + "\" needs " + minimum + " qualifying tasks but only " + tasks.size() + " feed it", "competency", competency.getUuid(), COMPETENCIES));
            } else if (Boolean.TRUE.equals(competency.getFinalEvidenceRequired()) && !finalMapped) {
                issues.add(error("COMPETENCY_NO_FINAL", "Competency \"" + competency.getName() + "\" requires final evidence but no mapped evidence is marked final", "competency", competency.getUuid(), COMPETENCIES));
            }
            competencies.add(new CourseAssessmentPreviewDTO.Competency(competency.getUuid(), competency.getCode(), competency.getName(),
                    served.stream().map(CourseLearningOutcome::getCode).toList(), served.stream().map(CourseLearningOutcome::getUuid).toList(),
                    competency.getAttainmentThresholdPercentage(), minimum, competency.getEvidenceAggregation(),
                    Boolean.TRUE.equals(competency.getRequiredForCompletion()), Boolean.TRUE.equals(competency.getFinalEvidenceRequired()),
                    tasks, tasks.size(), finalMapped, coverageOk));
        }
        // Outcomes: each needs a competency with planned evidence; the rest are content notes.
        Map<String, List<CourseLearningOutcome>> byStandard = new HashMap<>();
        for (CourseLearningOutcome outcome : loaded.outcomes) {
            if (outcome.getPerformanceStandard() != null && !outcome.getPerformanceStandard().isBlank()) {
                byStandard.computeIfAbsent(outcome.getPerformanceStandard().trim().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(outcome);
            }
        }
        for (CourseLearningOutcome outcome : loaded.outcomes) {
            String label = outcome.getCode() == null ? "Outcome" : outcome.getCode();
            if (!outcomesWithCompetency.contains(outcome.getUuid())) {
                issues.add(error("OUTCOME_UNCOVERED", label + " \"" + outcome.getDescription() + "\" has no competency, so it cannot be assessed", "outcome", outcome.getUuid(), OUTCOMES));
            } else if (!outcomesWithEvidence.contains(outcome.getUuid())) {
                issues.add(error("OUTCOME_UNCOVERED", label + " \"" + outcome.getDescription() + "\" has no competency with evidence from a task", "outcome", outcome.getUuid(), OUTCOMES));
            }
            String verb = firstWord(outcome.getDescription());
            if (WEAK_VERBS.contains(verb)) {
                issues.add(note("OUTCOME_WEAK_VERB", label + " starts with \"" + verb + "\", which is hard to observe. Try an action such as perform, identify or play", "outcome", outcome.getUuid(), OUTCOMES));
            }
            if (outcome.getPerformanceStandard() == null || outcome.getPerformanceStandard().isBlank()) {
                issues.add(note("OUTCOME_NO_STANDARD", label + " has no performance standard", "outcome", outcome.getUuid(), OUTCOMES));
            } else if (byStandard.get(outcome.getPerformanceStandard().trim().toLowerCase(Locale.ROOT)).size() > 1) {
                issues.add(note("OUTCOME_SHARED_STANDARD", label + " shares its performance standard with another outcome. Say what good performance looks like for this one", "outcome", outcome.getUuid(), OUTCOMES));
            }
            if (outcome.getLearningDomain() == null) {
                issues.add(note("OUTCOME_NO_DOMAIN", label + " has no learning domain", "outcome", outcome.getUuid(), OUTCOMES));
            }
        }
        if (loaded.outcomes.isEmpty()) {
            issues.add(warning("NO_OUTCOMES", "The course has no learning outcomes", "course", courseUuid, OUTCOMES));
        }
        if (loaded.competencies.isEmpty()) {
            issues.add(warning("NO_COMPETENCIES", "The course has no competencies", "course", courseUuid, COMPETENCIES));
        }
        // Step readiness. A step nobody has started is a to-do, not a failure.
        Map<String, Boolean> started = new LinkedHashMap<>();
        started.put(COURSE, true);
        started.put(OUTCOMES, !loaded.outcomes.isEmpty());
        started.put(COMPETENCIES, !loaded.competencies.isEmpty());
        started.put(EVALUATION, loaded.competencies.stream().anyMatch(c -> !c.getRubricUuids().isEmpty()) || !loaded.rubrics.isEmpty());
        started.put(STRUCTURE, !loaded.assessments.isEmpty());
        started.put(LESSONS, !loaded.lessons.isEmpty());
        started.put(TASKS, !loaded.itemsByUuid.isEmpty());
        started.put(POLICY, Boolean.TRUE.equals(policy.saved()));
        List<CourseAssessmentPreviewDTO.Step> steps = new ArrayList<>();
        int valid = 0;
        for (Map.Entry<String, Boolean> entry : started.entrySet()) {
            String key = entry.getKey();
            int errors = (int) issues.stream().filter(i -> key.equals(i.step()) && "error".equals(i.severity())).count();
            int warnings = (int) issues.stream().filter(i -> key.equals(i.step()) && "warning".equals(i.severity())).count();
            int notes = (int) issues.stream().filter(i -> key.equals(i.step()) && "note".equals(i.severity())).count();
            String state = !entry.getValue() && errors + warnings > 0 ? "not_started"
                    : errors > 0 ? "needs_fixing" : notes > 0 ? "valid_with_notes" : "valid";
            if (state.startsWith("valid")) {
                valid++;
            }
            steps.add(new CourseAssessmentPreviewDTO.Step(key, state, errors, warnings, notes));
        }
        boolean ready = issues.stream().noneMatch(issue -> "error".equals(issue.severity()));
        return new CourseAssessmentPreviewDTO(courseUuid, policy, components, componentTotal, competencies, issues, steps, valid, steps.size(), ready);
    }

    // --------------------------------------------------------------- simulation

    public CourseAssessmentSimulationDTO.Result simulate(UUID courseUuid, CourseAssessmentSimulationDTO.Request request) {
        Loaded loaded = load(courseUuid);
        var policy = policies.effective(courseUuid);
        BigDecimal fallback = request == null || request.defaultPercentage() == null ? ONE_HUNDRED : request.defaultPercentage();
        Map<UUID, BigDecimal> overrides = request == null || request.taskPercentages() == null ? Map.of() : request.taskPercentages();
        BigDecimal attendancePct = request == null || request.attendancePercentage() == null ? fallback : request.attendancePercentage();
        List<String> reasons = new ArrayList<>();

        Map<UUID, BigDecimal> taskPct = new HashMap<>();
        boolean anyMustPassFailed = false;
        List<CourseAssessmentSimulationDTO.Component> components = new ArrayList<>();
        BigDecimal weightedTotal = BigDecimal.ZERO;
        BigDecimal weightApplied = BigDecimal.ZERO;
        BigDecimal attendanceResult = null;
        for (CourseAssessment assessment : loaded.assessments) {
            boolean attendance = Boolean.TRUE.equals(assessment.getSyncClassAttendance());
            List<CourseAssessmentLineItem> items = loaded.itemsByAssessment.getOrDefault(assessment.getUuid(), List.of());
            List<CourseAssessmentSimulationDTO.Task> tasks = new ArrayList<>();
            BigDecimal percentage;
            if (attendance) {
                percentage = attendancePct.setScale(2, RoundingMode.HALF_UP);
                attendanceResult = percentage;
            } else if (items.isEmpty()) {
                percentage = null;
            } else {
                BigDecimal scoreSum = BigDecimal.ZERO;
                BigDecimal maxSum = BigDecimal.ZERO;
                BigDecimal wSum = BigDecimal.ZERO;
                BigDecimal wTotal = BigDecimal.ZERO;
                for (CourseAssessmentLineItem item : items) {
                    BigDecimal pct = overrides.getOrDefault(item.getUuid(), fallback).setScale(2, RoundingMode.HALF_UP);
                    taskPct.put(item.getUuid(), pct);
                    BigDecimal passMark = policy.taskPassMark(item.getPassMarkPercentage());
                    boolean below = Boolean.TRUE.equals(item.getMandatoryPass()) && passMark != null && pct.compareTo(passMark) < 0;
                    anyMustPassFailed |= below;
                    BigDecimal counted = below && policy.mandatoryTaskFailure() == MandatoryTaskFailure.ZERO_TASK ? BigDecimal.ZERO.setScale(2) : pct;
                    if (below) {
                        reasons.add("\"" + item.getTitle() + "\" scored " + plain(pct) + "% against a pass mark of " + plain(passMark) + "%"
                                + (policy.mandatoryTaskFailure() == MandatoryTaskFailure.ZERO_TASK ? ": counted as zero" : ": blocks the course result"));
                    }
                    tasks.add(new CourseAssessmentSimulationDTO.Task(item.getUuid(), item.getTitle(), pct, counted, below));
                    BigDecimal max = item.getMaxScore() == null || item.getMaxScore().signum() <= 0 ? ONE_HUNDRED : item.getMaxScore();
                    scoreSum = scoreSum.add(max.multiply(counted).divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP));
                    maxSum = maxSum.add(max);
                    BigDecimal w = nz(item.getWeightPercentage());
                    wSum = wSum.add(counted.multiply(w));
                    wTotal = wTotal.add(w);
                }
                percentage = assessment.getAggregationStrategy() == CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE
                        ? (wTotal.signum() == 0 ? null : wSum.divide(wTotal, 2, RoundingMode.HALF_UP))
                        : (maxSum.signum() == 0 ? null : scoreSum.multiply(ONE_HUNDRED).divide(maxSum, 2, RoundingMode.HALF_UP));
            }
            components.add(new CourseAssessmentSimulationDTO.Component(assessment.getUuid(), assessment.getTitle(), assessment.getWeightPercentage(), percentage, tasks));
            BigDecimal weight = nz(assessment.getWeightPercentage());
            if (percentage != null && weight.signum() > 0) {
                weightedTotal = weightedTotal.add(percentage.multiply(weight));
                weightApplied = weightApplied.add(weight);
            }
        }
        BigDecimal finalGrade = weightApplied.signum() == 0 ? null : weightedTotal.divide(weightApplied, 2, RoundingMode.HALF_UP);

        CourseResultStatus result;
        if (finalGrade == null) {
            result = CourseResultStatus.IN_PROGRESS;
            reasons.add("Nothing to grade: no component has a task");
        } else if (policy.passMarkPercentage() != null && finalGrade.compareTo(policy.passMarkPercentage()) < 0) {
            result = CourseResultStatus.FAILED;
            reasons.add("Final grade " + plain(finalGrade) + "% is below the pass mark of " + plain(policy.passMarkPercentage()) + "%");
        } else if (policy.minimumAttendancePercentage() != null && attendanceResult != null && attendanceResult.compareTo(policy.minimumAttendancePercentage()) < 0) {
            result = CourseResultStatus.FAILED;
            reasons.add("Attendance " + plain(attendanceResult) + "% is below the minimum of " + plain(policy.minimumAttendancePercentage()) + "%");
        } else if (anyMustPassFailed && policy.mandatoryTaskFailure() == MandatoryTaskFailure.BLOCK_COMPLETION) {
            result = CourseResultStatus.FAILED;
        } else {
            result = CourseResultStatus.PASSED;
        }

        // Competencies: a task's percentage stands for every criterion rating on it.
        List<CourseCompetencyAttainmentDTO> competencies = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (CourseLearningOutcomeCompetency competency : loaded.competencies) {
            List<CourseCompetencyAttainmentDTO.Evidence> pieces = new ArrayList<>();
            for (CourseAssessmentLineItemEvidence row : loaded.evidenceByCompetency.getOrDefault(competency.getUuid(), List.of())) {
                CourseAssessmentLineItem item = loaded.itemsByUuid.get(row.getLineItemUuid());
                if (item == null) {
                    continue;
                }
                pieces.add(new CourseCompetencyAttainmentDTO.Evidence(item.getUuid(), item.getTitle(), row.getRubricUuid(), row.getCriteriaUuid(),
                        null, row.getEvidenceWeight(), Boolean.TRUE.equals(row.getCountsAsFinal()) || Boolean.TRUE.equals(item.getFinalAssessment()),
                        row.getRequired(), row.getMinimumPercentage(), taskPct.get(item.getUuid()), now));
            }
            competencies.add(CompetencyAttainmentService.decide(CompetencyAttainmentService.outcomesOf(loaded.outcomes, competency), competency, pieces));
        }
        if (result == CourseResultStatus.PASSED) {
            List<String> unattained = competencies.stream()
                    .filter(c -> Boolean.TRUE.equals(c.requiredForCompletion()) && c.status() == CompetencyAttainmentStatus.NOT_ATTAINED)
                    .map(CourseCompetencyAttainmentDTO::competencyName).toList();
            if (!unattained.isEmpty()) {
                result = CourseResultStatus.FAILED;
                reasons.add("Required competencies not attained: " + String.join(", ", unattained));
            }
        }
        if (result == CourseResultStatus.PASSED && reasons.isEmpty()) {
            reasons.add("Final grade " + plain(finalGrade) + "%" + (policy.passMarkPercentage() == null ? "" : " meets the pass mark of " + plain(policy.passMarkPercentage()) + "%"));
        }
        return new CourseAssessmentSimulationDTO.Result(components, finalGrade, policy.passMarkPercentage(), result, reasons, competencies);
    }

    // ------------------------------------------------------------------ loading

    private record Loaded(List<CourseAssessment> assessments, Map<UUID, List<CourseAssessmentLineItem>> itemsByAssessment,
                          Map<UUID, CourseAssessmentLineItem> itemsByUuid, Map<UUID, List<CourseAssessmentLineItemCriterion>> criteriaByItem,
                          Map<UUID, List<CourseAssessmentLineItemEvidence>> evidenceByItem, Map<UUID, List<CourseAssessmentLineItemEvidence>> evidenceByCompetency,
                          List<CourseLearningOutcome> outcomes, List<CourseLearningOutcomeCompetency> competencies,
                          List<Lesson> lessons, Map<UUID, Integer> lessonNumbers, Map<UUID, AssessmentRubric> rubrics) {
    }

    private Loaded load(UUID courseUuid) {
        List<CourseAssessment> assessments = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .filter(a -> !Boolean.FALSE.equals(a.getActive())).toList();
        Map<UUID, List<CourseAssessmentLineItem>> itemsByAssessment = new LinkedHashMap<>();
        for (CourseAssessment assessment : assessments) {
            itemsByAssessment.put(assessment.getUuid(), lineItemRepository
                    .findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid()).stream()
                    .filter(item -> !Boolean.FALSE.equals(item.getActive())).toList());
        }
        Map<UUID, CourseAssessmentLineItem> itemsByUuid = itemsByAssessment.values().stream().flatMap(List::stream)
                .collect(Collectors.toMap(CourseAssessmentLineItem::getUuid, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        List<UUID> itemUuids = new ArrayList<>(itemsByUuid.keySet());
        Map<UUID, List<CourseAssessmentLineItemCriterion>> criteriaByItem = itemUuids.isEmpty() ? Map.of()
                : criterionRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(itemUuids).stream()
                .collect(Collectors.groupingBy(CourseAssessmentLineItemCriterion::getLineItemUuid));
        List<CourseAssessmentLineItemEvidence> evidence = itemUuids.isEmpty() ? List.of()
                : evidenceRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(itemUuids);
        List<CourseLearningOutcome> outcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        List<Lesson> lessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid).stream()
                .filter(lesson -> !Boolean.FALSE.equals(lesson.getActive())).toList();
        List<UUID> rubricUuids = new ArrayList<>();
        for (CourseAssessment assessment : assessments) {
            for (CourseAssessmentLineItem item : itemsByAssessment.get(assessment.getUuid())) {
                rubricUuids.addAll(EffectiveRubrics.of(assessment, item));
            }
        }
        Map<UUID, AssessmentRubric> rubrics = rubricUuids.isEmpty() ? Map.of()
                : rubricRepository.findByUuidIn(rubricUuids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(AssessmentRubric::getUuid, Function.identity()));
        return new Loaded(assessments, itemsByAssessment, itemsByUuid, criteriaByItem,
                evidence.stream().collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getLineItemUuid)),
                evidence.stream().collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getCompetencyUuid)),
                outcomes, competencies, lessons,
                lessons.stream().collect(Collectors.toMap(Lesson::getUuid, Lesson::getLessonNumber, (a, b) -> a)), rubrics);
    }

    private static CourseAssessmentPreviewDTO.Issue error(String code, String message, String type, UUID uuid, String step) {
        return new CourseAssessmentPreviewDTO.Issue("error", code, message, type, uuid, step);
    }

    private static CourseAssessmentPreviewDTO.Issue warning(String code, String message, String type, UUID uuid, String step) {
        return new CourseAssessmentPreviewDTO.Issue("warning", code, message, type, uuid, step);
    }

    private static CourseAssessmentPreviewDTO.Issue note(String code, String message, String type, UUID uuid, String step) {
        return new CourseAssessmentPreviewDTO.Issue("note", code, message, type, uuid, step);
    }

    private static String firstWord(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        int space = trimmed.indexOf(' ');
        return (space < 0 ? trimmed : trimmed.substring(0, space)).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String plain(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
