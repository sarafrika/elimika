package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyAttainmentStatus;
import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Where one learner stands on one competency of a course, with the evidence behind it. */
@Schema(name = "CourseCompetencyAttainment",
        description = "A learner's standing on one competency: the rules, the evidence gathered so far and the decision")
public record CourseCompetencyAttainmentDTO(
        @JsonProperty("competency_uuid") UUID competencyUuid,
        @JsonProperty("competency_name") String competencyName,
        @Schema(description = "CMP-nn")
        @JsonProperty("competency_code") String competencyCode,
        @Schema(description = "The outcomes the competency serves")
        @JsonProperty("outcomes") List<Outcome> outcomes,
        @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
        @JsonProperty("minimum_qualifying_tasks") Integer minimumQualifyingTasks,
        @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
        @JsonProperty("required_for_completion") Boolean requiredForCompletion,
        @JsonProperty("final_evidence_required") Boolean finalEvidenceRequired,
        @JsonProperty("wallet_eligible") Boolean walletEligible,
        @Schema(description = "The aggregated evidence score, in percent; null until any evidence is graded.")
        @JsonProperty("score_percentage") BigDecimal scorePercentage,
        @Schema(description = "Distinct tasks whose graded evidence for the competency reaches the threshold.")
        @JsonProperty("qualifying_tasks") int qualifyingTasks,
        @Schema(description = "Distinct tasks with graded evidence for the competency, whether or not they reach the threshold.")
        @JsonProperty("graded_tasks") int gradedTasks,
        @Schema(description = "Every required source is graded at or above its minimum (true when none is required).")
        @JsonProperty("required_sources_met") boolean requiredSourcesMet,
        @JsonProperty("final_evidence_present") boolean finalEvidencePresent,
        @JsonProperty("status") CompetencyAttainmentStatus status,
        @JsonProperty("evidence") List<Evidence> evidence
) {
    @Schema(name = "CourseCompetencyAttainmentOutcome")
    public record Outcome(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("description") String description
    ) {
    }

    @Schema(name = "CourseCompetencyAttainmentEvidence")
    public record Evidence(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("line_item_title") String lineItemTitle,
            @JsonProperty("rubric_uuid") UUID rubricUuid,
            @JsonProperty("criteria_uuid") UUID criteriaUuid,
            @JsonProperty("criteria_name") String criteriaName,
            @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
            @JsonProperty("counts_as_final") Boolean countsAsFinal,
            @Schema(description = "The competency cannot be attained unless this source reaches its minimum.")
            @JsonProperty("required") Boolean required,
            @Schema(description = "The percentage this source must reach; null means the competency threshold.")
            @JsonProperty("minimum_percentage") BigDecimal minimumPercentage,
            @Schema(description = "The learner's result on this evidence, in percent; null until graded.")
            @JsonProperty("percentage") BigDecimal percentage,
            @JsonProperty("graded_at") LocalDateTime gradedAt
    ) {
    }
}
