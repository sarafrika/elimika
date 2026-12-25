package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseSubmissionDTO;
import apps.sarafrika.elimika.course.dto.CourseSubmissionRequest;
import apps.sarafrika.elimika.course.internal.CourseSubmissionService;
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

/** The builder's Review and submit step: where a course stands in review, and sending it to a moderator. */
@RestController
@RequestMapping(CourseSubmissionController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Submission")
public class CourseSubmissionController {

    public static final String API_ROOT_PATH = "/api/v1/courses";

    private final CourseSubmissionService reviews;

    @Operation(operationId = "getCourseSubmission", summary = "Read where a course stands in review",
            description = "The review state (draft, in review, changes requested, rejected, published, published with a pending edit), "
                    + "who acts next, each builder step's readiness, the blocking checks with the step that fixes them, warnings and "
                    + "content notes, the details still missing, the moderator's latest remarks and the review history. For the "
                    + "course's owner, a moderator or a platform admin.")
    @GetMapping("/{courseUuid}/submission")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid) or @domainSecurityService.isContentModerator()")
    public ResponseEntity<ApiResponse<CourseSubmissionDTO>> review(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(reviews.submission(courseUuid), "Course submission state retrieved successfully"));
    }

    @Operation(operationId = "submitCourseForReview", summary = "Submit a course to a moderator",
            description = "Sends a finished course for review with an optional note on what changed and what to look at. Refused "
                    + "while a blocking check fails or a required detail is missing, when the course is already waiting, and for a "
                    + "live approved course, whose edits go to review by themselves. The course stays hidden from learners until a "
                    + "moderator approves it. Course owner only.")
    @PostMapping("/{courseUuid}/submission")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseSubmissionDTO>> submit(@PathVariable UUID courseUuid,
                                                               @Valid @RequestBody(required = false) CourseSubmissionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(reviews.submit(courseUuid, request == null ? null : request.reason()),
                "Course submitted for review"));
    }
}
