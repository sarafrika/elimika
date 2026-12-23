package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Replaces the competencies a criterion gives evidence for, within one course. */
@Schema(name = "CriterionCompetencyLinksRequest", description = "The competencies a criterion gives evidence for, with the task defaults",
        example = """
                {"links": [{"competency_uuid": "7c9e6679-7425-40de-944b-e07fc1f90ae7", "evidence_weight": 1, "required": false}]}
                """)
public record CriterionCompetencyLinksRequest(
        @Schema(description = "**[REQUIRED]** Every competency of this course the criterion shows; an empty list unlinks it.")
        @NotNull(message = "links is required; send an empty list to unlink the criterion")
        @Size(max = 50, message = "A criterion can link at most 50 competencies")
        @Valid
        @JsonProperty("links") List<Link> links
) {
    @Schema(name = "CriterionCompetencyLinksRequestLink")
    public record Link(
            @Schema(description = "**[REQUIRED]** A competency of this course.")
            @NotNull(message = "competency_uuid is required on every link")
            @JsonProperty("competency_uuid") UUID competencyUuid,
            @Schema(description = "**[OPTIONAL]** Relative evidence weight a task starts with; 1 when omitted.", example = "1")
            @DecimalMin(value = "0.01", message = "An evidence weight must be positive")
            @DecimalMax(value = "100", message = "An evidence weight must not exceed 100")
            @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
            @Schema(description = "**[OPTIONAL]** Whether the source is required; false when omitted.")
            @JsonProperty("required") Boolean required,
            @Schema(description = "**[OPTIONAL]** Source minimum, 0 to 100; omitted inherits the competency threshold.")
            @DecimalMin(value = "0", message = "A source minimum must be between 0 and 100")
            @DecimalMax(value = "100", message = "A source minimum must be between 0 and 100")
            @JsonProperty("minimum_percentage") BigDecimal minimumPercentage
    ) {
        public BigDecimal weight() {
            return evidenceWeight == null ? BigDecimal.ONE : evidenceWeight;
        }

        public boolean isRequired() {
            return Boolean.TRUE.equals(required);
        }
    }
}
