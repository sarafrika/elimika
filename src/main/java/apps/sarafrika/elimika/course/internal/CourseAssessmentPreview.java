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
import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.SimulationScenario;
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
        if (effective.penalisesLateWork() && loaded.itemsByUuid.values().stream().noneMatch(item -> item.getDueAt() != null)) {
            issues.add(warning("LATE_PENALTY_NO_DUE_DATES", "The policy deducts " + plain(effective.latePenaltyPoints()) + " points for late work but no task has a due date", "policy", courseUuid, POLICY));
        }
        if (Boolean.FALSE.equals(policy.certificateEnabled())) {
            issues.add(note("CERTIFICATE_DISABLED", "Learners get their result and competencies but no certificate", "policy", courseUuid, POLICY));
        }

        // Lessons without a task, unless deliberately not assessed; and the lesson plan against what the tasks assess.
        Map<UUID, String> competencyNames = loaded.competencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, CourseLearningOutcomeCompetency::getName, (a, b) -> a));
        for (Lesson lesson : loaded.lessons) {
            List<CourseAssessmentLineItem> lessonTasks = loaded.itemsByAssessment.values().stream().flatMap(List::stream)
                    .filter(item -> lesson.getUuid().equals(item.getLessonUuid())).toList();
            if (lessonTasks.isEmpty() && !Boolean.TRUE.equals(lesson.getAssessmentExempt())) {
                issues.add(warning("LESSON_NO_TASK", "Lesson " + lesson.getLessonNumber() + " \"" + lesson.getTitle() + "\" has no graded task", "lesson", lesson.getUuid(), TASKS));
            }
            Set<UUID> assessed = lessonTasks.stream()
                    .flatMap(item -> loaded.evidenceByItem.getOrDefault(item.getUuid(), List.of()).stream())
                    .map(CourseAssessmentLineItemEvidence::getCompetencyUuid).collect(Collectors.toSet());
            for (UUID planned : lesson.getPlannedCompetencyUuids() == null ? List.<UUID>of() : lesson.getPlannedCompetencyUuids()) {
                String name = competencyNames.get(planned);
                if (name != null && !assessed.contains(planned) && !Boolean.TRUE.equals(lesson.getAssessmentExempt())) {
                    issues.add(note("LESSON_PLAN_NOT_ASSESSED", "Lesson " + lesson.getLessonNumber() + " plans \"" + name
                            + "\" but no task in it assesses it yet", "lesson", lesson.getUuid(), LESSONS));
                }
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

    /** The inputs a run works on, after a scenario (if any) has filled them in. */
    private record Inputs(SimulationScenario scenario, String note, BigDecimal fallback, Map<UUID, BigDecimal> overrides,
                          BigDecimal attendancePct, boolean attendanceExcused, Set<UUID> missing, Set<UUID> late,
                          Set<UUID> gateFailed, Map<UUID, Integer> attempts) {
    }

    public CourseAssessmentSimulationDTO.Result simulate(UUID courseUuid, CourseAssessmentSimulationDTO.Request request) {
        Loaded loaded = load(courseUuid);
        CourseAssessmentPolicies.Effective policy = policies.effective(courseUuid);
        Inputs in = inputs(request, loaded, policy);
        List<CourseAssessmentSimulationDTO.Reason> reasons = new ArrayList<>();

        Map<UUID, BigDecimal> evidencePct = new HashMap<>();     // what the competencies see: the task's own percentage
        boolean incomplete = false;
        boolean mandatoryFail = false;
        BigDecimal attendanceResult = null;
        record Row(CourseAssessment assessment, BigDecimal percentage, boolean leftOut, boolean held,
                   List<CourseAssessmentSimulationDTO.Task> tasks) {
        }
        List<Row> rows = new ArrayList<>();
        for (CourseAssessment assessment : loaded.assessments) {
            boolean attendance = Boolean.TRUE.equals(assessment.getSyncClassAttendance());
            List<CourseAssessmentLineItem> items = loaded.itemsByAssessment.getOrDefault(assessment.getUuid(), List.of());
            List<CourseAssessmentSimulationDTO.Task> tasks = new ArrayList<>();
            BigDecimal percentage = null;
            boolean leftOut = false;
            boolean held = false;
            if (attendance) {
                if (in.attendanceExcused) {
                    if (policy.allExcused() == AllExcusedRule.HOLD_INCOMPLETE) {
                        held = true;
                        reasons.add(reason("ALL_EXCUSED_HELD", "The learner was excused from every session, and the policy holds the result",
                                "Record attendance for a session, or set the policy to leave attendance out.", "attendance", assessment.getUuid()));
                    } else {
                        leftOut = true;
                    }
                } else {
                    percentage = in.attendancePct.setScale(2, RoundingMode.HALF_UP);
                    attendanceResult = percentage;
                }
            } else if (!items.isEmpty()) {
                MissingWorkRule missingRule = policy.missingWorkFor(assessment);
                OptionalWorkRule optionalRule = policy.optionalWorkFor(assessment);
                boolean weighted = assessment.getAggregationStrategy() == CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE;
                boolean equal = assessment.getAggregationStrategy() == CourseAssessmentAggregationStrategy.EQUAL;
                BigDecimal scoreSum = BigDecimal.ZERO, maxSum = BigDecimal.ZERO, wSum = BigDecimal.ZERO, wTotal = BigDecimal.ZERO, eqSum = BigDecimal.ZERO;
                int eqCount = 0;
                boolean blocked = false;
                for (CourseAssessmentLineItem item : items) {
                    boolean mustPass = Boolean.TRUE.equals(item.getMandatoryPass());
                    BigDecimal passMark = policy.taskPassMark(item.getPassMarkPercentage());
                    int attempt = Math.max(1, in.attempts.getOrDefault(item.getUuid(), 1));
                    if (item.isFormativeTask()) {
                        tasks.add(new CourseAssessmentSimulationDTO.Task(item.getUuid(), item.getTitle(), true, item.isRequiredTask(), mustPass, passMark,
                                attempt, false, false, false, false, in.overrides.getOrDefault(item.getUuid(), in.fallback), null, false, "practice"));
                        continue;
                    }
                    if (in.missing.contains(item.getUuid())) {
                        BigDecimal counted = null;
                        String requirement;
                        if (item.isRequiredTask()) {
                            if (mustPass || missingRule == MissingWorkRule.HOLD_INCOMPLETE) {
                                blocked = true;
                                requirement = "incomplete";
                                reasons.add(reason("MISSING_REQUIRED", "\"" + item.getTitle() + "\" has no approved attempt",
                                        "Submit this assessment.", "task", item.getUuid()));
                            } else {
                                counted = BigDecimal.ZERO.setScale(2);
                                requirement = "not_met";
                                reasons.add(reason("MISSING_ZERO", "\"" + item.getTitle() + "\" has no approved attempt and counts as zero",
                                        "Submit this assessment.", "task", item.getUuid()));
                            }
                        } else if (optionalRule == OptionalWorkRule.SCORE_ZERO) {
                            counted = BigDecimal.ZERO.setScale(2);
                            requirement = "not_met";
                        } else {
                            requirement = "left_out";
                        }
                        tasks.add(new CourseAssessmentSimulationDTO.Task(item.getUuid(), item.getTitle(), false, item.isRequiredTask(), mustPass, passMark,
                                attempt, true, false, false, false, null, counted, false, requirement));
                        if (counted != null) {
                            BigDecimal max = maxOf(item);
                            scoreSum = scoreSum.add(BigDecimal.ZERO);
                            maxSum = maxSum.add(max);
                            wTotal = wTotal.add(nz(item.getWeightPercentage()));
                            eqCount++;
                        }
                        continue;
                    }
                    BigDecimal pct = in.overrides.getOrDefault(item.getUuid(), in.fallback).setScale(2, RoundingMode.HALF_UP);
                    boolean capped = false;
                    if (attempt > 1 && policy.capsReassessments() && pct.compareTo(policy.reassessmentCapPercentage()) > 0) {
                        pct = policy.reassessmentCapPercentage().setScale(2, RoundingMode.HALF_UP);
                        capped = true;
                    }
                    boolean late = in.late.contains(item.getUuid()) && policy.penalisesLateWork();
                    if (late) {
                        pct = pct.subtract(policy.latePenaltyPoints()).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                    }
                    evidencePct.put(item.getUuid(), pct);
                    boolean gateFailed = in.gateFailed.contains(item.getUuid());
                    boolean below = mustPass && passMark != null && pct.compareTo(passMark) < 0;
                    BigDecimal counted = pct;
                    if (below) {
                        if (policy.mandatoryTaskFailure() == MandatoryTaskFailure.ZERO_TASK) {
                            counted = BigDecimal.ZERO.setScale(2);
                            reasons.add(reason("MUST_PASS_ZERO", "\"" + item.getTitle() + "\" scored " + plain(pct) + "% against a pass mark of "
                                    + plain(passMark) + "% and counts as zero", "Retake \"" + item.getTitle() + "\".", "task", item.getUuid()));
                        } else {
                            mandatoryFail = true;
                            reasons.add(reason("MUST_PASS_BELOW", "\"" + item.getTitle() + "\" scored " + plain(pct) + "%. This must-pass task needs "
                                    + plain(passMark) + "%", "Retake \"" + item.getTitle() + "\".", "task", item.getUuid()));
                        }
                    }
                    if (gateFailed) {
                        if (policy.mandatoryCriterionFailure() == MandatoryTaskFailure.ZERO_TASK && !mustPass) {
                            counted = BigDecimal.ZERO.setScale(2);
                            reasons.add(reason("CRITERION_ZERO", "A rating in \"" + item.getTitle() + "\" fell below a criterion minimum, so the task counts as zero",
                                    "Retake \"" + item.getTitle() + "\" and reach the minimum rating.", "task", item.getUuid()));
                        } else {
                            mandatoryFail = true;
                            reasons.add(reason("CRITERION_BELOW", "A rating in \"" + item.getTitle() + "\" fell below a criterion minimum",
                                    "Retake \"" + item.getTitle() + "\" and reach the minimum rating.", "task", item.getUuid()));
                        }
                    }
                    tasks.add(new CourseAssessmentSimulationDTO.Task(item.getUuid(), item.getTitle(), false, item.isRequiredTask(), mustPass, passMark,
                            attempt, false, late, capped, gateFailed, pct, counted, below, below || gateFailed ? "not_met" : "met"));
                    BigDecimal max = maxOf(item);
                    scoreSum = scoreSum.add(max.multiply(counted).divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP));
                    maxSum = maxSum.add(max);
                    BigDecimal w = nz(item.getWeightPercentage());
                    wSum = wSum.add(counted.multiply(w));
                    wTotal = wTotal.add(w);
                    eqSum = eqSum.add(counted);
                    eqCount++;
                }
                if (blocked) {
                    held = true;
                } else if (weighted) {
                    percentage = wTotal.signum() == 0 ? null : wSum.divide(wTotal, 2, RoundingMode.HALF_UP);
                } else if (equal) {
                    percentage = eqCount == 0 ? null : eqSum.divide(BigDecimal.valueOf(eqCount), 2, RoundingMode.HALF_UP);
                } else {
                    percentage = maxSum.signum() == 0 ? null : scoreSum.multiply(ONE_HUNDRED).divide(maxSum, 2, RoundingMode.HALF_UP);
                }
                if (!held && percentage == null) {
                    leftOut = true;       // nothing counted: every task optional and left out
                }
                BigDecimal componentMark = policy.componentPassMark(assessment.getPassMarkPercentage());
                if (Boolean.TRUE.equals(assessment.getMustPass()) && componentMark != null && percentage != null && percentage.compareTo(componentMark) < 0) {
                    mandatoryFail = true;
                    reasons.add(reason("COMPONENT_BELOW", "\"" + assessment.getTitle() + "\" scored " + plain(percentage) + "%. This component needs "
                            + plain(componentMark) + "%", "Improve the tasks in \"" + assessment.getTitle() + "\".", "component", assessment.getUuid()));
                }
            } else {
                leftOut = true;
            }
            incomplete |= held;
            rows.add(new Row(assessment, percentage, leftOut, held, tasks));
        }

        // The course score: the weighted mean of the components that have one.
        BigDecimal weightedTotal = BigDecimal.ZERO, weightApplied = BigDecimal.ZERO;
        for (Row row : rows) {
            BigDecimal weight = nz(row.assessment().getWeightPercentage());
            if (row.percentage() != null && weight.signum() > 0) {
                weightedTotal = weightedTotal.add(row.percentage().multiply(weight));
                weightApplied = weightApplied.add(weight);
            }
        }
        BigDecimal finalGrade = incomplete || weightApplied.signum() == 0 ? null
                : policy.round(weightedTotal.divide(weightApplied, 4, RoundingMode.HALF_UP));
        List<CourseAssessmentSimulationDTO.Component> components = new ArrayList<>();
        for (Row row : rows) {
            CourseAssessment a = row.assessment();
            BigDecimal weight = nz(a.getWeightPercentage());
            BigDecimal contribution = row.percentage() == null || weightApplied.signum() == 0 ? null
                    : row.percentage().multiply(weight).divide(weightApplied, 2, RoundingMode.HALF_UP);
            boolean tasksMet = row.tasks().stream().noneMatch(t -> "not_met".equals(t.requirement()) && (t.mustPass() || t.gateFailed()));
            BigDecimal componentMark = policy.componentPassMark(a.getPassMarkPercentage());
            boolean componentMet = !Boolean.TRUE.equals(a.getMustPass()) || componentMark == null || row.percentage() == null
                    || row.percentage().compareTo(componentMark) >= 0;
            String requirement = row.held() ? "held" : row.leftOut() ? "left_out" : tasksMet && componentMet ? "met" : "not_met";
            components.add(new CourseAssessmentSimulationDTO.Component(a.getUuid(), a.getTitle(), a.getWeightPercentage(), a.getAggregationStrategy(),
                    Boolean.TRUE.equals(a.getSyncClassAttendance()), Boolean.TRUE.equals(a.getMustPass()), a.getPassMarkPercentage(),
                    row.percentage(), contribution, requirement, row.tasks()));
        }
        if (policy.minimumAttendancePercentage() != null && attendanceResult != null && attendanceResult.compareTo(policy.minimumAttendancePercentage()) < 0) {
            mandatoryFail = true;
            reasons.add(reason("ATTENDANCE_BELOW", "Attendance " + plain(attendanceResult) + "% is below the minimum of " + plain(policy.minimumAttendancePercentage()) + "%",
                    "Attend the remaining sessions.", "attendance", courseUuid));
        }

        // Competencies: a task's percentage stands for every criterion rating on it; a missing task gives no evidence.
        List<CourseCompetencyAttainmentDTO> competencies = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (CourseLearningOutcomeCompetency competency : loaded.competencies) {
            List<CourseCompetencyAttainmentDTO.Evidence> pieces = new ArrayList<>();
            for (CourseAssessmentLineItemEvidence row : loaded.evidenceByCompetency.getOrDefault(competency.getUuid(), List.of())) {
                CourseAssessmentLineItem item = loaded.itemsByUuid.get(row.getLineItemUuid());
                if (item == null || item.isFormativeTask()) {
                    continue;
                }
                pieces.add(new CourseCompetencyAttainmentDTO.Evidence(item.getUuid(), item.getTitle(), row.getRubricUuid(), row.getCriteriaUuid(),
                        null, row.getEvidenceWeight(), Boolean.TRUE.equals(row.getCountsAsFinal()) || Boolean.TRUE.equals(item.getFinalAssessment()),
                        row.getRequired(), row.getMinimumPercentage(), evidencePct.get(item.getUuid()), now));
            }
            competencies.add(CompetencyAttainmentService.decide(CompetencyAttainmentService.outcomesOf(loaded.outcomes, competency), competency, pieces));
        }
        // As in the engine: a required competency the evidence judged not attained holds completion; one the evidence
        // cannot judge yet (nothing mapped, too few tasks) is a configuration gap the preview reports, not a learner failure.
        List<CourseCompetencyAttainmentDTO> unattained = competencies.stream()
                .filter(c -> Boolean.TRUE.equals(c.requiredForCompletion()) && c.status() == CompetencyAttainmentStatus.NOT_ATTAINED).toList();
        for (CourseCompetencyAttainmentDTO c : unattained) {
            reasons.add(reason("COMPETENCY_NOT_ATTAINED", "\"" + c.competencyName() + "\" is not attained"
                    + (c.scorePercentage() == null ? "" : ": " + plain(c.scorePercentage()) + "% against a threshold of " + plain(c.attainmentThresholdPercentage()) + "%, "
                    + c.qualifyingTasks() + " of " + c.minimumQualifyingTasks() + " qualifying tasks"),
                    "Build evidence in the tasks linked to this competency.", "competency", c.competencyUuid()));
        }
        int attained = (int) competencies.stream().filter(c -> c.status() == CompetencyAttainmentStatus.ATTAINED).count();

        // The decision, in the order the engine applies it.
        BigDecimal passMark = policy.passMarkPercentage();
        boolean academicFail = finalGrade != null && passMark != null && finalGrade.compareTo(passMark) < 0;
        String academic = finalGrade == null ? "Incomplete" : academicFail ? "Fail" : "Pass";
        if (academicFail) {
            reasons.add(reason("GRADE_BELOW", "The course score is " + plain(finalGrade) + "%; the pass mark is " + plain(passMark) + "%",
                    "Improve the lowest-scoring component.", "course", courseUuid));
        }
        String outcome = incomplete ? "incomplete" : mandatoryFail ? "mandatory_fail" : academicFail ? "fail" : !unattained.isEmpty() ? "completion_held" : "pass";
        CourseResultStatus result = switch (outcome) {
            case "incomplete" -> CourseResultStatus.IN_PROGRESS;
            case "pass" -> CourseResultStatus.PASSED;
            default -> CourseResultStatus.FAILED;
        };
        String headline = switch (outcome) {
            case "pass" -> "Every requirement is met";
            case "mandatory_fail" -> "Pass".equals(academic) && finalGrade != null
                    ? "The score of " + plain(finalGrade) + "% is a pass, but a mandatory requirement is not met"
                    : "A mandatory requirement is not met";
            case "completion_held" -> "The score of " + plain(finalGrade) + "% is a pass, but completion is held";
            case "fail" -> "The course score is below the pass mark";
            default -> "Some required work is not finished yet";
        };
        if (reasons.isEmpty()) {
            reasons.add(reason("PASSED", "Final grade " + plain(finalGrade) + "%" + (passMark == null ? "" : " meets the pass mark of " + plain(passMark) + "%"),
                    "Nothing is outstanding.", "course", courseUuid));
        }
        return new CourseAssessmentSimulationDTO.Result(in.scenario, in.note, headline, outcome, result, finalGrade, passMark, academic,
                attained, competencies.size(), components, reasons, competencies);
    }

    /** Fills the inputs from a named scenario, then lets anything sent alongside it override. */
    private Inputs inputs(CourseAssessmentSimulationDTO.Request request, Loaded loaded, CourseAssessmentPolicies.Effective policy) {
        SimulationScenario scenario = request == null ? null : request.scenario();
        BigDecimal fallback = ONE_HUNDRED;
        Map<UUID, BigDecimal> overrides = new HashMap<>();
        BigDecimal attendancePct = null;
        boolean attendanceExcused = false;
        Set<UUID> missing = new HashSet<>(), late = new HashSet<>(), gateFailed = new HashSet<>();
        Map<UUID, Integer> attempts = new HashMap<>();
        String note = null;

        List<CourseAssessmentLineItem> graded = loaded.assessments.stream()
                .filter(a -> !Boolean.TRUE.equals(a.getSyncClassAttendance()))
                .flatMap(a -> loaded.itemsByAssessment.getOrDefault(a.getUuid(), List.of()).stream())
                .filter(item -> !item.isFormativeTask()).toList();
        CourseAssessmentLineItem mustPass = graded.stream().filter(i -> Boolean.TRUE.equals(i.getMandatoryPass())).findFirst().orElse(null);
        CourseAssessmentLineItem last = graded.isEmpty() ? null : graded.getLast();
        if (scenario != null) {
            switch (scenario) {
                case PERFECT -> { }
                case LOW_RATINGS -> fallback = new BigDecimal("40.00");
                case MANDATORY_CRITERION -> {
                    CourseAssessmentLineItem withMinimum = graded.stream()
                            .filter(i -> loaded.criteriaByItem.getOrDefault(i.getUuid(), List.of()).stream().anyMatch(c -> c.getMinimumLevelOrder() != null))
                            .findFirst().orElse(null);
                    CourseAssessmentLineItem target = withMinimum != null ? withMinimum : mustPass != null ? mustPass : last;
                    if (target != null) {
                        gateFailed.add(target.getUuid());
                        if (withMinimum == null) {
                            note = "No task sets a criterion minimum, so the simulation treated a rating in \"" + target.getTitle() + "\" as below one.";
                        }
                    } else {
                        note = "The course has no graded task to stage this on.";
                    }
                }
                case MISSING_TASK -> {
                    CourseAssessmentLineItem target = mustPass != null ? mustPass
                            : graded.stream().filter(CourseAssessmentLineItem::isRequiredTask).reduce((a, b) -> b).orElse(last);
                    if (target != null) {
                        missing.add(target.getUuid());
                        if (mustPass == null) {
                            note = "No task is a must-pass task, so the simulation left required task \"" + target.getTitle() + "\" unsubmitted.";
                        }
                    } else {
                        note = "The course has no graded task to leave out.";
                    }
                }
                case COMPETENCY_SHORT -> {
                    CourseLearningOutcomeCompetency target = loaded.competencies.stream()
                            .filter(c -> Boolean.TRUE.equals(c.getRequiredForCompletion())).findFirst()
                            .orElse(loaded.competencies.isEmpty() ? null : loaded.competencies.getFirst());
                    if (target == null) {
                        note = "The course has no competency to stage this on.";
                    } else {
                        List<UUID> feeders = loaded.evidenceByCompetency.getOrDefault(target.getUuid(), List.of()).stream()
                                .map(CourseAssessmentLineItemEvidence::getLineItemUuid).distinct()
                                .filter(uuid -> loaded.itemsByUuid.containsKey(uuid) && !Boolean.TRUE.equals(loaded.itemsByUuid.get(uuid).getMandatoryPass()))
                                .toList();
                        feeders.forEach(uuid -> overrides.put(uuid, new BigDecimal("40.00")));
                        if (feeders.isEmpty()) {
                            note = "Every task feeding \"" + target.getName() + "\" is a must-pass task, so nothing was lowered.";
                        } else if (!Boolean.TRUE.equals(target.getRequiredForCompletion())) {
                            note = "No competency is required to pass, so \"" + target.getName() + "\" was used; completion is not held by it.";
                        }
                    }
                }
                case EXCUSED_ALL -> {
                    attendanceExcused = true;
                    if (loaded.assessments.stream().noneMatch(a -> Boolean.TRUE.equals(a.getSyncClassAttendance()))) {
                        note = "The course has no attendance component, so being excused changes nothing.";
                    }
                }
                case REJECTED -> {
                    if (last != null) {
                        missing.add(last.getUuid());
                    } else {
                        note = "The course has no graded task whose attempt could be rejected.";
                    }
                }
                case REASSESSMENT -> {
                    CourseAssessmentLineItem target = mustPass != null ? mustPass : graded.isEmpty() ? null : graded.getFirst();
                    if (target == null) {
                        note = "The course has no graded task to retake.";
                    } else {
                        CourseAssessment component = loaded.assessments.stream().filter(a -> a.getUuid().equals(target.getCourseAssessmentUuid())).findFirst().orElse(null);
                        boolean allowed = !Boolean.FALSE.equals(target.getAllowReassessment())
                                && (component == null || !Boolean.FALSE.equals(component.getAllowReassessment()))
                                && (policy.maxAttempts() == null || policy.maxAttempts() >= 2);
                        if (allowed) {
                            attempts.put(target.getUuid(), 2);
                            note = "\"" + target.getTitle() + "\" was failed at 40% and retaken at 100%"
                                    + (policy.capsReassessments() ? ", capped at " + plain(policy.reassessmentCapPercentage()) + "% by the policy." : ".");
                        } else {
                            overrides.put(target.getUuid(), new BigDecimal("40.00"));
                            note = "\"" + target.getTitle() + "\" was failed at 40% and a retake is not allowed, so the first attempt stands.";
                        }
                    }
                }
            }
        }
        if (request != null) {
            if (request.defaultPercentage() != null) {
                fallback = request.defaultPercentage();
            }
            if (request.taskPercentages() != null) {
                overrides.putAll(request.taskPercentages());
            }
            if (request.attendancePercentage() != null) {
                attendancePct = request.attendancePercentage();
            }
            if (request.attendanceExcused() != null) {
                attendanceExcused = request.attendanceExcused();
            }
            if (request.missingTaskUuids() != null) {
                missing.addAll(request.missingTaskUuids());
            }
            if (request.lateTaskUuids() != null) {
                late.addAll(request.lateTaskUuids());
            }
            if (request.gateFailedTaskUuids() != null) {
                gateFailed.addAll(request.gateFailedTaskUuids());
            }
            if (request.attempts() != null) {
                attempts.putAll(request.attempts());
            }
        }
        // A scenario is about the work, so attendance stays full unless the request says otherwise; a custom run
        // without an attendance figure uses its default percentage for attendance too.
        BigDecimal attendance = attendancePct != null ? attendancePct : scenario != null ? ONE_HUNDRED : fallback;
        return new Inputs(scenario, note, fallback, overrides, attendance, attendanceExcused, missing, late, gateFailed, attempts);
    }

    private static CourseAssessmentSimulationDTO.Reason reason(String code, String text, String fix, String subjectType, UUID subjectUuid) {
        return new CourseAssessmentSimulationDTO.Reason(code, text, fix, subjectType, subjectUuid);
    }

    private static BigDecimal maxOf(CourseAssessmentLineItem item) {
        return item.getMaxScore() == null || item.getMaxScore().signum() <= 0 ? ONE_HUNDRED : item.getMaxScore();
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
