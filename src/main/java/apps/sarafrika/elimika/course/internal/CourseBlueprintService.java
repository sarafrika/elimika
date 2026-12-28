package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseBlueprintDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyMatrixDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.CourseVersionSnapshot;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.CourseVersionSnapshotRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
 * The builder's review step, seen two more ways: the assessment blueprint (a plan of tasks) and the
 * competency matrix (planned coverage). Both read the course they are given, so a live course's draft
 * is read through the draft's uuid, and both export as CSV with the same columns they show.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseBlueprintService {

    static final List<CourseBlueprintDTO.Column> COLUMNS = List.of(
            column("task", "Task", "Identity"),
            column("lesson", "Lesson", "Assessment"),
            column("method", "Method", "Assessment"),
            column("classification", "Classification", "Assessment"),
            column("submission", "Submission", "Assessment"),
            column("session", "Session", "Assessment"),
            column("due", "Deadline", "Assessment"),
            column("component", "Component", "Grading"),
            column("component_weight", "Component %", "Grading"),
            column("task_weight", "Task %", "Grading"),
            column("effective", "Course %", "Grading"),
            column("requirement", "Requirement", "Grading"),
            column("outcomes", "Outcomes", "Evidence"),
            column("competencies", "Competencies", "Evidence"),
            column("sources", "Sources and weights", "Evidence"),
            column("instrument", "Instrument version", "Governance"),
            column("reassessment", "Reassessment", "Governance"),
            column("policy", "Policy version", "Governance"),
            column("validation", "Validation", "Governance"));

    static final List<CourseBlueprintDTO.Group> GROUPS = List.of(
            new CourseBlueprintDTO.Group("Summary", List.of("lesson", "method", "component", "effective", "due", "competencies", "validation")),
            new CourseBlueprintDTO.Group("Weights", List.of("component", "component_weight", "task_weight", "effective", "requirement", "classification")),
            new CourseBlueprintDTO.Group("Coverage", List.of("lesson", "outcomes", "competencies", "requirement", "session")),
            new CourseBlueprintDTO.Group("Evidence", List.of("sources", "instrument", "reassessment", "policy", "validation")),
            new CourseBlueprintDTO.Group("Everything", COLUMNS.stream().skip(1).map(CourseBlueprintDTO.Column::key).toList()));

    static final List<String> MATRIX_HEAD = List.of("Outcome IDs", "Competency", "Lesson", "Task", "Source", "Relative evidence weight",
            "Required source", "Source min %", "Minimum basis", "Competency threshold %", "Min tasks", "Final evidence", "Completion gate", "Coverage");

    private static final DateTimeFormatter DUE = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final CourseTaskService taskService;
    private final CourseAssessmentPreview preview;
    private final CourseRepository courseRepository;
    private final CourseVersionSnapshotRepository snapshotRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final RubricCriteriaRepository criteriaRepository;
    private final AssessmentRubricRepository rubricRepository;
    private final LessonRepository lessonRepository;

    // ----------------------------------------------------------------- blueprint

    public CourseBlueprintDTO blueprint(UUID courseUuid) {
        Course course = course(courseUuid);
        CourseAssessmentPreviewDTO previewed = preview.preview(courseUuid);
        List<CourseTaskDTO> tasks = taskService.list(courseUuid);
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidence = evidence(tasks);
        Sources sources = sources(evidence);
        Map<UUID, CourseLearningOutcomeCompetency> competencies = competencies(courseUuid);
        Map<UUID, CourseAssessment> components = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid).stream()
                .collect(Collectors.toMap(CourseAssessment::getUuid, Function.identity(), (a, b) -> a));
        String version = versionLabel(course);

        List<CourseBlueprintDTO.Row> rows = new ArrayList<>();
        // Attendance is graded from the register, not from a task, so each attendance component gets a row of its own.
        boolean structureErrors = previewed.issues().stream().anyMatch(i -> "error".equals(i.severity()) && "structure".equals(i.step()));
        for (CourseAssessmentPreviewDTO.Component component : previewed.components()) {
            if (!component.attendance()) {
                continue;
            }
            String method = previewed.policy() == null || previewed.policy().attendanceMethod() == null ? "minutes"
                    : previewed.policy().attendanceMethod().name().toLowerCase();
            Map<String, String> cells = new LinkedHashMap<>();
            cells.put("task", "Attendance");
            cells.put("lesson", "All sessions");
            cells.put("method", "Attendance by " + method);
            cells.put("classification", "Summative");
            cells.put("submission", "Recorded by instructor");
            cells.put("session", "Class sessions");
            cells.put("due", "—");
            cells.put("component", component.title());
            cells.put("component_weight", pct(component.weightPercentage()));
            cells.put("task_weight", "100%");
            cells.put("effective", pct(component.weightPercentage()));
            cells.put("requirement", component.mustPass() ? "Must be passed" : component.required() ? "Required" : "Coursework");
            cells.put("outcomes", "—");
            cells.put("competencies", "—");
            cells.put("sources", "—");
            cells.put("instrument", "Attendance policy");
            cells.put("reassessment", "—");
            cells.put("policy", version);
            cells.put("validation", structureErrors ? "Check the assessment structure" : "Ready");
            rows.add(new CourseBlueprintDTO.Row(null, !structureErrors, cells));
        }
        for (CourseTaskDTO task : tasks) {
            List<CourseAssessmentLineItemEvidence> rowsOfTask = evidence.getOrDefault(task.lineItemUuid(), List.of());
            List<String> competencyNames = rowsOfTask.stream().map(CourseAssessmentLineItemEvidence::getCompetencyUuid).distinct()
                    .map(competencies::get).filter(Objects::nonNull).map(CourseLearningOutcomeCompetency::getName).toList();
            CourseAssessment component = task.componentUuid() == null ? null : components.get(task.componentUuid());
            BigDecimal effective = task.courseContributionPercentage();
            BigDecimal componentWeight = task.componentWeightPercentage();
            Map<String, String> cells = new LinkedHashMap<>();
            cells.put("task", task.code() + " · " + task.title());
            cells.put("lesson", task.lessonNumber() == null ? "—" : "Lesson " + task.lessonNumber() + ": " + nz(task.lessonTitle()));
            cells.put("method", "quiz".equals(task.kind()) ? "Quiz" : "Rubric");
            cells.put("classification", task.formative() ? "Formative" : "Summative");
            cells.put("submission", task.submissionType() == null ? "—" : task.submissionType().getLabel());
            cells.put("session", task.deliveryContext() == TaskDeliveryContext.CLASS ? "In a class session" : "Independent");
            cells.put("due", task.dueAt() == null ? "Not set" : DUE.format(task.dueAt()));
            cells.put("component", task.componentTitle() == null ? "Unassigned" : task.componentTitle());
            cells.put("component_weight", pct(componentWeight));
            cells.put("task_weight", task.formative() ? "0%" : pct(share(effective, componentWeight)));
            cells.put("effective", pct(effective));
            cells.put("requirement", requirement(task));
            cells.put("outcomes", task.outcomeCodes().isEmpty() ? "—" : String.join(", ", task.outcomeCodes()));
            cells.put("competencies", !competencyNames.isEmpty() ? String.join("; ", competencyNames) : task.academicOnly() ? "Academic only" : "—");
            cells.put("sources", rowsOfTask.isEmpty() ? "—" : rowsOfTask.stream()
                    .map(row -> sourceText(row, sources, competencies)).collect(Collectors.joining("; ")));
            cells.put("instrument", nz(task.instrument()));
            cells.put("reassessment", task.allowReassessment() && (component == null || !Boolean.FALSE.equals(component.getAllowReassessment()))
                    ? "Allowed" : "Not allowed");
            cells.put("policy", version);
            cells.put("validation", task.issues().isEmpty() ? "Ready" : String.join("; ", task.issues()));
            rows.add(new CourseBlueprintDTO.Row(task.lineItemUuid(), task.issues().isEmpty(), cells));
        }
        int links = evidence.values().stream().mapToInt(List::size).sum();
        int blocking = (int) previewed.issues().stream().filter(i -> "error".equals(i.severity())).count();
        return new CourseBlueprintDTO(courseUuid, version, previewed.componentWeightTotal(), tasks.size(), links, blocking, COLUMNS, GROUPS, rows);
    }

    public String blueprintCsv(UUID courseUuid) {
        CourseBlueprintDTO blueprint = blueprint(courseUuid);
        List<List<String>> lines = new ArrayList<>();
        lines.add(COLUMNS.stream().map(CourseBlueprintDTO.Column::label).toList());
        blueprint.rows().forEach(row -> lines.add(COLUMNS.stream().map(c -> row.cells().getOrDefault(c.key(), "")).toList()));
        return csv(lines);
    }

    // -------------------------------------------------------------------- matrix

    public CourseCompetencyMatrixDTO matrix(UUID courseUuid) {
        course(courseUuid);
        CourseAssessmentPreviewDTO previewed = preview.preview(courseUuid);
        List<CourseTaskDTO> tasks = taskService.list(courseUuid);
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidence = evidence(tasks);
        Sources sources = sources(evidence);

        List<CourseCompetencyMatrixDTO.Lesson> lessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid).stream()
                .map(l -> new CourseCompetencyMatrixDTO.Lesson(l.getUuid(), l.getLessonNumber(), l.getTitle())).toList();
        List<CourseCompetencyMatrixDTO.Task> taskRows = tasks.stream()
                .map(t -> new CourseCompetencyMatrixDTO.Task(t.lineItemUuid(), t.code(), t.title(), t.lessonUuid(), t.finalAssessment(), t.instrument())).toList();
        List<CourseCompetencyMatrixDTO.Competency> rows = new ArrayList<>();
        for (CourseAssessmentPreviewDTO.Competency competency : previewed.competencies()) {
            List<CourseCompetencyMatrixDTO.Cell> cells = new ArrayList<>();
            for (CourseTaskDTO task : tasks) {
                List<CourseAssessmentLineItemEvidence> feeding = evidence.getOrDefault(task.lineItemUuid(), List.of()).stream()
                        .filter(row -> competency.uuid().equals(row.getCompetencyUuid())).toList();
                if (!feeding.isEmpty()) {
                    cells.add(new CourseCompetencyMatrixDTO.Cell(task.lineItemUuid(),
                            feeding.stream().map(row -> sources.name(row)).distinct().toList(),
                            feeding.stream().anyMatch(row -> Boolean.TRUE.equals(row.getRequired())),
                            feeding.stream().map(row -> new CourseCompetencyMatrixDTO.Evidence(sources.name(row),
                                    row.getEvidenceWeight(), row.getMinimumPercentage(),
                                    Boolean.TRUE.equals(row.getRequired()), Boolean.TRUE.equals(row.getCountsAsFinal()))).toList()));
                }
            }
            rows.add(new CourseCompetencyMatrixDTO.Competency(competency.uuid(), competency.code(), competency.name(), competency.outcomeCodes(),
                    competency.attainmentThresholdPercentage(), competency.minimumQualifyingTasks(), competency.requiredForCompletion(),
                    competency.finalEvidenceRequired(), competency.plannedTasks(), competency.finalEvidenceMapped(), competency.coverageOk(), cells));
        }
        return new CourseCompetencyMatrixDTO(courseUuid, lessons, taskRows, rows);
    }

    public String matrixCsv(UUID courseUuid) {
        course(courseUuid);
        CourseAssessmentPreviewDTO previewed = preview.preview(courseUuid);
        List<CourseTaskDTO> tasks = taskService.list(courseUuid);
        Map<UUID, List<CourseAssessmentLineItemEvidence>> evidence = evidence(tasks);
        Sources sources = sources(evidence);
        List<List<String>> lines = new ArrayList<>();
        lines.add(MATRIX_HEAD);
        for (CourseAssessmentPreviewDTO.Competency competency : previewed.competencies()) {
            String outcomes = String.join(";", competency.outcomeCodes());
            String threshold = plain(competency.attainmentThresholdPercentage());
            List<String> tail = List.of(threshold, String.valueOf(competency.minimumQualifyingTasks()),
                    yes(competency.finalEvidenceRequired()), yes(competency.requiredForCompletion()), competency.coverageOk() ? "Ready" : "Check");
            int before = lines.size();
            for (CourseTaskDTO task : tasks) {
                for (CourseAssessmentLineItemEvidence row : evidence.getOrDefault(task.lineItemUuid(), List.of())) {
                    if (!competency.uuid().equals(row.getCompetencyUuid())) {
                        continue;
                    }
                    List<String> line = new ArrayList<>(List.of(outcomes, competency.name(),
                            task.lessonNumber() == null ? "" : "Lesson " + task.lessonNumber(), task.code(), sources.name(row),
                            plain(row.getEvidenceWeight()), yes(Boolean.TRUE.equals(row.getRequired())),
                            row.getMinimumPercentage() == null ? threshold : plain(row.getMinimumPercentage()),
                            row.getMinimumPercentage() == null ? "Inherited" : "Set on source"));
                    line.addAll(tail);
                    lines.add(line);
                }
            }
            if (lines.size() == before) {
                List<String> line = new ArrayList<>(List.of(outcomes, competency.name(), "", "", "", "", "No", threshold, "Inherited"));
                line.addAll(tail);
                lines.add(line);
            }
        }
        return csv(lines);
    }

    // ------------------------------------------------------------------- helpers

    /** "Published v2" for a live course with no open draft, "Draft v3" for anything still being edited. */
    String versionLabel(Course course) {
        if (course.getParentCourseUuid() != null) {
            return "Draft v" + (latestVersion(course.getParentCourseUuid()) + 1);
        }
        int latest = latestVersion(course.getUuid());
        boolean live = course.getStatus() == ContentStatus.PUBLISHED && Boolean.TRUE.equals(course.getAdminApproved());
        if (live) {
            return latest == 0 ? "Published" : "Published v" + latest;
        }
        return "Draft v" + (latest + 1);
    }

    private int latestVersion(UUID courseUuid) {
        return snapshotRepository.findTopByCourseUuidOrderByVersionNumberDesc(courseUuid)
                .map(CourseVersionSnapshot::getVersionNumber).orElse(0);
    }

    private Course course(UUID courseUuid) {
        return courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course " + courseUuid + " not found"));
    }

    private Map<UUID, List<CourseAssessmentLineItemEvidence>> evidence(List<CourseTaskDTO> tasks) {
        if (tasks.isEmpty()) {
            return Map.of();
        }
        return evidenceRepository.findByLineItemUuidInOrderByDisplayOrderAscIdAsc(tasks.stream().map(CourseTaskDTO::lineItemUuid).toList()).stream()
                .collect(Collectors.groupingBy(CourseAssessmentLineItemEvidence::getLineItemUuid, LinkedHashMap::new, Collectors.toList()));
    }

    private Map<UUID, CourseLearningOutcomeCompetency> competencies(UUID courseUuid) {
        return competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity(), (a, b) -> a));
    }

    /** Names for the places evidence is read from: a criterion, a whole rubric, or the task score. */
    private record Sources(Map<UUID, RubricCriteria> criteria, Map<UUID, AssessmentRubric> rubrics) {
        String name(CourseAssessmentLineItemEvidence row) {
            RubricCriteria criterion = row.getCriteriaUuid() == null ? null : criteria.get(row.getCriteriaUuid());
            if (criterion != null) {
                return criterion.getComponentName();
            }
            AssessmentRubric rubric = row.getRubricUuid() == null ? null : rubrics.get(row.getRubricUuid());
            return rubric != null ? rubric.getTitle() : "Task score";
        }
    }

    private Sources sources(Map<UUID, List<CourseAssessmentLineItemEvidence>> evidence) {
        Set<UUID> criteria = new LinkedHashSet<>(), rubrics = new LinkedHashSet<>();
        evidence.values().stream().flatMap(List::stream).forEach(row -> {
            if (row.getCriteriaUuid() != null) {
                criteria.add(row.getCriteriaUuid());
            }
            if (row.getRubricUuid() != null) {
                rubrics.add(row.getRubricUuid());
            }
        });
        return new Sources(
                criteria.isEmpty() ? Map.of() : criteriaRepository.findByUuidIn(criteria).stream()
                        .collect(Collectors.toMap(RubricCriteria::getUuid, Function.identity(), (a, b) -> a)),
                rubrics.isEmpty() ? Map.of() : rubricRepository.findByUuidIn(rubrics).stream()
                        .collect(Collectors.toMap(AssessmentRubric::getUuid, Function.identity(), (a, b) -> a)));
    }

    private static String sourceText(CourseAssessmentLineItemEvidence row, Sources sources, Map<UUID, CourseLearningOutcomeCompetency> competencies) {
        CourseLearningOutcomeCompetency competency = competencies.get(row.getCompetencyUuid());
        String text = sources.name(row) + " → " + (competency == null ? "?" : competency.getName()) + " ×" + plain(row.getEvidenceWeight());
        if (Boolean.TRUE.equals(row.getRequired())) {
            BigDecimal minimum = row.getMinimumPercentage() != null ? row.getMinimumPercentage()
                    : competency == null ? null : competency.getAttainmentThresholdPercentage();
            text += " (required, min " + plain(minimum) + "%)";
        }
        return text;
    }

    private static String requirement(CourseTaskDTO task) {
        String base = task.formative() ? "Practice only"
                : task.mandatoryPass() ? "Mandatory pass" + (task.passMarkPercentage() == null ? "" : " " + plain(task.passMarkPercentage()) + "%")
                : task.required() ? "Required" : "Optional";
        return task.finalAssessment() ? base + ", final evidence" : base;
    }

    /** The task's share of its component, from its course contribution and the component's weight. */
    private static BigDecimal share(BigDecimal effective, BigDecimal componentWeight) {
        if (effective == null || componentWeight == null || componentWeight.signum() == 0) {
            return null;
        }
        return effective.multiply(HUNDRED).divide(componentWeight, 2, RoundingMode.HALF_UP);
    }

    static String pct(BigDecimal value) {
        return value == null ? "—" : plain(value) + "%";
    }

    static String plain(BigDecimal value) {
        if (value == null) {
            return "";
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return (stripped.scale() < 0 ? stripped.setScale(0) : stripped).toPlainString();
    }

    private static String yes(boolean value) {
        return value ? "Yes" : "No";
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    private static CourseBlueprintDTO.Column column(String key, String label, String area) {
        return new CourseBlueprintDTO.Column(key, label, area);
    }

    /**
     * CSV for spreadsheets: a byte-order mark so Excel reads UTF-8, every cell quoted, and a leading
     * quote on any cell that would otherwise be read as a formula.
     */
    static String csv(List<List<String>> lines) {
        StringBuilder out = new StringBuilder("﻿");
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                out.append("\r\n");
            }
            List<String> line = lines.get(i);
            for (int j = 0; j < line.size(); j++) {
                if (j > 0) {
                    out.append(',');
                }
                String cell = line.get(j) == null ? "" : line.get(j);
                if (!cell.isEmpty() && "=+-@\t".indexOf(cell.charAt(0)) >= 0 && !cell.matches("^-?\\d.*")) {
                    cell = "'" + cell;
                }
                out.append('"').append(cell.replace("\"", "\"\"")).append('"');
            }
        }
        return out.toString();
    }
}
