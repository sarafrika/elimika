package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationRowDTO;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.model.AssignmentSubmission;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluation;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemRubricEvaluationRow;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.repository.AssignmentSubmissionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentGradeRevisionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRowRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.CourseGradeBandRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.service.CourseGradeBookService;
import apps.sarafrika.elimika.course.spi.LessonPerformanceSpi;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reads one lesson's marks for a session report from the gradebook; owns nothing new. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonPerformanceSpiImpl implements LessonPerformanceSpi {

    private final LessonRepository lessonRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemRubricEvaluationRepository evaluationRepository;
    private final CourseAssessmentLineItemRubricEvaluationRowRepository evaluationRowRepository;
    private final RubricCriteriaRepository criteriaRepository;
    private final RubricScoringLevelRepository levelRepository;
    private final CourseGradeBandRepository bandRepository;
    private final CourseAssessmentGradeRevisionRepository revisionRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final CourseGradeBookService gradeBookService;

    @Override
    public Optional<LessonRef> resolveLesson(UUID courseUuid, UUID lessonUuid, Integer sessionNumber) {
        if (courseUuid == null) {
            return Optional.empty();
        }
        List<Lesson> lessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid).stream()
                .filter(lesson -> !Boolean.FALSE.equals(lesson.getActive()))
                .toList();
        Optional<Lesson> named = lessonUuid == null ? Optional.empty()
                : lessons.stream().filter(lesson -> lessonUuid.equals(lesson.getUuid())).findFirst();
        Optional<Lesson> lesson = named.isPresent() ? named
                : sessionNumber != null && sessionNumber >= 1 && sessionNumber <= lessons.size()
                ? Optional.of(lessons.get(sessionNumber - 1)) : Optional.empty();
        return lesson.map(l -> new LessonRef(l.getUuid(), l.getLessonNumber(), l.getTitle()));
    }

    @Override
    public LessonPerformance findLessonPerformance(UUID courseUuid, UUID lessonUuid, Collection<UUID> studentUuids) {
        LessonRef lesson = (lessonUuid == null ? Optional.<Lesson>empty() : lessonRepository.findByUuid(lessonUuid))
                .map(l -> new LessonRef(l.getUuid(), l.getLessonNumber(), l.getTitle()))
                .orElse(new LessonRef(lessonUuid, null, null));
        Optional<Cell> cell = lessonCell(courseUuid, lessonUuid);
        List<Criterion> criteria = cell.map(c -> criteria(c.rubricUuids())).orElse(List.of());
        BigDecimal maxScore = cell.map(c -> maxScore(c.rubricUuids())).orElse(null);
        List<Band> bands = bandRepository.findByCourseUuidOrderByMinPercentageDesc(courseUuid).stream()
                .map(band -> new Band(band.getName(), band.getMinPercentage()))
                .toList();
        List<Assignment> assignments = lessonUuid == null ? List.of() : assignmentRepository.findByLessonUuid(lessonUuid);

        List<StudentLesson> students = new ArrayList<>();
        for (UUID studentUuid : studentUuids) {
            Optional<CourseEnrollment> enrollment = enrollmentRepository.findByStudentUuidAndCourseUuid(studentUuid, courseUuid);
            if (enrollment.isEmpty()) {
                students.add(new StudentLesson(studentUuid, null, "none", null, null, List.of(), null, 0, null, List.of()));
                continue;
            }
            UUID enrollmentUuid = enrollment.get().getUuid();
            List<AssignmentStatus> assignmentStatuses = assignments.stream()
                    .map(assignment -> submissionRepository.findByEnrollmentUuidAndAssignmentUuid(enrollmentUuid, assignment.getUuid())
                            .map(submission -> new AssignmentStatus(assignment.getTitle(), statusOf(submission),
                                    submission.getScore(), submission.getMaxScore()))
                            .orElse(new AssignmentStatus(assignment.getTitle(), "not_submitted", null, assignment.getMaxPoints())))
                    .toList();
            students.add(cell.map(c -> studentLesson(studentUuid, enrollmentUuid, c, assignmentStatuses))
                    .orElse(new StudentLesson(studentUuid, enrollmentUuid, "none", null, null, List.of(), null, 0, null,
                            assignmentStatuses)));
        }
        return new LessonPerformance(lesson, cell.isPresent(), maxScore, criteria, bands,
                assignments.stream().map(Assignment::getTitle).filter(Objects::nonNull).toList(), students);
    }

    @Override
    @Transactional
    public int submitLessonDrafts(UUID courseUuid, UUID lessonUuid, Collection<UUID> studentUuids, UUID graderUserUuid) {
        Optional<Cell> cell = lessonCell(courseUuid, lessonUuid);
        if (cell.isEmpty()) {
            return 0;
        }
        Cell c = cell.get();
        int submitted = 0;
        for (UUID studentUuid : studentUuids) {
            Optional<CourseEnrollment> enrollment = enrollmentRepository.findByStudentUuidAndCourseUuid(studentUuid, courseUuid);
            if (enrollment.isEmpty()) {
                continue;
            }
            Map<UUID, CourseAssessmentLineItemRubricEvaluation> drafts = evaluationRepository
                    .findByLineItemUuidAndEnrollmentUuid(c.lineItem().getUuid(), enrollment.get().getUuid()).stream()
                    .filter(e -> e.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.PENDING)
                    .collect(Collectors.toMap(CourseAssessmentLineItemRubricEvaluation::getRubricUuid, Function.identity()));
            boolean any = false;
            // Each rubric's draft is submitted once every one of its criteria is scored.
            for (UUID rubricUuid : c.rubricUuids()) {
                CourseAssessmentLineItemRubricEvaluation draft = drafts.get(rubricUuid);
                if (draft == null) {
                    continue;
                }
                List<CourseAssessmentLineItemRubricEvaluationRow> rows = evaluationRowRepository.findByEvaluationUuid(draft.getUuid());
                if (rows.size() < criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid).size()) {
                    continue;
                }
                List<CourseAssessmentLineItemRubricEvaluationRowDTO> selections = rows.stream()
                        .map(row -> new CourseAssessmentLineItemRubricEvaluationRowDTO(null, row.getCriteriaUuid(), null,
                                row.getScoringLevelUuid(), null, null, row.getComments()))
                        .toList();
                gradeBookService.upsertLineItemRubricEvaluation(courseUuid, c.assessment().getUuid(), c.lineItem().getUuid(),
                        enrollment.get().getUuid(), new CourseAssessmentLineItemRubricEvaluationDTO(null, null, null, rubricUuid,
                                CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, null, null, null, null,
                                draft.getComments(), LocalDateTime.now(ZoneOffset.UTC), graderUserUuid, selections));
                any = true;
            }
            if (any) {
                submitted++;
            }
        }
        return submitted;
    }

    private StudentLesson studentLesson(UUID studentUuid, UUID enrollmentUuid, Cell cell, List<AssignmentStatus> assignments) {
        Map<UUID, CourseAssessmentLineItemRubricEvaluation> byRubric = evaluationRepository
                .findByLineItemUuidAndEnrollmentUuid(cell.lineItem().getUuid(), enrollmentUuid).stream()
                .collect(Collectors.toMap(CourseAssessmentLineItemRubricEvaluation::getRubricUuid, Function.identity()));
        List<CourseAssessmentLineItemRubricEvaluation> evaluations = cell.rubricUuids().stream()
                .map(byRubric::get)
                .filter(Objects::nonNull)
                .toList();
        int revisions = revisionRepository.findLatestRevisionNumber(cell.lineItem().getUuid(), enrollmentUuid);
        if (evaluations.isEmpty()) {
            return new StudentLesson(studentUuid, enrollmentUuid, "none", null, null, List.of(), null, revisions, null, assignments);
        }
        List<Pick> picks = new ArrayList<>();
        for (CourseAssessmentLineItemRubricEvaluation e : evaluations) {
            Map<UUID, RubricCriteria> criteria = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(e.getRubricUuid()).stream()
                    .collect(Collectors.toMap(RubricCriteria::getUuid, Function.identity()));
            Map<UUID, RubricScoringLevel> levels = levelRepository.findByRubricUuidOrderByLevelOrder(e.getRubricUuid()).stream()
                    .collect(Collectors.toMap(RubricScoringLevel::getUuid, Function.identity()));
            evaluationRowRepository.findByEvaluationUuid(e.getUuid()).stream()
                    .sorted(Comparator.comparing(row -> Optional.ofNullable(criteria.get(row.getCriteriaUuid()))
                            .map(RubricCriteria::getDisplayOrder).orElse(Integer.MAX_VALUE)))
                    .map(row -> new Pick(row.getCriteriaUuid(),
                            Optional.ofNullable(criteria.get(row.getCriteriaUuid())).map(RubricCriteria::getComponentName).orElse(null),
                            Optional.ofNullable(levels.get(row.getScoringLevelUuid())).map(RubricScoringLevel::getName).orElse(null),
                            row.getPoints()))
                    .forEach(picks::add);
        }
        // Submitted only once every rubric is; the score then sums across them.
        boolean submitted = evaluations.size() == cell.rubricUuids().size() && evaluations.stream()
                .allMatch(e -> e.getStatus() == CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        boolean draft = !submitted && !picks.isEmpty();
        BigDecimal score = submitted ? evaluations.stream().map(CourseAssessmentLineItemRubricEvaluation::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add) : null;
        BigDecimal maxScore = submitted ? evaluations.stream().map(CourseAssessmentLineItemRubricEvaluation::getMaxScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add) : null;
        String comments = evaluations.stream()
                .map(CourseAssessmentLineItemRubricEvaluation::getComments)
                .filter(comment -> comment != null && !comment.isBlank())
                .collect(Collectors.joining("\n\n"));
        LocalDateTime gradedAt = evaluations.stream()
                .map(CourseAssessmentLineItemRubricEvaluation::getGradedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return new StudentLesson(studentUuid, enrollmentUuid, submitted ? "submitted" : draft ? "draft" : "none",
                score, maxScore, picks, comments.isEmpty() ? null : comments, revisions, gradedAt, assignments);
    }

    /** The lesson's cell on the course's active per-lesson rubric component, if it has one. */
    private Optional<Cell> lessonCell(UUID courseUuid, UUID lessonUuid) {
        List<CourseAssessment> perLesson = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .filter(a -> !Boolean.FALSE.equals(a.getActive()) && Boolean.TRUE.equals(a.getPerLesson()))
                .toList();
        if (perLesson.isEmpty() || lessonUuid == null) {
            return Optional.empty();
        }
        Map<UUID, CourseAssessment> byUuid = perLesson.stream().collect(Collectors.toMap(CourseAssessment::getUuid, Function.identity()));
        return lineItemRepository.findByCourseAssessmentUuidInOrderByDisplayOrderAscCreatedDateAsc(byUuid.keySet()).stream()
                .filter(item -> !Boolean.FALSE.equals(item.getActive()) && lessonUuid.equals(item.getLessonUuid()))
                .map(item -> {
                    CourseAssessment assessment = byUuid.get(item.getCourseAssessmentUuid());
                    List<UUID> rubrics = EffectiveRubrics.of(assessment, item);
                    return rubrics.isEmpty() ? null : new Cell(assessment, item, rubrics);
                })
                .filter(Objects::nonNull)
                .findFirst();
    }

    /** Criteria across the cell's rubrics in marking order; later rubrics' criteria sort after earlier ones. */
    private List<Criterion> criteria(List<UUID> rubricUuids) {
        List<Criterion> criteria = new ArrayList<>();
        int offset = 0;
        for (UUID rubricUuid : rubricUuids) {
            int highest = offset;
            for (RubricCriteria rc : criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid)) {
                int order = offset + (rc.getDisplayOrder() == null ? 0 : rc.getDisplayOrder());
                criteria.add(new Criterion(rc.getUuid(), rc.getComponentName(), order));
                highest = Math.max(highest, order);
            }
            offset = highest;
        }
        return criteria;
    }

    /** Σ over the cell's rubrics of highest level points × criteria; null when any rubric has no positive level. */
    private BigDecimal maxScore(List<UUID> rubricUuids) {
        BigDecimal total = BigDecimal.ZERO;
        for (UUID rubricUuid : rubricUuids) {
            int criteriaCount = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid).size();
            Optional<BigDecimal> rubricMax = levelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid).stream()
                    .map(RubricScoringLevel::getPoints)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .map(points -> points.multiply(BigDecimal.valueOf(criteriaCount)));
            if (rubricMax.isEmpty()) {
                return null;
            }
            total = total.add(rubricMax.get());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private static String statusOf(AssignmentSubmission submission) {
        return submission.getStatus() == null ? "submitted" : submission.getStatus().name().toLowerCase(java.util.Locale.ROOT);
    }

    private record Cell(CourseAssessment assessment, CourseAssessmentLineItem lineItem, List<UUID> rubricUuids) {
    }
}
