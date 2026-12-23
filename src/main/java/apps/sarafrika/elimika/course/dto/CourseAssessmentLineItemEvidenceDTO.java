package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** One piece of competency evidence an assessment task produces. */
@Schema(name = "CourseAssessmentLineItemEvidence",
        description = "A competency the task evidences, from one of its rubric criteria or from the task's own mark, "
                + "with the weight that evidence carries for the competency")
public record CourseAssessmentLineItemEvidenceDTO(
        @Schema(description = "**[REQUIRED]** The competency, one of the course's outcome competencies.")
        @NotNull(message = "competency_uuid is required on every evidence row")
        @JsonProperty("competency_uuid") UUID competencyUuid,
        @Schema(description = "**[READ-ONLY]** The competency's name.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("competency_name") String competencyName,
        @Schema(description = "**[READ-ONLY]** The rubric the criterion belongs to; null when the task's own mark is the evidence.",
                accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("rubric_uuid") UUID rubricUuid,
        @Schema(description = "**[OPTIONAL]** The criterion whose rating is the evidence; one of the task's rubric "
                + "criteria (and, when the task selects criteria, one of those). Omit to use the task's own mark.")
        @JsonProperty("criteria_uuid") UUID criteriaUuid,
        @Schema(description = "**[READ-ONLY]** The criterion's name.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("criteria_name") String criteriaName,
        @Schema(description = "**[OPTIONAL]** Relative weight among the competency's evidence under weighted "
                + "aggregation. Positive; 1 when omitted.", example = "1")
        @DecimalMin(value = "0.01", message = "An evidence weight must be positive")
        @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
        @Schema(description = "**[OPTIONAL]** Whether this is final-assessment evidence. False when omitted.")
        @JsonProperty("counts_as_final") Boolean countsAsFinal,
        @Schema(description = "**[OPTIONAL]** Whether the competency cannot be attained unless this source reaches its "
                + "minimum. False when omitted.")
        @JsonProperty("required") Boolean required,
        @Schema(description = "**[OPTIONAL]** The percentage this source must reach to qualify, 0 to 100; the "
                + "competency's threshold when omitted.", example = "75")
        @DecimalMin(value = "0", message = "A source minimum must be between 0 and 100")
        @DecimalMax(value = "100", message = "A source minimum must be between 0 and 100")
        @JsonProperty("minimum_percentage") BigDecimal minimumPercentage,
        @Schema(description = "**[READ-ONLY]** Position in the task's list, from 1.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("display_order") Integer displayOrder
) {
    public BigDecimal weight() {
        return evidenceWeight == null ? BigDecimal.ONE : evidenceWeight;
    }

    public boolean isRequired() {
        return Boolean.TRUE.equals(required);
    }

    public boolean isFinal() {
        return Boolean.TRUE.equals(countsAsFinal);
    }
}
