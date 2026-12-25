package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** An assessment task as the builder's Tasks step lists it: the line item with its lesson, component, instrument and coverage. */
@Schema(name = "CourseTask", description = "An assessment task: a gradebook line item under a lesson, with what the learner does and what it tracks")
public record CourseTaskDTO(
        @JsonProperty("line_item_uuid") UUID lineItemUuid,
        @Schema(description = "AT-nn, from the task's place in the course")
        @JsonProperty("code") String code,
        @JsonProperty("title") String title,
        @JsonProperty("lesson_uuid") UUID lessonUuid,
        @JsonProperty("lesson_number") Integer lessonNumber,
        @JsonProperty("lesson_title") String lessonTitle,
        @JsonProperty("component_uuid") UUID componentUuid,
        @JsonProperty("component_title") String componentTitle,
        @JsonProperty("component_weight_percentage") BigDecimal componentWeightPercentage,
        @JsonProperty("item_type") CourseAssessmentLineItemType itemType,
        @Schema(description = "quiz or rubric: how the task is marked")
        @JsonProperty("kind") String kind,
        @JsonProperty("submission_type") TaskSubmissionType submissionType,
        @JsonProperty("instructions") String instructions,
        @JsonProperty("resources") String resources,
        @JsonProperty("due_at") LocalDateTime dueAt,
        @JsonProperty("expected_minutes") Integer expectedMinutes,
        @JsonProperty("delivery_context") TaskDeliveryContext deliveryContext,
        @JsonProperty("max_score") BigDecimal maxScore,
        @JsonProperty("weight_percentage") BigDecimal weightPercentage,
        @Schema(description = "Share of the course score: component weight × task share within it; 0 for a formative task")
        @JsonProperty("course_contribution_percentage") BigDecimal courseContributionPercentage,
        @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
        @JsonProperty("mandatory_pass") boolean mandatoryPass,
        @JsonProperty("formative") boolean formative,
        @JsonProperty("required") boolean required,
        @JsonProperty("final_assessment") boolean finalAssessment,
        @JsonProperty("allow_reassessment") boolean allowReassessment,
        @JsonProperty("academic_only") boolean academicOnly,
        @JsonProperty("academic_only_reason") String academicOnlyReason,
        @JsonProperty("cumulative") boolean cumulative,
        @JsonProperty("cumulative_reason") String cumulativeReason,
        @JsonProperty("cumulative_outcome_uuids") List<UUID> cumulativeOutcomeUuids,
        @Schema(description = "The instrument in one line: the rubric and how many of its criteria, the quiz, or nothing yet")
        @JsonProperty("instrument") String instrument,
        @JsonProperty("rubric_uuids") List<UUID> rubricUuids,
        @JsonProperty("criteria_count") int criteriaCount,
        @JsonProperty("evidence_links") int evidenceLinks,
        @Schema(description = "Codes of the outcomes the task tracks, through its competencies")
        @JsonProperty("outcome_codes") List<String> outcomeCodes,
        @Schema(description = "Codes of the competencies the task gives evidence for, through its criteria links and evidence rows")
        @JsonProperty("competency_codes") List<String> competencyCodes,
        @JsonProperty("assignment_uuid") UUID assignmentUuid,
        @JsonProperty("quiz_uuid") UUID quizUuid,
        @Schema(description = "Problems the preview reports on this task")
        @JsonProperty("issues") List<String> issues,
        @JsonProperty("display_order") Integer displayOrder
) {
}
