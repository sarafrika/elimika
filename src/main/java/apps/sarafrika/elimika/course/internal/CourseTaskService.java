package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskRequest;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.RubricCriterionCompetencyLink;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.repository.AssignmentSubmissionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.repository.RubricCriterionCompetencyLinkRepository;
import apps.sarafrika.elimika.course.service.CourseGradeBookService;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The builder's Assessment tasks step. A task is a gradebook line item under a lesson that also says
 * what the learner does. Creating one under a component gives it a backing assignment when the work
 * is submitted (audio, video, file), so the learner's submission and the instructor's marking land on
 * the same line item; an observed or quiz task needs none. Criteria and evidence stay on the line item.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class CourseTaskService {

    private static final BigDecimal DEFAULT_MAX_SCORE = new BigDecimal("100.00");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");

    private final CourseGradeBookService gradeBookService;
    private final CourseAssessmentPreview preview;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository criterionRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final RubricCriterionCompetencyLinkRepository linkRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final LessonRepository lessonRepository;
    private final AssessmentRubricRepository rubricRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final QuizRepository quizRepository;

    // ---------------------------------------------------------------------- read

    @Transactional(readOnly = true)
    public List<CourseTaskDTO> list(UUID courseUuid) {
        List<CourseAssessment> components = activeComponents(courseUuid);
        Map<UUID, CourseAssessment> componentsByUuid = components.stream()
                .collect(Collectors.toMap(CourseAssessment::getUuid, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        List<CourseAssessmentLineItem> items = components.isEmpty() ? List.of()
                : lineItemRepository.findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(new ArrayList<>(componentsByUuid.keySet()))
                .stream().filter(item -> !Boolean.FALSE.equals(item.getActive())).toList();
        if (items.isEmpty()) {
            return List.of();
        }
        Map<UUID, Lesson> lessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid).stream()
                .collect(Collectors.toMap(Lesson::getUuid, Function.identity(), (a, b) -> a));
        List<UUID> itemUuids = items.stream().map(CourseAssessmentLineItem::getUuid).toList();
        Map<UUID, List<CourseAssessmentLineItemCriterion>> criteriaByItem = criterionRepository
                .findByLineItemUuidInOrderByDisplayOrderAscIdAsc(itemUuids).stream()
                .collect(Collectors.groupingBy(CourseAssessmentLineItemCriterion::getLineItemUuid));
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidenceByItem = evidenceRepository
                .findByLineItemUuidInOrderByDisplayOrderAscIdAsc(itemUuids).stream()
                .collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getLineItemUuid));
        Set<UUID> criteriaUuids = criteriaByItem.values().stream().flatMap(List::stream)
                .map(CourseAssessmentLineItemCriterion::getCriteriaUuid).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, List<RubricCriterionCompetencyLink>> linksByCriterion = criteriaUuids.isEmpty() ? Map.of()
                : linkRepository.findByCriteriaUuidInOrderByDisplayOrderAscIdAsc(criteriaUuids).stream()
                .collect(Collectors.groupingBy(RubricCriterionCompetencyLink::getCriteriaUuid));
        Map<UUID, CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity(), (a, b) -> a));
        Map<UUID, CourseLearningOutcome> outcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .collect(Collectors.toMap(CourseLearningOutcome::getUuid, Function.identity(), (a, b) -> a));
        Set<UUID> rubricUuids = new LinkedHashSet<>();
        for (CourseAssessmentLineItem item : items) {
            rubricUuids.addAll(EffectiveRubrics.of(componentsByUuid.get(item.getCourseAssessmentUuid()), item));
            criteriaByItem.getOrDefault(item.getUuid(), List.of()).forEach(row -> {
                if (row.getRubricUuid() != null) {
                    rubricUuids.add(row.getRubricUuid());
                }
            });
        }
        Map<UUID, AssessmentRubric> rubrics = rubricUuids.isEmpty() ? Map.of()
                : rubricRepository.findByUuidIn(rubricUuids).stream().collect(Collectors.toMap(AssessmentRubric::getUuid, Function.identity(), (a, b) -> a));
        Map<UUID, Quiz> quizzes = new HashMap<>();
        for (CourseAssessmentLineItem item : items) {
            if (item.getQuizUuid() != null) {
                quizRepository.findByUuid(item.getQuizUuid()).ifPresent(quiz -> quizzes.put(quiz.getUuid(), quiz));
            }
        }

        // The preview supplies each task's share of the course and the problems it reports on it.
        CourseAssessmentPreviewDTO previewed = preview.preview(courseUuid);
        Map<UUID, BigDecimal> contributions = new HashMap<>();
        previewed.components().forEach(component -> component.tasks().forEach(task -> contributions.put(task.lineItemUuid(), task.courseContributionPercentage())));
        Map<UUID, List<String>> issues = previewed.issues().stream()
                .filter(issue -> issue.subjectUuid() != null && !"note".equals(issue.severity()))
                .collect(Collectors.groupingBy(CourseAssessmentPreviewDTO.Issue::subjectUuid, Collectors.mapping(CourseAssessmentPreviewDTO.Issue::message, Collectors.toList())));

        // Tasks are coded in lesson order, then by their place in their component.
        List<CourseAssessmentLineItem> ordered = items.stream()
                .sorted((a, b) -> {
                    int la = lessonNumber(lessons, a.getLessonUuid()), lb = lessonNumber(lessons, b.getLessonUuid());
                    if (la != lb) {
                        return Integer.compare(la, lb);
                    }
                    int oa = a.getDisplayOrder() == null ? 0 : a.getDisplayOrder(), ob = b.getDisplayOrder() == null ? 0 : b.getDisplayOrder();
                    return oa != ob ? Integer.compare(oa, ob) : a.getCreatedDate().compareTo(b.getCreatedDate());
                }).toList();
        List<CourseTaskDTO> rows = new ArrayList<>();
        int number = 0;
        for (CourseAssessmentLineItem item : ordered) {
            number++;
            CourseAssessment component = componentsByUuid.get(item.getCourseAssessmentUuid());
            Lesson lesson = item.getLessonUuid() == null ? null : lessons.get(item.getLessonUuid());
            List<CourseAssessmentLineItemCriterion> criteria = criteriaByItem.getOrDefault(item.getUuid(), List.of());
            List<CourseAssessmentLineItemEvidence> evidence = evidenceByItem.getOrDefault(item.getUuid(), List.of());
            List<UUID> effectiveRubrics = EffectiveRubrics.of(component, item);
            // Competencies: the evidence rows name them; a chosen criterion's links name them too.
            Set<UUID> competencyUuids = new LinkedHashSet<>();
            evidence.forEach(row -> competencyUuids.add(row.getCompetencyUuid()));
            criteria.forEach(row -> linksByCriterion.getOrDefault(row.getCriteriaUuid(), List.of()).forEach(link -> competencyUuids.add(link.getCompetencyUuid())));
            competencyUuids.remove(null);
            List<String> competencyCodes = competencyUuids.stream().map(competencies::get).filter(Objects::nonNull)
                    .map(c -> c.getCode() == null ? c.getName() : c.getCode()).toList();
            Set<UUID> outcomeUuids = new LinkedHashSet<>();
            competencyUuids.stream().map(competencies::get).filter(Objects::nonNull).forEach(c -> outcomeUuids.addAll(c.getOutcomeUuids()));
            List<String> outcomeCodes = outcomeUuids.stream().map(outcomes::get).filter(Objects::nonNull)
                    .map(o -> o.getCode() == null ? "Outcome" : o.getCode()).toList();
            String kind = item.getItemType() == CourseAssessmentLineItemType.QUIZ || item.getSubmissionType() == TaskSubmissionType.QUIZ ? "quiz" : "rubric";
            rows.add(new CourseTaskDTO(item.getUuid(), String.format("AT-%02d", number), item.getTitle(),
                    item.getLessonUuid(), lesson == null ? null : lesson.getLessonNumber(), lesson == null ? null : lesson.getTitle(),
                    component == null ? null : component.getUuid(), component == null ? null : component.getTitle(),
                    component == null ? null : component.getWeightPercentage(),
                    item.getItemType(), kind, item.getSubmissionType(), item.getInstructions(), item.getResources(),
                    item.getDueAt(), item.getExpectedMinutes(), item.getDeliveryContext(), item.getMaxScore(), item.getWeightPercentage(),
                    item.isFormativeTask() ? BigDecimal.ZERO.setScale(2) : contributions.get(item.getUuid()),
                    item.getPassMarkPercentage(), Boolean.TRUE.equals(item.getMandatoryPass()), item.isFormativeTask(), item.isRequiredTask(),
                    Boolean.TRUE.equals(item.getFinalAssessment()), !Boolean.FALSE.equals(item.getAllowReassessment()),
                    Boolean.TRUE.equals(item.getAcademicOnly()), item.getAcademicOnlyReason(),
                    Boolean.TRUE.equals(item.getCumulative()), item.getCumulativeReason(),
                    item.getCumulativeOutcomeUuids() == null ? List.of() : List.copyOf(item.getCumulativeOutcomeUuids()),
                    instrument(kind, item, criteria, effectiveRubrics, rubrics, quizzes), effectiveRubrics, criteria.size(), evidence.size(),
                    outcomeCodes, competencyCodes, item.getAssignmentUuid(), item.getQuizUuid(),
                    issues.getOrDefault(item.getUuid(), List.of()), item.getDisplayOrder()));
        }
        return rows;
    }

    private static String instrument(String kind, CourseAssessmentLineItem item, List<CourseAssessmentLineItemCriterion> criteria,
                                     List<UUID> effectiveRubrics, Map<UUID, AssessmentRubric> rubrics, Map<UUID, Quiz> quizzes) {
        if ("quiz".equals(kind)) {
            Quiz quiz = item.getQuizUuid() == null ? null : quizzes.get(item.getQuizUuid());
            return quiz == null ? "No quiz chosen" : "Quiz: " + quiz.getTitle();
        }
        Set<UUID> used = new LinkedHashSet<>();
        criteria.forEach(row -> used.add(row.getRubricUuid()));
        used.remove(null);
        if (used.isEmpty()) {
            used.addAll(effectiveRubrics);
        }
        if (used.isEmpty()) {
            return "No rubric chosen";
        }
        String names = used.stream().map(rubrics::get).filter(Objects::nonNull)
                .map(rubric -> rubric.getTitle() + " v" + RubricVersions.versionOf(rubric)).collect(Collectors.joining(", "));
        return names.isEmpty() ? "Rubric" : names + (criteria.isEmpty() ? " (whole rubric)" : " · " + criteria.size() + (criteria.size() == 1 ? " criterion" : " criteria"));
    }

    private static int lessonNumber(Map<UUID, Lesson> lessons, UUID lessonUuid) {
        Lesson lesson = lessonUuid == null ? null : lessons.get(lessonUuid);
        return lesson == null || lesson.getLessonNumber() == null ? Integer.MAX_VALUE : lesson.getLessonNumber();
    }

    // --------------------------------------------------------------------- write

    public CourseTaskDTO create(UUID courseUuid, CourseTaskRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("A task needs a title");
        }
        CourseAssessment component = gradableComponent(courseUuid, request.courseAssessmentUuid());
        Lesson lesson = courseLesson(courseUuid, request.lessonUuid());
        TaskSubmissionType submission = request.submissionType() == null ? TaskSubmissionType.FILE : request.submissionType();
        CourseAssessmentLineItemType type = submission == TaskSubmissionType.QUIZ ? CourseAssessmentLineItemType.QUIZ
                : submission == TaskSubmissionType.OBSERVATION ? CourseAssessmentLineItemType.PERFORMANCE : CourseAssessmentLineItemType.ASSIGNMENT;
        UUID quizUuid = submission == TaskSubmissionType.QUIZ ? lessonQuiz(lesson, request.quizUuid()) : null;
        BigDecimal maxScore = request.maxScore() == null ? DEFAULT_MAX_SCORE : request.maxScore();
        BigDecimal weight = request.weightPercentage() != null ? request.weightPercentage()
                : component.getAggregationStrategy() == CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE ? defaultWeight(component) : null;
        UUID assignmentUuid = submission.assignmentSubmissionType() == null ? null
                : backingAssignment(lesson, request.title().trim(), request.instructions(), request.dueAt(), maxScore, submission).getUuid();
        CourseAssessmentLineItemDTO created = gradeBookService.createLineItem(courseUuid, component.getUuid(), new CourseAssessmentLineItemDTO(
                null, component.getUuid(), request.title().trim(), null, type, assignmentUuid, quizUuid, null, null,
                maxScore, weight, null, Boolean.TRUE, request.dueAt(), null, null, null, null,
                lesson.getUuid(), null, null, null,
                request.passMarkPercentage(), request.mandatoryPass(), request.formative(), request.required(), request.finalAssessment(),
                request.allowReassessment(), request.academicOnly(), request.academicOnlyReason(), request.cumulative(), request.cumulativeReason(),
                request.cumulativeOutcomeUuids(), request.deliveryContext() == null ? TaskDeliveryContext.INDEPENDENT : request.deliveryContext(),
                request.expectedMinutes(), request.instructions(), submission, request.resources()));
        return one(courseUuid, created.uuid());
    }

    public CourseTaskDTO update(UUID courseUuid, UUID lineItemUuid, CourseTaskRequest request) {
        CourseAssessmentLineItem item = courseTask(courseUuid, lineItemUuid);
        CourseAssessment component = assessmentRepository.findByUuid(item.getCourseAssessmentUuid()).orElseThrow();
        Lesson lesson = request.lessonUuid() == null ? null : courseLesson(courseUuid, request.lessonUuid());
        TaskSubmissionType submission = request.submissionType() == null ? item.getSubmissionType() : request.submissionType();
        UUID quizUuid = item.getQuizUuid();
        if (submission == TaskSubmissionType.QUIZ && request.quizUuid() != null) {
            Lesson quizLesson = lesson != null ? lesson : courseLesson(courseUuid, item.getLessonUuid());
            quizUuid = lessonQuiz(quizLesson, request.quizUuid());
        }
        String title = request.title() == null || request.title().isBlank() ? item.getTitle() : request.title().trim();
        BigDecimal maxScore = request.maxScore() == null ? item.getMaxScore() : request.maxScore();
        UUID assignmentUuid = item.getAssignmentUuid();
        if (submission != null && submission.assignmentSubmissionType() != null && assignmentUuid == null) {
            assignmentUuid = backingAssignment(lesson != null ? lesson : courseLesson(courseUuid, item.getLessonUuid()), title,
                    request.instructions() != null ? request.instructions() : item.getInstructions(),
                    request.dueAt() != null ? request.dueAt() : item.getDueAt(), maxScore, submission).getUuid();
        }
        CourseAssessmentLineItemType type = request.submissionType() == null ? item.getItemType()
                : submission == TaskSubmissionType.QUIZ ? CourseAssessmentLineItemType.QUIZ
                : submission == TaskSubmissionType.OBSERVATION ? CourseAssessmentLineItemType.PERFORMANCE : CourseAssessmentLineItemType.ASSIGNMENT;
        // The line item update keeps what the request omits, except the links, which it replaces as sent.
        gradeBookService.updateLineItem(courseUuid, component.getUuid(), item.getUuid(), new CourseAssessmentLineItemDTO(
                null, null, title, null, type, assignmentUuid, quizUuid, null, item.getScheduledInstanceUuid(),
                request.maxScore(), request.weightPercentage(), null, null, request.dueAt(), null, null, null, null,
                lesson == null ? null : lesson.getUuid(), item.getRubricUuids(), null, null,
                request.passMarkPercentage(), request.mandatoryPass(), request.formative(), request.required(), request.finalAssessment(),
                request.allowReassessment(), request.academicOnly(), request.academicOnlyReason(), request.cumulative(), request.cumulativeReason(),
                request.cumulativeOutcomeUuids(), request.deliveryContext(), request.expectedMinutes(), request.instructions(), submission, request.resources()));
        if (request.courseAssessmentUuid() != null && !request.courseAssessmentUuid().equals(component.getUuid())) {
            CourseAssessment target = gradableComponent(courseUuid, request.courseAssessmentUuid());
            CourseAssessmentLineItem moved = lineItemRepository.findByUuid(item.getUuid()).orElseThrow();
            moved.setCourseAssessmentUuid(target.getUuid());
            lineItemRepository.saveAndFlush(moved);
            gradeBookService.recalculateCourseAssessment(courseUuid, component.getUuid());
            gradeBookService.recalculateCourseAssessment(courseUuid, target.getUuid());
        }
        mirrorOntoAssignment(assignmentUuid, title, request.instructions(), request.dueAt(), request.maxScore(), submission);
        return one(courseUuid, item.getUuid());
    }

    public void delete(UUID courseUuid, UUID lineItemUuid) {
        CourseAssessmentLineItem item = courseTask(courseUuid, lineItemUuid);
        UUID assignmentUuid = item.getAssignmentUuid();
        gradeBookService.deleteLineItem(courseUuid, item.getCourseAssessmentUuid(), item.getUuid());
        // The backing assignment goes with the task unless a learner has already submitted to it.
        if (assignmentUuid != null && submissionRepository.findByAssignmentUuid(assignmentUuid).isEmpty()) {
            assignmentRepository.findByUuid(assignmentUuid).ifPresent(assignmentRepository::delete);
        }
    }

    // ------------------------------------------------------------------- helpers

    /**
     * A new task under a weighted component takes whatever of the 100% is still free; when the other tasks already
     * fill it, an equal share, which the structure step's balance tool then evens out.
     */
    private BigDecimal defaultWeight(CourseAssessment component) {
        List<CourseAssessmentLineItem> others = lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(component.getUuid())
                .stream().filter(item -> !Boolean.FALSE.equals(item.getActive()) && !item.isFormativeTask()).toList();
        BigDecimal used = others.stream().map(item -> item.getWeightPercentage() == null ? BigDecimal.ZERO : item.getWeightPercentage())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal free = ONE_HUNDRED.subtract(used);
        if (free.signum() > 0) {
            return free.setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return ONE_HUNDRED.divide(BigDecimal.valueOf(others.size() + 1L), 2, java.math.RoundingMode.HALF_UP).max(new BigDecimal("0.01"));
    }

    private CourseTaskDTO one(UUID courseUuid, UUID lineItemUuid) {
        return list(courseUuid).stream().filter(task -> task.lineItemUuid().equals(lineItemUuid)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with UUID: " + lineItemUuid));
    }

    private List<CourseAssessment> activeComponents(UUID courseUuid) {
        return assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .filter(a -> !Boolean.FALSE.equals(a.getActive())).toList();
    }

    private CourseAssessment gradableComponent(UUID courseUuid, UUID componentUuid) {
        if (componentUuid == null) {
            throw new IllegalArgumentException("Choose the component the task counts under");
        }
        CourseAssessment component = activeComponents(courseUuid).stream().filter(a -> a.getUuid().equals(componentUuid)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Component not found with UUID: " + componentUuid));
        if (Boolean.TRUE.equals(component.getSyncClassAttendance())) {
            throw new IllegalArgumentException("\"" + component.getTitle() + "\" is scored from attendance; a task cannot count under it");
        }
        return component;
    }

    private Lesson courseLesson(UUID courseUuid, UUID lessonUuid) {
        if (lessonUuid == null) {
            throw new IllegalArgumentException("Choose the lesson the task belongs to");
        }
        return lessonRepository.findByUuid(lessonUuid).filter(lesson -> courseUuid.equals(lesson.getCourseUuid()))
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found in this course: " + lessonUuid));
    }

    private UUID lessonQuiz(Lesson lesson, UUID quizUuid) {
        if (quizUuid == null) {
            return null;
        }
        return quizRepository.findByUuid(quizUuid).filter(quiz -> lesson.getUuid().equals(quiz.getLessonUuid()))
                .map(Quiz::getUuid)
                .orElseThrow(() -> new IllegalArgumentException("The quiz does not belong to lesson \"" + lesson.getTitle() + "\""));
    }

    private CourseAssessmentLineItem courseTask(UUID courseUuid, UUID lineItemUuid) {
        Set<UUID> componentUuids = activeComponents(courseUuid).stream().map(CourseAssessment::getUuid).collect(Collectors.toSet());
        return lineItemRepository.findByUuid(lineItemUuid)
                .filter(item -> componentUuids.contains(item.getCourseAssessmentUuid()) && !Boolean.FALSE.equals(item.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with UUID: " + lineItemUuid));
    }

    /** The assignment that receives the learner's submission for a task; unpublished until the course is. */
    private Assignment backingAssignment(Lesson lesson, String title, String instructions, java.time.LocalDateTime dueAt,
                                         BigDecimal maxScore, TaskSubmissionType submission) {
        Assignment assignment = new Assignment();
        assignment.setLessonUuid(lesson.getUuid());
        assignment.setTitle(title);
        assignment.setDescription(title);
        assignment.setInstructions(instructions);
        assignment.setDueDate(dueAt);
        assignment.setMaxPoints(maxScore == null ? DEFAULT_MAX_SCORE : maxScore);
        assignment.setSubmissionTypes(new String[] {submission.assignmentSubmissionType()});
        assignment.setIsPublished(Boolean.FALSE);
        return assignmentRepository.save(assignment);
    }

    private void mirrorOntoAssignment(UUID assignmentUuid, String title, String instructions, java.time.LocalDateTime dueAt,
                                      BigDecimal maxScore, TaskSubmissionType submission) {
        if (assignmentUuid == null) {
            return;
        }
        assignmentRepository.findByUuid(assignmentUuid).ifPresent(assignment -> {
            assignment.setTitle(title);
            if (instructions != null) {
                assignment.setInstructions(instructions);
            }
            if (dueAt != null) {
                assignment.setDueDate(dueAt);
            }
            if (maxScore != null) {
                assignment.setMaxPoints(maxScore);
            }
            if (submission != null && submission.assignmentSubmissionType() != null) {
                assignment.setSubmissionTypes(new String[] {submission.assignmentSubmissionType()});
            }
            assignmentRepository.save(assignment);
        });
    }
}
