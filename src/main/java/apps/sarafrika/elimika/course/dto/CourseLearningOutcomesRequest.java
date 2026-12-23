package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.LearningDomain;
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
 * The full outcome and competency lists for a course, replacing whatever it had. A competency names
 * the outcomes it serves by their position in the request's outcome list, so new outcomes and the
 * competencies that serve them can be saved in one call.
 */
@Schema(name = "CourseLearningOutcomesRequest", description = "Replaces a course's learning outcomes and competencies",
        example = """
                {
                  "outcomes": [
                    {
                      "description": "Play a steady eight-bar rhythm",
                      "learning_domain": "practical_skill",
                      "conditions": "Unseen score, 60 seconds of preparation",
                      "performance_standard": "A steady pulse through all eight bars"
                    }
                  ],
                  "competencies": [
                    {
                      "name": "Pulse control",
                      "level": "Foundation",
                      "outcome_indexes": [0],
                      "rubric_uuids": ["7c9e6679-7425-40de-944b-e07fc1f90ae7"]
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
        @JsonProperty("outcomes") List<Item> outcomes,
        @Schema(description = "**[REQUIRED]** Every competency the course should have, in display order; an empty "
                + "list clears them.")
        @NotNull(message = "competencies is required; send an empty list to clear them")
        @Size(max = 100, message = "A course can have at most 100 competencies")
        @Valid
        @JsonProperty("competencies") List<Competency> competencies
) {
    @Schema(name = "CourseLearningOutcomesRequestItem")
    public record Item(
            @Schema(description = "**[OPTIONAL]** An existing outcome of this course to keep its identifier and code; "
                    + "omit for a new outcome.")
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "**[REQUIRED]** What learners will be able to do. Start with an observable action.")
            @NotBlank(message = "description is required")
            @Size(max = 500, message = "An outcome must not exceed 500 characters")
            @JsonProperty("description") String description,
            @Schema(description = "**[OPTIONAL]** knowledge, practical_skill, integrated_skill or professional_behaviour.")
            @JsonProperty("learning_domain") LearningDomain learningDomain,
            @Schema(description = "**[OPTIONAL]** Under what conditions the outcome is shown.")
            @Size(max = 1000, message = "conditions must not exceed 1000 characters")
            @JsonProperty("conditions") String conditions,
            @Schema(description = "**[OPTIONAL]** The measurable standard of good performance.")
            @Size(max = 2000, message = "performance_standard must not exceed 2000 characters")
            @JsonProperty("performance_standard") String performanceStandard
    ) {
        public String cleanDescription() {
            return description == null ? "" : description.trim();
        }

        public String cleanConditions() {
            return conditions == null || conditions.isBlank() ? null : conditions.trim();
        }

        public String cleanStandard() {
            return performanceStandard == null || performanceStandard.isBlank() ? null : performanceStandard.trim();
        }
    }

    @Schema(name = "CourseLearningOutcomesRequestCompetency")
    public record Competency(
            @Schema(description = "**[OPTIONAL]** An existing competency of this course to keep its identifier and code; "
                    + "omit for a new one. A new competency whose name the course already has reuses that row.")
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "**[REQUIRED]** The competency's name. Unique within the course, ignoring case.")
            @NotBlank(message = "name is required on every competency")
            @Size(max = 255, message = "A competency name must not exceed 255 characters")
            @JsonProperty("name") String name,
            @Schema(description = "**[OPTIONAL]** What the capability is.")
            @Size(max = 2000, message = "A competency description must not exceed 2000 characters")
            @JsonProperty("description") String description,
            @Schema(description = "**[OPTIONAL]** The level the course develops it at, e.g. Foundation.")
            @Size(max = 50, message = "A competency level must not exceed 50 characters")
            @JsonProperty("level") String level,
            @Schema(description = "**[REQUIRED]** Positions (0-based) in `outcomes` of the outcomes this competency "
                    + "serves. At least one, each within the list.")
            @NotEmpty(message = "outcome_indexes is required: a competency serves at least one outcome")
            @Size(max = 50, message = "A competency can serve at most 50 outcomes")
            @JsonProperty("outcome_indexes") List<Integer> outcomeIndexes,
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

        public List<Integer> outcomes() {
            return outcomeIndexes == null ? List.of() : outcomeIndexes;
        }

        /** The name as stored: trimmed, inner whitespace collapsed. */
        public String cleanName() {
            return name == null ? "" : name.trim().replaceAll("\\s+", " ");
        }

        public String cleanDescription() {
            return description == null || description.isBlank() ? null : description.trim();
        }

        public String cleanLevel() {
            return level == null || level.isBlank() ? null : level.trim();
        }
    }
}
