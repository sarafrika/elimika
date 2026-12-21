package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPolicyDTO;
import apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** A course's assessment policy: pass mark, gates and reassessment rules. */
@RestController
@RequestMapping(CourseAssessmentPolicyController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Gradebook")
public class CourseAssessmentPolicyController {

    public static final String API_ROOT_PATH = "/api/v1/courses";

    private final CourseAssessmentPolicies policies;

    @Operation(operationId = "getCourseAssessmentPolicy", summary = "Read a course's assessment policy",
            description = "The pass mark, the attendance gate, what a must-pass task below its pass mark does, and the "
                    + "reassessment rules (attempts, selected attempt, cap). A course that never saved one answers the "
                    + "defaults with `saved` false; they enforce nothing beyond the pass mark.")
    @GetMapping("/{courseUuid}/assessment-policy")
    @PreAuthorize("@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isPlatformAdmin()")
    public ResponseEntity<ApiResponse<CourseAssessmentPolicyDTO>> get(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(policies.read(courseUuid), "Assessment policy retrieved successfully"));
    }

    @Operation(operationId = "replaceCourseAssessmentPolicy", summary = "Replace a course's assessment policy",
            description = "Course owner only. The pass mark is written to the course. Like the grade bands, the policy "
                    + "applies to the live course at once: the next grade recalculation uses it. A regrade counts as a "
                    + "reassessment, so `max_attempts` of 1 also refuses corrections.")
    @PutMapping("/{courseUuid}/assessment-policy")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid) or @domainSecurityService.isPlatformAdmin()")
    public ResponseEntity<ApiResponse<CourseAssessmentPolicyDTO>> replace(@PathVariable UUID courseUuid,
                                                                           @Valid @RequestBody CourseAssessmentPolicyDTO body) {
        return ResponseEntity.ok(ApiResponse.success(policies.replace(courseUuid, body), "Assessment policy saved successfully"));
    }
}
