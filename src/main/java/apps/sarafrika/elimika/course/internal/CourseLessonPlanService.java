package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseLessonPlanDTO;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.LessonContentRepository;
import apps.sarafrika.elimika.course.repository.LessonPracticeActivityRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lesson plans, as in the studio's Lessons step: each lesson names the competencies it teaches and any
 * outcomes beyond them, or says it is deliberately not assessed. Read beside what the lesson's tasks
 * assess, so a creator sees which planned competencies no task collects evidence for yet.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class CourseLessonPlanService {

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final LessonContentRepository contentRepository;
    private final LessonPracticeActivityRepository practiceRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseDraftService courseDraftService;
    private final CoursePendingEditService pendingEdits;
    private final CourseCounterparts counterparts;

    @Transactional(readOnly = true)
    public CourseLessonPlanDTO read(UUID courseUuid) {
        course(courseUuid);
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        Map<UUID, CourseLearningOutcomeCompetency> competencyByUuid = competencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        Map<UUID, CourseLearningOutcome> outcomeByUuid = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .collect(Collectors.toMap(CourseLearningOutcome::getUuid, Function.identity()));

        // Each lesson's tasks, and the competencies their evidence names.
        List<UUID> assessmentUuids = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .map(CourseAssessment::getUuid).toList();
        List<CourseAssessmentLineItem> items = assessmentUuids.isEmpty() ? List.of()
                : lineItemRepository.findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(assessmentUuids);
        Map<UUID, List<CourseAssessmentLineItem>> itemsByLesson = items.stream().filter(item -> item.getLessonUuid() != null)
                .collect(Collectors.groupingBy(CourseAssessmentLineItem::getLessonUuid));
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidenceByItem = items.isEmpty() ? Map.of()
                : evidenceRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(items.stream().map(CourseAssessmentLineItem::getUuid).toList())
                        .stream().collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getLineItemUuid));

        List<CourseLessonPlanDTO.Lesson> lessons = new ArrayList<>();
        int planned = 0;
        int notAssessed = 0;
        int withoutTasks = 0;
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid)) {
            if (Boolean.FALSE.equals(lesson.getActive())) {
                continue;
            }
            List<CourseAssessmentLineItem> tasks = itemsByLesson.getOrDefault(lesson.getUuid(), List.of());
            Set<UUID> assessed = tasks.stream().flatMap(task -> evidenceByItem.getOrDefault(task.getUuid(), List.of()).stream())
                    .map(CourseAssessmentLineItemEvidence::getCompetencyUuid).filter(competencyByUuid::containsKey)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            List<UUID> plannedUuids = valid(lesson.getPlannedCompetencyUuids(), competencyByUuid.keySet());
            List<CourseLessonPlanDTO.Competency> plannedRows = plannedUuids.stream()
                    .map(uuid -> competency(competencyByUuid.get(uuid), assessed.contains(uuid))).toList();
            Set<UUID> servedOutcomes = plannedUuids.stream().flatMap(uuid -> competencyByUuid.get(uuid).getOutcomeUuids().stream())
                    .filter(outcomeByUuid::containsKey).collect(Collectors.toCollection(LinkedHashSet::new));
            List<CourseLessonPlanDTO.Outcome> extra = valid(lesson.getPlannedOutcomeUuids(), outcomeByUuid.keySet()).stream()
                    .filter(uuid -> !servedOutcomes.contains(uuid)).map(uuid -> outcome(outcomeByUuid.get(uuid))).toList();
            List<CourseLessonPlanDTO.Competency> assessedRows = assessed.stream()
                    .map(uuid -> competency(competencyByUuid.get(uuid), true)).toList();
            List<CourseLessonPlanDTO.Competency> missing = plannedRows.stream().filter(row -> !row.assessed()).toList();
            List<CourseLessonPlanDTO.Competency> unplanned = assessedRows.stream().filter(row -> !plannedUuids.contains(row.uuid())).toList();
            boolean exempt = Boolean.TRUE.equals(lesson.getAssessmentExempt());
            planned += plannedRows.isEmpty() ? 0 : 1;
            notAssessed += missing.size();
            withoutTasks += tasks.isEmpty() && !exempt ? 1 : 0;
            lessons.add(new CourseLessonPlanDTO.Lesson(lesson.getUuid(), lesson.getLessonNumber(), lesson.getTitle(),
                    contentRepository.findByLessonUuidOrderByDisplayOrderAsc(lesson.getUuid()).size(),
                    practiceRepository.findByLessonUuidOrderByDisplayOrderAsc(lesson.getUuid()).size(),
                    tasks.size(), plannedRows, servedOutcomes.stream().map(uuid -> outcome(outcomeByUuid.get(uuid))).toList(), extra,
                    lesson.getOutcomeRationale(), exempt, lesson.getExemptionReason(), assessedRows, missing, unplanned));
        }
        List<CourseLessonPlanDTO.CompetencyOption> options = competencies.stream()
                .map(c -> new CourseLessonPlanDTO.CompetencyOption(c.getUuid(), c.getCode(), c.getName(), List.copyOf(c.getOutcomeUuids())))
                .toList();
        List<CourseLessonPlanDTO.Outcome> allOutcomes = outcomeByUuid.values().stream()
                .sorted(java.util.Comparator.comparing(o -> o.getDisplayOrder() == null ? Integer.MAX_VALUE : o.getDisplayOrder()))
                .map(CourseLessonPlanService::outcome).toList();
        return new CourseLessonPlanDTO(courseUuid, lessons, options, allOutcomes, planned, notAssessed, withoutTasks);
    }

    /** Replaces one lesson's plan. On a live, approved course the change lands on its draft. */
    public CourseLessonPlanDTO update(UUID courseUuid, UUID lessonUuid, CourseLessonPlanDTO.Request request) {
        Course course = course(courseUuid);
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        Lesson lesson = lesson(courseUuid, lessonUuid);
        boolean exempt = Boolean.TRUE.equals(request.assessmentExempt());
        String reason = blankToNull(request.exemptionReason());
        if (exempt && reason == null) {
            throw new IllegalArgumentException("Say why the lesson is not assessed");
        }
        List<UUID> plannedCompetencies = distinct(counterparts.competencyUuids(courseUuid, targetCourseUuid, request.plannedCompetencyUuids()));
        List<UUID> extraOutcomes = distinct(counterparts.outcomeUuids(courseUuid, targetCourseUuid, request.extraOutcomeUuids()));
        // Outcomes the planned competencies already serve are not "beyond" them.
        Set<UUID> served = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid).stream()
                .filter(c -> plannedCompetencies.contains(c.getUuid())).flatMap(c -> c.getOutcomeUuids().stream())
                .collect(Collectors.toSet());
        extraOutcomes = extraOutcomes.stream().filter(uuid -> !served.contains(uuid)).toList();
        lesson.setPlannedCompetencyUuids(new ArrayList<>(plannedCompetencies));
        lesson.setPlannedOutcomeUuids(new ArrayList<>(extraOutcomes));
        lesson.setOutcomeRationale(extraOutcomes.isEmpty() ? null : blankToNull(request.outcomeRationale()));
        lesson.setAssessmentExempt(exempt);
        lesson.setExemptionReason(exempt ? reason : null);
        lessonRepository.save(lesson);
        routed(course, courseUuid, targetCourseUuid);
        return read(targetCourseUuid);
    }

    /** Adds the competencies to each lesson's plan; nothing already planned is removed. */
    public CourseLessonPlanDTO link(UUID courseUuid, CourseLessonPlanDTO.LinkRequest request) {
        Course course = course(courseUuid);
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        List<UUID> competencies = distinct(counterparts.competencyUuids(courseUuid, targetCourseUuid, request.competencyUuids()));
        for (UUID lessonUuid : new LinkedHashSet<>(request.lessonUuids())) {
            Lesson lesson = lesson(courseUuid, lessonUuid);
            List<UUID> plan = new ArrayList<>(lesson.getPlannedCompetencyUuids() == null ? List.of() : lesson.getPlannedCompetencyUuids());
            competencies.stream().filter(uuid -> !plan.contains(uuid)).forEach(plan::add);
            lesson.setPlannedCompetencyUuids(plan);
            lessonRepository.save(lesson);
        }
        routed(course, courseUuid, targetCourseUuid);
        return read(targetCourseUuid);
    }

    // ------------------------------------------------------------------- helpers

    private Lesson lesson(UUID courseUuid, UUID lessonUuid) {
        UUID target = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);
        return lessonRepository.findByUuid(target)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found with UUID: " + lessonUuid));
    }

    private void routed(Course course, UUID courseUuid, UUID targetCourseUuid) {
        if (!targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            pendingEdits.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Lesson plan change to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
    }

    private Course course(UUID courseUuid) {
        return courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
    }

    private static List<UUID> valid(List<UUID> uuids, Set<UUID> known) {
        return uuids == null ? List.of() : uuids.stream().filter(Objects::nonNull).filter(known::contains).distinct().toList();
    }

    private static List<UUID> distinct(List<UUID> uuids) {
        return uuids.stream().distinct().toList();
    }

    private static CourseLessonPlanDTO.Competency competency(CourseLearningOutcomeCompetency c, boolean assessed) {
        return new CourseLessonPlanDTO.Competency(c.getUuid(), c.getCode(), c.getName(), assessed);
    }

    private static CourseLessonPlanDTO.Outcome outcome(CourseLearningOutcome o) {
        return new CourseLessonPlanDTO.Outcome(o.getUuid(), o.getCode(), o.getDescription());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
