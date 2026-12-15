package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "CourseAssessmentLineItemRubricEvaluationSet",
        description = "A learner's piece of work marked against every rubric attached to its line item. "
                + "The line item is graded once each rubric is completed; its score is the sum of points "
                + "across the rubrics over the sum of their maximums."
)
public record CourseAssessmentLineItemRubricEvaluationSetDTO(

        @JsonProperty(value = "line_item_uuid", access = JsonProperty.Access.READ_ONLY)
        UUID lineItemUuid,

        @JsonProperty(value = "enrollment_uuid", access = JsonProperty.Access.READ_ONLY)
        UUID enrollmentUuid,

        @JsonProperty(value = "status", access = JsonProperty.Access.READ_ONLY)
        @Schema(description = "completed once every rubric is completed; pending while any rubric is still open; null before marking starts.")
        CourseAssessmentLineItemRubricEvaluationStatus status,

        @JsonProperty(value = "score", access = JsonProperty.Access.READ_ONLY)
        BigDecimal score,

        @JsonProperty(value = "max_score", access = JsonProperty.Access.READ_ONLY)
        BigDecimal maxScore,

        @JsonProperty(value = "percentage", access = JsonProperty.Access.READ_ONLY)
        BigDecimal percentage,

        @JsonProperty("evaluations")
        @Schema(description = "One evaluation per rubric, in the line item's rubric order. On write each names its rubric_uuid; "
                + "rubrics left out are unchanged.")
        @NotEmpty(message = "At least one rubric evaluation is required")
        @Valid
        List<CourseAssessmentLineItemRubricEvaluationDTO> evaluations
) {
}
