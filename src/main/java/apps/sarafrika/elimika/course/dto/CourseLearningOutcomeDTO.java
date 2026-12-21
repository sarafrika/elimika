package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * One learning outcome, as returned by {@code GET /api/v1/courses/{uuid}/learning-outcomes}: the
 * competencies it develops, each with the rubrics that evidence it.
 */
@Schema(name = "CourseLearningOutcome",
        description = "What learners can do by the end of a course, the competencies it develops (named by the "
                + "creator) and, per competency, the rubrics that evidence it")
public record CourseLearningOutcomeDTO(
        @Schema(description = "**[READ-ONLY]** Identifier of the outcome.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("uuid") UUID uuid,

        @Schema(description = "**[READ-ONLY]** The course that has the outcome. On a live course with a pending edit "
                + "this is the draft course after a PUT.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("course_uuid") UUID courseUuid,

        @Schema(description = "What learners will be able to do.", example = "Play a C major scale hands together")
        @JsonProperty("description") String description,

        @Schema(description = "The competencies the outcome develops, in order. Empty only on outcomes carried over "
                + "from the old objectives text, which must be given one before they can be saved again.")
        @JsonProperty("competencies") List<Competency> competencies,

        @Schema(description = "**[READ-ONLY]** Position in the list, from 1.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("display_order") int displayOrder
) {

    @Schema(name = "CourseLearningOutcomeCompetency",
            description = "A competency an outcome develops, named by the course creator, and the rubrics that evidence it")
    public record Competency(
            @Schema(description = "**[READ-ONLY]** Identifier of the competency.", accessMode = Schema.AccessMode.READ_ONLY)
            @JsonProperty("uuid") UUID uuid,

            @Schema(description = "The competency's name, as the course creator wrote it.", example = "Rhythmic Accuracy")
            @JsonProperty("name") String name,

            @Schema(description = "Rubrics that evidence the competency, in order. Together across the course's outcomes "
                    + "these are the course's master rubric: the only rubrics an assessment component or line item "
                    + "may newly attach.")
            @JsonProperty("rubric_uuids") List<UUID> rubricUuids,

            @Schema(description = "**[READ-ONLY]** The linked rubrics' titles, in the same order.",
                    accessMode = Schema.AccessMode.READ_ONLY)
            @JsonProperty("rubrics") List<Rubric> rubrics,

            @Schema(description = "Evidence score, in percent, at or above which the competency is attained.", example = "70")

            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,

            @Schema(description = "Distinct tasks that must have graded evidence before the competency is decided.", example = "1")

            @JsonProperty("minimum_qualifying_tasks") Integer minimumQualifyingTasks,

            @Schema(description = "How evidence from several tasks becomes one score: weighted, mean or latest.")

            @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,

            @Schema(description = "A learner must attain the competency to pass the course.")

            @JsonProperty("required_for_completion") Boolean requiredForCompletion,

            @Schema(description = "At least one graded piece of evidence must come from a final assessment.")

            @JsonProperty("final_evidence_required") Boolean finalEvidenceRequired,

            @Schema(description = "An attained competency may go to the learner's skills wallet.")

            @JsonProperty("wallet_eligible") Boolean walletEligible,

            @Schema(description = "**[READ-ONLY]** Position under the outcome, from 1.", accessMode = Schema.AccessMode.READ_ONLY)
            @JsonProperty("display_order") int displayOrder
    ) {
    }

    @Schema(name = "CourseLearningOutcomeRubric")
    public record Rubric(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("title") String title,
            @Schema(description = "**[READ-ONLY]** The linked version's number.", accessMode = Schema.AccessMode.READ_ONLY)
            @JsonProperty("version_number") Integer versionNumber,
            @Schema(description = "**[READ-ONLY]** A newer version of the rubric when one exists; upgrade the course with "
                    + "POST /courses/{uuid}/rubrics/{rubricUuid}/upgrade.", accessMode = Schema.AccessMode.READ_ONLY)
            @JsonProperty("latest_version_uuid") UUID latestVersionUuid
    ) {
    }
}
