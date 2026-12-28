package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseLessonPlanDTO;
import apps.sarafrika.elimika.course.internal.CourseLessonPlanService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** The Lessons step's lesson plans: what each lesson teaches, beside what its tasks assess. */
@RestController
@RequestMapping(CourseLessonPlanController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Lesson Plans")
public class CourseLessonPlanController {

    public static final String API_ROOT_PATH = "/api/v1/courses";
    private static final String READ = "@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isContentModerator()";

    private final CourseLessonPlanService plans;

    @Operation(operationId = "getCourseLessonPlan", summary = "Read a course's lesson plans",
            description = "Each lesson with its learn pages, practice activities and tasks; the competencies it plans, each "
                    + "saying whether a task in the lesson assesses it; the outcomes those competencies serve and any taught "
                    + "beyond them with the rationale; whether it is deliberately not assessed and why; and the competencies "
                    + "its tasks assess that it does not plan. Readable by anyone who can read the course's content, and by moderators.")
    @GetMapping("/{courseUuid}/lesson-plan")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseLessonPlanDTO>> read(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(plans.read(courseUuid), "Lesson plans retrieved successfully"));
    }

    @Operation(operationId = "updateLessonPlan", summary = "Set one lesson's plan",
            description = "Replaces the lesson's planned competencies and extra outcomes (outcomes the competencies already "
                    + "serve are dropped from the extras), the rationale for the extras, and whether the lesson is "
                    + "deliberately not assessed, with the reason that then requires. Course owner only; on a live, approved "
                    + "course the change lands on its draft.")
    @PutMapping("/{courseUuid}/lessons/{lessonUuid}/plan")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseLessonPlanDTO>> update(@PathVariable UUID courseUuid, @PathVariable UUID lessonUuid,
                                                                   @Valid @RequestBody CourseLessonPlanDTO.Request request) {
        return ResponseEntity.ok(ApiResponse.success(plans.update(courseUuid, lessonUuid, request), "Lesson plan saved"));
    }

    @Operation(operationId = "linkLessonPlanCompetencies", summary = "Add competencies to several lessons' plans",
            description = "Adds each competency to each lesson's plan; nothing already planned is removed. Course owner only; "
                    + "on a live, approved course the change lands on its draft.")
    @PostMapping("/{courseUuid}/lesson-plan/link")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseLessonPlanDTO>> link(@PathVariable UUID courseUuid,
                                                                 @Valid @RequestBody CourseLessonPlanDTO.LinkRequest request) {
        return ResponseEntity.ok(ApiResponse.success(plans.link(courseUuid, request), "Lesson plans updated"));
    }
}
