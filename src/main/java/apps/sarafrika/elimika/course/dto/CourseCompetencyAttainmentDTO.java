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
        @JsonProperty("outcome_uuid") UUID outcomeUuid,
        @JsonProperty("outcome_description") String outcomeDescription,
        @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
        @JsonProperty("minimum_qualifying_tasks") Integer minimumQualifyingTasks,
        @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
        @JsonProperty("required_for_completion") Boolean requiredForCompletion,
        @JsonProperty("final_evidence_required") Boolean finalEvidenceRequired,
        @JsonProperty("wallet_eligible") Boolean walletEligible,
        @Schema(description = "The aggregated evidence score, in percent; null until any evidence is graded.")
        @JsonProperty("score_percentage") BigDecimal scorePercentage,
        @Schema(description = "Distinct tasks with graded evidence for the competency.")
        @JsonProperty("qualifying_tasks") int qualifyingTasks,
        @JsonProperty("final_evidence_present") boolean finalEvidencePresent,
        @JsonProperty("status") CompetencyAttainmentStatus status,
        @JsonProperty("evidence") List<Evidence> evidence
) {
    @Schema(name = "CourseCompetencyAttainmentEvidence")
    public record Evidence(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("line_item_title") String lineItemTitle,
            @JsonProperty("rubric_uuid") UUID rubricUuid,
            @JsonProperty("criteria_uuid") UUID criteriaUuid,
            @JsonProperty("criteria_name") String criteriaName,
            @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
            @JsonProperty("counts_as_final") Boolean countsAsFinal,
            @Schema(description = "The learner's result on this evidence, in percent; null until graded.")
            @JsonProperty("percentage") BigDecimal percentage,
            @JsonProperty("graded_at") LocalDateTime gradedAt
    ) {
    }
}
