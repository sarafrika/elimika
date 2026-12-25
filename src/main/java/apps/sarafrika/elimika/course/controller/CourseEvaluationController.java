package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseEvidencePlanDTO;
import apps.sarafrika.elimika.course.dto.CriterionCompetencyLinksRequest;
import apps.sarafrika.elimika.course.internal.CourseEvaluationService;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import apps.sarafrika.elimika.course.dto.MasterRubricRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import apps.sarafrika.elimika.course.dto.CompetencyCriterionRequest;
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

/** The Evaluation step: a course's master rubrics, each criterion's competency links, and a task's evidence plan. */
@RestController
@RequestMapping(CourseEvaluationController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Learning Outcomes")
public class CourseEvaluationController {

    public static final String API_ROOT_PATH = "/api/v1/courses";
    private static final String READ = "@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isPlatformAdmin()";

    private final CourseEvaluationService evaluation;

    @Operation(operationId = "getCourseEvaluation", summary = "Read a course's master rubrics and criterion links",
            description = "Every rubric a competency of the course links, with its scoring levels, criteria (code, name, "
                    + "observable evidence, master grading weight, minimum rating, descriptors), the competencies each "
                    + "criterion gives evidence for (with the task defaults: weight, required, source minimum) and the "
                    + "tasks that mark against it. Readable by anyone who can read the course's content.")
    @GetMapping("/{courseUuid}/evaluation")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<CourseEvaluationDTO>> read(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.read(courseUuid), "Course evaluation retrieved successfully"));
    }

    @Operation(operationId = "replaceCriterionCompetencyLinks", summary = "Set the competencies a criterion gives evidence for",
            description = "Replaces the criterion's links within this course: each names a competency of the course with the "
                    + "evidence weight, required flag and source minimum a task starts with when it picks the criterion. Tasks "
                    + "already set up keep their own rows. The criterion must belong to a rubric one of the course's competencies "
                    + "links. Course owner only; on a live, approved course the change lands on its draft.")
    @PutMapping("/{courseUuid}/criteria/{criteriaUuid}/competency-links")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseEvaluationDTO>> replaceLinks(@PathVariable UUID courseUuid, @PathVariable UUID criteriaUuid,
                                                                         @Valid @RequestBody CriterionCompetencyLinksRequest request) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.replaceLinks(courseUuid, criteriaUuid, request),
                "Criterion links updated successfully"));
    }

    @Operation(operationId = "createMasterRubric", summary = "Add a master rubric to the course",
            description = "A draft rubric of the course's creator with its rating scale (the five-level default when none is "
                    + "given), linked to the competencies it gives evidence for. Its criteria are then added and linked. Course "
                    + "owner only; on a live, approved course the link lands on its draft.")
    @PostMapping("/{courseUuid}/evaluation/rubrics")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseEvaluationDTO>> createMasterRubric(@PathVariable UUID courseUuid,
                                                                               @Valid @RequestBody MasterRubricRequest request) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.createMasterRubric(courseUuid, request), "Master rubric added"));
    }

    @Operation(operationId = "addCompetencyCriterion", summary = "Add a criterion to a competency's rubric",
            description = "The studio's Competencies step: a new criterion in one of the rubrics the competency links (the only one "
                    + "when `rubric_uuid` is omitted), with its observable evidence, ratings' descriptors, grading weight and minimum, "
                    + "linked to the competency as evidence with the given weight, required flag and source minimum. Refused on a "
                    + "frozen rubric. Course owner only; on a live, approved course the change lands on its draft.")
    @PostMapping("/{courseUuid}/competencies/{competencyUuid}/criteria")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseEvaluationDTO>> addCompetencyCriterion(@PathVariable UUID courseUuid, @PathVariable UUID competencyUuid,
                                                                                    @Valid @RequestBody CompetencyCriterionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.addCompetencyCriterion(courseUuid, competencyUuid, request), "Criterion added"));
    }

    @Operation(operationId = "removeMasterRubric", summary = "Take a master rubric out of the course",
            description = "Unlinks the rubric from every competency of the course; the rubric itself stays in the library. "
                    + "Refused while a task marks against it. Course owner only.")
    @DeleteMapping("/{courseUuid}/evaluation/rubrics/{rubricUuid}")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseEvaluationDTO>> removeMasterRubric(@PathVariable UUID courseUuid, @PathVariable UUID rubricUuid) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.removeMasterRubric(courseUuid, rubricUuid), "Master rubric removed"));
    }

    @Operation(operationId = "planLineItemEvidence", summary = "Plan a task's evidence from the criteria it would be marked on",
            description = "Nothing is stored. Returns the criteria filled in (a missing weight takes the criterion's master "
                    + "weight scaled to 100%, a missing minimum the master's), the evidence rows the task keeps, the rows the "
                    + "criteria's links add, the rows that would go, the criteria that give no competency evidence, and the "
                    + "competencies and outcomes the task would cover. Save the task with `rubric_uuids`, `criteria` and "
                    + "`evidence` from the plan to apply it. Course owner only.")
    @PostMapping("/{courseUuid}/assessments/{assessmentUuid}/line-items/{lineItemUuid}/evidence-plan")
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    public ResponseEntity<ApiResponse<CourseEvidencePlanDTO.Result>> plan(@PathVariable UUID courseUuid, @PathVariable UUID assessmentUuid,
                                                                          @PathVariable UUID lineItemUuid,
                                                                          @Valid @RequestBody CourseEvidencePlanDTO.Request request) {
        return ResponseEntity.ok(ApiResponse.success(evaluation.plan(courseUuid, assessmentUuid, lineItemUuid, request),
                "Evidence plan computed"));
    }
}
