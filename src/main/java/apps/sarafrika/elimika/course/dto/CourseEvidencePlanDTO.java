package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * What choosing a set of criteria for a task would do to its competency evidence: the evidence rows
 * the task would carry (its own rows for criteria it keeps, the criteria's default links for new
 * ones), the rows that would go, and the criteria that give no competency evidence. Nothing is
 * stored; the caller saves the task with the returned rows.
 */
public final class CourseEvidencePlanDTO {
    private CourseEvidencePlanDTO() {
    }

    @Schema(name = "CourseEvidencePlanRequest", description = "The criteria a task would be marked on")
    public record Request(
            @Schema(description = "**[REQUIRED]** The criteria, from the task's rubrics or any master rubric of the course.")
            @NotNull(message = "criteria is required")
            @Size(max = 50, message = "A task can select at most 50 criteria")
            @Valid
            @JsonProperty("criteria") List<CourseAssessmentLineItemCriterionDTO> criteria
    ) {
    }

    @Schema(name = "CourseEvidencePlan", description = "The evidence rows a task would carry after choosing its criteria")
    public record Result(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @Schema(description = "The rubrics the task would mark against, in criterion order")
            @JsonProperty("rubric_uuids") List<UUID> rubricUuids,
            @Schema(description = "The criteria as they would be stored, weights and minimums filled in")
            @JsonProperty("criteria") List<CourseAssessmentLineItemCriterionDTO> criteria,
            @Schema(description = "Rows the task already has and keeps")
            @JsonProperty("kept") List<CourseAssessmentLineItemEvidenceDTO> kept,
            @Schema(description = "Rows the criteria's default links add")
            @JsonProperty("added") List<CourseAssessmentLineItemEvidenceDTO> added,
            @Schema(description = "Rows the task has that would go, their criterion no longer chosen")
            @JsonProperty("removed") List<CourseAssessmentLineItemEvidenceDTO> removed,
            @Schema(description = "The rows to save: kept then added")
            @JsonProperty("evidence") List<CourseAssessmentLineItemEvidenceDTO> evidence,
            @Schema(description = "Chosen criteria linked to no competency: they count for the grade only")
            @JsonProperty("unlinked_criteria") List<String> unlinkedCriteria,
            @Schema(description = "Competencies the task would give evidence for")
            @JsonProperty("competencies") List<Named> competencies,
            @Schema(description = "Outcomes those competencies serve")
            @JsonProperty("outcomes") List<Named> outcomes
    ) {
    }

    @Schema(name = "CourseEvidencePlanNamed")
    public record Named(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name
    ) {
    }
}
