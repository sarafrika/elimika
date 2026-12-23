package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.LearningDomain;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * A course's learning outcomes and competencies, as two lists: each competency names the outcomes it
 * serves, so one competency can show several outcomes and one outcome can need several competencies.
 */
@Schema(name = "CourseLearningOutcomes",
        description = "A course's learning outcomes and the competencies that show them")
public record CourseLearningOutcomesDTO(
        @Schema(description = "The course the lists belong to (the draft course when a live course has a pending edit)")
        @JsonProperty("course_uuid") UUID courseUuid,
        @Schema(description = "The outcomes, in display order")
        @JsonProperty("outcomes") List<Outcome> outcomes,
        @Schema(description = "The competencies, in display order")
        @JsonProperty("competencies") List<Competency> competencies
) {
    @Schema(name = "CourseLearningOutcome", description = "One outcome: what a learner can do at the end of the course")
    public record Outcome(
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "CLO-nn, given once per course and never reused", example = "CLO-01")
            @JsonProperty("code") String code,
            @Schema(description = "What the learner will be able to do", example = "Play a steady eight-bar rhythm")
            @JsonProperty("description") String description,
            @Schema(description = "knowledge, practical_skill, integrated_skill or professional_behaviour; null when not set")
            @JsonProperty("learning_domain") LearningDomain learningDomain,
            @Schema(description = "Under what conditions the outcome is shown", example = "Unseen score, 60 seconds of preparation")
            @JsonProperty("conditions") String conditions,
            @Schema(description = "The measurable standard of good performance", example = "At least 17 of 20 pitches correct at first reading")
            @JsonProperty("performance_standard") String performanceStandard,
            @Schema(description = "The competencies that serve this outcome, in competency order")
            @JsonProperty("competency_uuids") List<UUID> competencyUuids,
            @JsonProperty("display_order") int displayOrder
    ) {
    }

    @Schema(name = "CourseCompetency", description = "One competency of the course, with its rules and the outcomes it serves")
    public record Competency(
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "CMP-nn, given once per course and never reused", example = "CMP-01")
            @JsonProperty("code") String code,
            @Schema(description = "The creator's name for it; unique within the course, ignoring case", example = "Pulse control")
            @JsonProperty("name") String name,
            @Schema(description = "What the capability is")
            @JsonProperty("description") String description,
            @Schema(description = "The level the course develops it at", example = "Foundation")
            @JsonProperty("level") String level,
            @Schema(description = "The outcomes it contributes to, in order; at least one")
            @JsonProperty("outcome_uuids") List<UUID> outcomeUuids,
            @Schema(description = "The rubrics that evidence it, in order")
            @JsonProperty("rubric_uuids") List<UUID> rubricUuids,
            @Schema(description = "Each linked rubric with its title and version standing")
            @JsonProperty("rubrics") List<Rubric> rubrics,
            @Schema(description = "Evidence score, in percent, at or above which the competency is attained")
            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
            @Schema(description = "Distinct tasks that must have graded evidence before it is decided")
            @JsonProperty("minimum_qualifying_tasks") Integer minimumQualifyingTasks,
            @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
            @Schema(description = "Whether a learner must attain it to complete the course")
            @JsonProperty("required_for_completion") Boolean requiredForCompletion,
            @Schema(description = "Whether at least one graded piece of evidence must come from a final assessment")
            @JsonProperty("final_evidence_required") Boolean finalEvidenceRequired,
            @Schema(description = "Whether an attained competency may go to the skills wallet")
            @JsonProperty("wallet_eligible") Boolean walletEligible,
            @JsonProperty("display_order") int displayOrder
    ) {
    }

    @Schema(name = "CourseCompetencyRubric", description = "A rubric a competency links, with its version standing")
    public record Rubric(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("title") String title,
            @Schema(description = "1 for the first version, counting up within the rubric's family")
            @JsonProperty("version_number") Integer versionNumber,
            @Schema(description = "The family's latest version when this is not it; null when it is")
            @JsonProperty("latest_version_uuid") UUID latestVersionUuid
    ) {
    }
}
