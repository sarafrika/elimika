package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentSimulationDTO;
import apps.sarafrika.elimika.course.internal.CourseAssessmentPreview;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Reading a course's assessment configuration as one piece, with its problems, and simulating a learner through it. */
@RestController
@RequestMapping(CourseAssessmentPreviewController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Gradebook")
public class CourseAssessmentPreviewController {

    public static final String API_ROOT_PATH = "/api/v1/courses";
    private static final String READ = "@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isPlatformAdmin()";

    private final CourseAssessmentPreview preview;

    @Operation(operationId = "getCourseAssessmentPreview", summary = "Preview and validate a course's assessment",
            description = "The components and their tasks (weights, rubrics, criteria, evidence, must-pass), each "
                    + "competency's coverage (which tasks feed it, whether enough do), the policy, and every configuration "
                    + "problem found: errors (unbalanced weights, empty required components, incomplete rubrics, competencies "
                    + "that cannot be decided) and warnings (lessons without a task, outdated rubric versions, no pass mark). "
                    + "`ready` is true when there is no error.")
    @GetMapping("/{courseUuid}/assessment-preview")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseAssessmentPreviewDTO>> preview(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(preview.preview(courseUuid), "Assessment preview retrieved successfully"));
    }

    @Operation(operationId = "simulateCourseAssessment", summary = "Simulate a learner through the course's assessment",
            description = "Runs an imagined learner through the configuration with the gradebook's own rules: component "
                    + "aggregation, the final grade, the pass mark, the attendance gate, must-pass tasks and the competency "
                    + "rules (a task's percentage stands for every criterion rating on it). Nothing is stored.")
    @PostMapping("/{courseUuid}/assessment-preview/simulate")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseAssessmentSimulationDTO.Result>> simulate(@PathVariable UUID courseUuid,
                                                                                      @Valid @RequestBody(required = false) CourseAssessmentSimulationDTO.Request request) {
        return ResponseEntity.ok(ApiResponse.success(preview.simulate(courseUuid, request), "Assessment simulated"));
    }
}
