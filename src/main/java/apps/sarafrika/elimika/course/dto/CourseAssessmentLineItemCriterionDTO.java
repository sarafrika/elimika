package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** One criterion an assessment task is marked on, and its weight within the task. */
@Schema(name = "CourseAssessmentLineItemCriterion",
        description = "A criterion of one of the task's rubrics and its share of the task's mark")
public record CourseAssessmentLineItemCriterionDTO(
        @Schema(description = "**[REQUIRED]** The rubric the criterion belongs to; one of the task's rubrics.")
        @NotNull(message = "rubric_uuid is required on every criterion")
        @JsonProperty("rubric_uuid") UUID rubricUuid,

        @Schema(description = "**[READ-ONLY]** The rubric's title.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("rubric_title") String rubricTitle,

        @Schema(description = "**[REQUIRED]** The criterion.")
        @NotNull(message = "criteria_uuid is required on every criterion")
        @JsonProperty("criteria_uuid") UUID criteriaUuid,

        @Schema(description = "**[READ-ONLY]** The criterion's name.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("criteria_name") String criteriaName,

        @Schema(description = "**[REQUIRED]** Share of the task's mark, in percent. A task's criteria add up to 100.",
                example = "20")
        @NotNull(message = "weight_percentage is required on every criterion")
        @DecimalMin(value = "0.01", message = "A criterion weight must be positive")
        @DecimalMax(value = "100.00", message = "A criterion weight must not exceed 100")
        @JsonProperty("weight_percentage") BigDecimal weightPercentage,
        @Schema(description = "**[OPTIONAL]** The scoring level (its level_order) the rating must reach on this task; "
                + "a rating below it fails the task's criterion gate. Null for no minimum.", example = "3")
        @JsonProperty("minimum_level_order") Integer minimumLevelOrder,

        @Schema(description = "**[READ-ONLY]** Position in the task's list, from 1.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("display_order") Integer displayOrder
) {
}
