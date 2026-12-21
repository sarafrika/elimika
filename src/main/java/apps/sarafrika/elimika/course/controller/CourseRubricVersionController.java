package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseRubricUpgradeDTO;
import apps.sarafrika.elimika.course.internal.CourseRubricUpgrade;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Moving a course onto a newer version of one of its rubrics. */
@RestController
@RequestMapping(CourseRubricVersionController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Learning Outcomes")
public class CourseRubricVersionController {

    public static final String API_ROOT_PATH = "/api/v1/courses";

    private final CourseRubricUpgrade courseRubricUpgrade;
    private final CourseDraftService courseDraftService;

    @Operation(
            operationId = "upgradeCourseRubric",
            summary = "Move a course to a rubric's latest version",
            description = """
                    Re-points the course from the given rubric version to the latest version of its family: the
                    competencies, assessment components and line items that list it, the task criteria selections
                    and competency evidence that name its criteria (matched by position, then by name; a row whose
                    criterion no longer exists is dropped and counted), and the course's rubric associations.
                    Evaluations already recorded keep the version they were graded against. Course owner only;
                    409 when the rubric is already the latest. On a live, approved course the change lands on the
                    course's draft and goes through review like any other edit.
                    """)
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/rubrics/{rubricUuid}/upgrade")
    public ResponseEntity<ApiResponse<CourseRubricUpgradeDTO>> upgrade(@PathVariable UUID courseUuid, @PathVariable UUID rubricUuid) {
        UUID editable = courseDraftService.resolveEditableCourseUuid(courseUuid);
        return ResponseEntity.ok(ApiResponse.success(courseRubricUpgrade.upgrade(editable, rubricUuid),
                "Course moved to the rubric's latest version"));
    }
}
