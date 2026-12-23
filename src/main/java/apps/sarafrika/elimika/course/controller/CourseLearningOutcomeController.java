package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesDTO;
import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesRequest;
import apps.sarafrika.elimika.course.service.CourseLearningOutcomeService;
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

/**
 * A course's learning outcomes and competencies, edited as two ordered lists in the course builder. A
 * competency serves one or more outcomes and links the rubrics that evidence it; those rubrics are the
 * ones assessment components may attach.
 */
@RestController
@RequestMapping(CourseLearningOutcomeController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Learning Outcomes",
        description = "Outcomes of a course and the competencies that show them, with the rubrics that evidence each")
public class CourseLearningOutcomeController {

    public static final String API_ROOT_PATH = "/api/v1/courses";

    private final CourseLearningOutcomeService courseLearningOutcomeService;

    @Operation(
            operationId = "getCourseLearningOutcomes",
            summary = "List a course's learning outcomes and competencies",
            description = """
                    Two lists in display order: outcomes (code, statement, learning domain, conditions, performance
                    standard) and competencies (code, name, description, level, the outcomes each serves, its rubrics
                    and attainment rules). Readable by anyone who can read the course; a course the caller may not read
                    answers 404. Anonymous visitors may read the outcomes of a public course (published, active,
                    admin-approved).

                    On a live course with a pending edit this returns the live list. The author reads the proposed
                    list from the draft course (`draft_course_uuid` on the pending edit).
                    """)
    @GetMapping("/{uuid}/learning-outcomes")
    public ResponseEntity<ApiResponse<CourseLearningOutcomesDTO>> getLearningOutcomes(@PathVariable UUID uuid) {
        return ResponseEntity.ok(ApiResponse.success(
                courseLearningOutcomeService.getOutcomes(uuid), "Course learning outcomes retrieved successfully"));
    }

    @Operation(
            operationId = "replaceCourseLearningOutcomes",
            summary = "Replace a course's learning outcomes",
            description = """
                    Replaces the whole ordered list; an empty list clears it. Course owner only.

                    Every outcome needs a description and at least one competency (`skill_uuid`, from
                    GET /api/v1/skills), each with the rubrics that evidence it. An unknown skill, a newly linked
                    retired skill, a skill repeated on one outcome, an unknown rubric or a rubric listed twice on one
                    competency answers 400. Pass an outcome's or competency's `uuid` to keep its identifier.

                    The course's `objectives` text is rewritten from the list. The rubrics linked here, across all
                    outcomes, are the course's master rubric: the only ones an assessment component or line item of
                    the course may newly attach.

                    On a live, approved course the change lands on the course's draft and goes through review like
                    any other edit; the response is then the draft's list, and `course_uuid` is the draft.
                    """)
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PutMapping("/{uuid}/learning-outcomes")
    public ResponseEntity<ApiResponse<CourseLearningOutcomesDTO>> replaceLearningOutcomes(
            @PathVariable UUID uuid,
            @Valid @RequestBody CourseLearningOutcomesRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                courseLearningOutcomeService.replaceOutcomes(uuid, request),
                "Course learning outcomes updated successfully"));
    }
}
