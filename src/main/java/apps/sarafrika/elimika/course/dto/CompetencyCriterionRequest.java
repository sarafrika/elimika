package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** A criterion added to a competency's rubric from the Competencies step, linked to the competency as it is made. */
@Schema(name = "CompetencyCriterionRequest",
        description = "A new rubric criterion: what is observed, its ratings' descriptors, its grading weight and minimum, and the evidence it gives the competency")
public record CompetencyCriterionRequest(
        @Schema(description = "The rubric the criterion goes into; one the competency links. Omitted when the competency links exactly one.")
        @JsonProperty("rubric_uuid") UUID rubricUuid,
        @NotBlank(message = "The criterion needs a name")
        @Size(max = 255, message = "The criterion name must be at most 255 characters")
        @JsonProperty("name") String name,
        @Size(max = 1000, message = "Observable evidence must be at most 1000 characters")
        @JsonProperty("observable_evidence") String observableEvidence,
        @Schema(description = "Grading weight in the rubric, percent; the rubric's criteria total 100%.")
        @DecimalMin(value = "0", message = "The weight must be between 0 and 100")
        @DecimalMax(value = "100", message = "The weight must be between 0 and 100")
        @JsonProperty("weight_percentage") BigDecimal weightPercentage,
        @Schema(description = "The rating a learner must reach on this criterion, by level order; null for none.")
        @Min(value = 1, message = "The minimum level must be at least 1")
        @JsonProperty("minimum_level_order") Integer minimumLevelOrder,
        @Schema(description = "What you would see at each rating, by level uuid.")
        @Valid
        @JsonProperty("descriptors") List<Descriptor> descriptors,
        @Schema(description = "Relative evidence weight for the competency; 1 when omitted.")
        @DecimalMin(value = "0.01", message = "The evidence weight must be positive")
        @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
        @JsonProperty("required") Boolean required,
        @Schema(description = "Source minimum for the competency, percent; empty inherits the competency threshold.")
        @DecimalMin(value = "0", message = "The source minimum must be between 0 and 100")
        @DecimalMax(value = "100", message = "The source minimum must be between 0 and 100")
        @JsonProperty("minimum_percentage") BigDecimal minimumPercentage
) {
    @Schema(name = "CompetencyCriterionDescriptor")
    public record Descriptor(
            @JsonProperty("level_uuid") UUID levelUuid,
            @Size(max = 2000) @JsonProperty("description") String description
    ) {
    }
}
