package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * The full, ordered outcome list for a course, replacing whatever it had. An empty list clears it.
 */
@Schema(name = "CourseLearningOutcomesRequest", description = "Replaces a course's learning outcomes",
        example = """
                {
                  "outcomes": [
                    {
                      "description": "Play a C major scale hands together",
                      "competencies": [
                        {
                          "name": "Note Reading Accuracy",
                          "rubric_uuids": ["7c9e6679-7425-40de-944b-e07fc1f90ae7"]
                        }
                      ]
                    }
                  ]
                }
                """)
public record CourseLearningOutcomesRequest(
        @Schema(description = "**[REQUIRED]** Every outcome the course should have, in display order; an empty "
                + "list clears them.")
        @NotNull(message = "outcomes is required; send an empty list to clear them")
        @Size(max = 50, message = "A course can have at most 50 learning outcomes")
        @Valid
        @JsonProperty("outcomes") List<Item> outcomes
) {

    @Schema(name = "CourseLearningOutcomesRequestItem")
    public record Item(
            @Schema(description = "**[OPTIONAL]** An existing outcome of this course to keep its identifier; omit "
                    + "for a new outcome.")
            @JsonProperty("uuid") UUID uuid,

            @Schema(description = "**[REQUIRED]** What learners will be able to do.")
            @NotBlank(message = "description is required")
            @Size(max = 500, message = "An outcome must not exceed 500 characters")
            @JsonProperty("description") String description,

            @Schema(description = "**[REQUIRED]** The competencies the outcome develops, in order, each named by the "
                    + "creator with the rubrics that evidence it. At least one.")
            @NotEmpty(message = "competencies is required: link each outcome to at least one competency")
            @Size(max = 10, message = "An outcome can develop at most 10 competencies")
            @Valid
            @JsonProperty("competencies") List<Competency> competencies
    ) {
    }

    @Schema(name = "CourseLearningOutcomesRequestCompetency")
    public record Competency(
            @Schema(description = "**[OPTIONAL]** An existing competency of this outcome to keep its identifier; "
                    + "omit for a new one. A new competency whose name the outcome already has reuses that row.")
            @JsonProperty("uuid") UUID uuid,

            @Schema(description = "**[REQUIRED]** The competency's name. Unique within the outcome, ignoring case.")
            @NotBlank(message = "name is required on every competency")
            @Size(max = 255, message = "A competency name must not exceed 255 characters")
            @JsonProperty("name") String name,

            @Schema(description = "**[OPTIONAL]** Rubrics that evidence the competency, in order. Omit or [] for none.")
            @Size(max = 20, message = "A competency can link at most 20 rubrics")
            @JsonProperty("rubric_uuids") List<UUID> rubricUuids,
            @Schema(description = "**[OPTIONAL]** Evidence score, in percent, at or above which the competency is "
                    + "attained. 70 when omitted.", example = "70")
            @DecimalMin(value = "0", message = "The attainment threshold must be between 0 and 100")
            @DecimalMax(value = "100", message = "The attainment threshold must be between 0 and 100")
            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
            @Schema(description = "**[OPTIONAL]** Distinct tasks that must have graded evidence before the competency "
                    + "is decided. 1 when omitted.", example = "1")
            @Min(value = 1, message = "A competency needs at least one qualifying task")
            @Max(value = 100, message = "A competency cannot require more than 100 qualifying tasks")
            @JsonProperty("minimum_qualifying_tasks") Integer minimumQualifyingTasks,
            @Schema(description = "**[OPTIONAL]** weighted (default), mean or latest.")
            @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
            @Schema(description = "**[OPTIONAL]** Whether a learner must attain the competency to pass the course. "
                    + "True when omitted.")
            @JsonProperty("required_for_completion") Boolean requiredForCompletion,
            @Schema(description = "**[OPTIONAL]** Whether at least one graded piece of evidence must come from a final "
                    + "assessment. False when omitted.")
            @JsonProperty("final_evidence_required") Boolean finalEvidenceRequired,
            @Schema(description = "**[OPTIONAL]** Whether an attained competency may go to the skills wallet. True when omitted.")
            @JsonProperty("wallet_eligible") Boolean walletEligible
    ) {
        public BigDecimal threshold() {
            return attainmentThresholdPercentage == null ? new BigDecimal("70.00") : attainmentThresholdPercentage;
        }

        public int minimumTasks() {
            return minimumQualifyingTasks == null ? 1 : minimumQualifyingTasks;
        }

        public CompetencyEvidenceAggregation aggregation() {
            return evidenceAggregation == null ? CompetencyEvidenceAggregation.WEIGHTED : evidenceAggregation;
        }

        public boolean required() {
            return requiredForCompletion == null || requiredForCompletion;
        }

        public boolean finalRequired() {
            return Boolean.TRUE.equals(finalEvidenceRequired);
        }

        public boolean wallet() {
            return walletEligible == null || walletEligible;
        }

        public List<UUID> rubrics() {
            return rubricUuids == null ? List.of() : rubricUuids;
        }

        /** The name as stored: trimmed, inner whitespace collapsed. */
        public String cleanName() {
            return name == null ? "" : name.trim().replaceAll("\\s+", " ");
        }
    }
}
