package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseBlueprintDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyMatrixDTO;
import apps.sarafrika.elimika.course.dto.CourseEditDiffDTO;
import apps.sarafrika.elimika.course.internal.CourseBlueprintService;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** The review step's other two views of a course, the assessment blueprint and the competency matrix, and what an edit changes. */
@RestController
@RequestMapping(CourseBlueprintController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Submission")
public class CourseBlueprintController {

    public static final String API_ROOT_PATH = "/api/v1/courses";
    private static final String READ = "@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isContentModerator()";
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final CourseBlueprintService blueprints;
    private final CourseDraftService drafts;
    private final CourseRepository courseRepository;

    @Operation(operationId = "getCourseBlueprint", summary = "Read a course's assessment blueprint",
            description = "One row per task, and one per attendance component: lesson, method, classification, submission, session, "
                    + "deadline, component and its weight, the task's share, its course percentage, the requirement, outcomes, "
                    + "competencies, evidence sources and weights, instrument version, reassessment, policy version and validation. "
                    + "`columns` lists every column in export order and `groups` names the usual subsets. Reads the course given, so "
                    + "pass a live course's draft to see the edit in progress.")
    @GetMapping("/{courseUuid}/blueprint")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseBlueprintDTO>> blueprint(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(blueprints.blueprint(courseUuid), "Assessment blueprint retrieved successfully"));
    }

    @Operation(operationId = "exportCourseBlueprint", summary = "Export a course's assessment blueprint as CSV",
            description = "Every blueprint column, one row per task, UTF-8 with a byte-order mark so spreadsheets read it as such.")
    @GetMapping(value = "/{courseUuid}/blueprint/csv", produces = "text/csv")
    @PreAuthorize(READ)
    public ResponseEntity<String> blueprintCsv(@PathVariable UUID courseUuid) {
        return csv(blueprints.blueprintCsv(courseUuid), "blueprint.csv");
    }

    @Operation(operationId = "getCourseCompetencyMatrix", summary = "Read a course's competency matrix",
            description = "Planned coverage, not learner results: each competency with the tasks that will give evidence for it, the "
                    + "sources read on each task and whether one is required, plus the lessons and tasks to lay the matrix out by "
                    + "lesson or by task.")
    @GetMapping("/{courseUuid}/competency-matrix")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseCompetencyMatrixDTO>> matrix(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(blueprints.matrix(courseUuid), "Competency matrix retrieved successfully"));
    }

    @Operation(operationId = "exportCourseCompetencyMatrix", summary = "Export a course's competency matrix as CSV",
            description = "One row per evidence link (or one per competency with none): outcome codes, competency, lesson, task, source, "
                    + "relative evidence weight, required source, source minimum and its basis, threshold, minimum tasks, final "
                    + "evidence, completion gate and coverage.")
    @GetMapping(value = "/{courseUuid}/competency-matrix/csv", produces = "text/csv")
    @PreAuthorize(READ)
    public ResponseEntity<String> matrixCsv(@PathVariable UUID courseUuid) {
        return csv(blueprints.matrixCsv(courseUuid), "competency-matrix.csv");
    }

    @Operation(operationId = "getCourseEditChanges", summary = "Read what a live course's open edit changes",
            description = "The same comparison a moderator sees: changed course fields, lessons added, removed and changed, and every "
                    + "difference in outcomes, competencies, assessment structure, tasks and rubrics. Accepts the live course or its "
                    + "draft. With no open edit the lists are empty. For the course's owner, a moderator or a platform admin.")
    @GetMapping("/{courseUuid}/submission/changes")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid) or @domainSecurityService.isContentModerator()")
    public ResponseEntity<ApiResponse<CourseEditDiffDTO>> changes(@PathVariable UUID courseUuid) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course " + courseUuid + " not found"));
        UUID live = course.getParentCourseUuid() != null ? course.getParentCourseUuid() : courseUuid;
        CourseEditDiffDTO diff = drafts.findDraft(live).map(draft -> drafts.diff(live))
                .orElseGet(() -> new CourseEditDiffDTO(live, null, List.of(), 0, 0, 0, List.of()));
        return ResponseEntity.ok(ApiResponse.success(diff, "Course edit changes retrieved successfully"));
    }

    private static ResponseEntity<String> csv(String body, String filename) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(body);
    }
}
