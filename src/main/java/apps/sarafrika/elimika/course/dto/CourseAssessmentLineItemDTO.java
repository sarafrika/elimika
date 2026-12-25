package apps.sarafrika.elimika.course.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "CourseAssessmentLineItem",
        description = "Gradebook line item nested under a weighted course assessment component",
        example = """
        {
            "uuid": "li1a2n3e-4i5t-6e7m-8a9b-abcdefghijkl",
            "course_assessment_uuid": "c1a2s3s4-5e6s-7s8m-9e10-abcdefghijkl",
            "title": "Quiz 1",
            "description": "Foundational knowledge check",
            "item_type": "discussion",
            "quiz_uuid": "q1u2i3z4-5u6u-7i8d-9q10-abcdefghijkl",
            "max_score": 20.00,
            "weight_percentage": 25.00,
            "display_order": 1,
            "active": true,
            "due_at": "2024-04-20T09:00:00"
        }
        """
)
public record CourseAssessmentLineItemDTO(

        @JsonProperty(value = "uuid", access = JsonProperty.Access.READ_ONLY)
        @Schema(accessMode = Schema.AccessMode.READ_ONLY)
        UUID uuid,

        @JsonProperty("course_assessment_uuid")
        UUID courseAssessmentUuid,

        @JsonProperty("title")
        @NotBlank(message = "Line item title is required")
        @Size(max = 255, message = "Line item title must not exceed 255 characters")
        String title,

        @JsonProperty("description")
        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @JsonProperty("item_type")
        @NotNull(message = "Line item type is required")
        CourseAssessmentLineItemType itemType,

        @JsonProperty("assignment_uuid")
        UUID assignmentUuid,

        @JsonProperty("quiz_uuid")
        UUID quizUuid,

        @Schema(description = "**[DEPRECATED]** First of `rubric_uuids`. On write it is used only when `rubric_uuids` is absent, as a one-rubric list.")
        @JsonProperty("rubric_uuid")
        UUID rubricUuid,

        @JsonProperty("scheduled_instance_uuid")
        UUID scheduledInstanceUuid,

        @JsonProperty("max_score")
        @DecimalMin(value = "0.01", message = "Maximum score must be positive when provided")
        BigDecimal maxScore,

        @JsonProperty("weight_percentage")
        @DecimalMin(value = "0.01", message = "Line item weight must be positive when provided")
        @DecimalMax(value = "100.00", message = "Line item weight must not exceed 100")
        BigDecimal weightPercentage,

        @JsonProperty("display_order")
        Integer displayOrder,

        @JsonProperty("active")
        Boolean active,

        @JsonProperty("due_at")
        LocalDateTime dueAt,

        @JsonProperty(value = "created_date", access = JsonProperty.Access.READ_ONLY)
        LocalDateTime createdDate,

        @JsonProperty(value = "created_by", access = JsonProperty.Access.READ_ONLY)
        String createdBy,

        @JsonProperty(value = "updated_date", access = JsonProperty.Access.READ_ONLY)
        LocalDateTime updatedDate,

        @JsonProperty(value = "updated_by", access = JsonProperty.Access.READ_ONLY)
        String updatedBy,

        @Schema(description = "**[OPTIONAL]** Lesson this item grades, for a per-lesson component.")
        @JsonProperty("lesson_uuid")
        UUID lessonUuid,

        @Schema(description = "**[OPTIONAL]** Rubrics replacing the component's for this item, in marking order. "
                + "Empty or absent means the item uses the component's rubrics.")
        @JsonProperty("rubric_uuids")
        List<UUID> rubricUuids,
        @Schema(description = "**[OPTIONAL]** The criteria this task is marked on, picked from its rubrics, each with its "
                + "share of the task's mark (adding up to 100). Absent on write keeps the current selection; an empty "
                + "list clears it, so the task is marked on every criterion of its rubrics, equally.")
        @Valid
        @Size(max = 50, message = "A task can select at most 50 criteria")
        @JsonProperty("criteria")
        List<CourseAssessmentLineItemCriterionDTO> criteria,

        @Schema(description = "**[OPTIONAL]** The competency evidence this task produces: per row a competency and its "
                + "source, one of the task's rubric criteria or the task's own mark, with an evidence weight. "
                + "Omit to leave the mapping as it is; send [] to clear it.")
        @Valid
        @Size(max = 100, message = "A task can map at most 100 pieces of evidence")
        @JsonProperty("evidence")
        List<CourseAssessmentLineItemEvidenceDTO> evidence,

        @Schema(description = "**[OPTIONAL]** Percentage the learner must reach on this task; omitted falls back to the "
                + "course pass mark. Acted on only when `mandatory_pass` is true.", example = "60")
        @DecimalMin(value = "0", message = "A task pass mark must be between 0 and 100")
        @DecimalMax(value = "100", message = "A task pass mark must be between 0 and 100")
        @JsonProperty("pass_mark_percentage")
        BigDecimal passMarkPercentage,

        @Schema(description = "**[OPTIONAL]** Whether the learner must reach the pass mark on this task. What a failure "
                + "does (block the course result, or count as zero) is the course policy's `mandatory_task_failure`.")
        @JsonProperty("mandatory_pass")
        Boolean mandatoryPass,
        @Schema(description = "**[OPTIONAL]** Formative: practice only, no weight in the component and no part in the grade. False when omitted.")
        @JsonProperty("formative")
        Boolean formative,
        @Schema(description = "**[OPTIONAL]** Required to complete the course. True when omitted; an optional task with no score follows the optional-work rule.")
        @JsonProperty("required")
        Boolean required,
        @Schema(description = "**[OPTIONAL]** Counts as final-assessment evidence for every competency it feeds. False when omitted.")
        @JsonProperty("final_assessment")
        Boolean finalAssessment,
        @Schema(description = "**[OPTIONAL]** The learner may retake it. True when omitted; the component and the policy may still refuse.")
        @JsonProperty("allow_reassessment")
        Boolean allowReassessment,
        @Schema(description = "**[OPTIONAL]** Academic only: gives no competency evidence (evidence rows are refused). Needs a reason.")
        @JsonProperty("academic_only")
        Boolean academicOnly,
        @Size(max = 1000, message = "The academic-only reason must not exceed 1000 characters")
        @JsonProperty("academic_only_reason")
        String academicOnlyReason,
        @Schema(description = "**[OPTIONAL]** Cumulative: also assesses outcomes of earlier lessons. Needs a reason and the outcomes.")
        @JsonProperty("cumulative")
        Boolean cumulative,
        @Size(max = 1000, message = "The cumulative reason must not exceed 1000 characters")
        @JsonProperty("cumulative_reason")
        String cumulativeReason,
        @Schema(description = "**[OPTIONAL]** Outcomes of earlier lessons a cumulative task assesses.")
        @Size(max = 50, message = "A task can name at most 50 earlier outcomes")
        @JsonProperty("cumulative_outcome_uuids")
        List<UUID> cumulativeOutcomeUuids,
        @Schema(description = "**[OPTIONAL]** independent (the learner submits in their own time) or class (happens in a planned session). Independent when omitted.")
        @JsonProperty("delivery_context")
        TaskDeliveryContext deliveryContext,
        @Schema(description = "**[OPTIONAL]** Minutes the task is expected to take, 1 to 1440.")
        @Min(value = 1, message = "Expected minutes must be at least 1")
        @Max(value = 1440, message = "Expected minutes must be at most 1440")
        @JsonProperty("expected_minutes")
        Integer expectedMinutes,
        @Schema(description = "**[OPTIONAL]** Instructions for the learner (HTML).")
        @Size(max = 20000, message = "Instructions must be at most 20000 characters")
        @JsonProperty("instructions")
        String instructions,
        @Schema(description = "**[OPTIONAL]** How the work arrives: audio, video, file, observation or quiz.")
        @JsonProperty("submission_type")
        TaskSubmissionType submissionType,
        @Schema(description = "**[OPTIONAL]** Resources the learner needs.")
        @Size(max = 2000, message = "Resources must be at most 2000 characters")
        @JsonProperty("resources")
        String resources
) {

    /** The rubric list the caller asked for: {@code rubric_uuids}, else {@code rubric_uuid} as one rubric, else empty. */
    public List<UUID> requestedRubricUuids() {
        if (rubricUuids != null) {
            return rubricUuids;
        }
        return rubricUuid == null ? List.of() : List.of(rubricUuid);
    }

    @JsonProperty(value = "item_type_display", access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "Quiz line item")
    public String getItemTypeDisplay() {
        if (itemType == null) {
            return "Unspecified line item";
        }

        return switch (itemType) {
            case ASSIGNMENT -> "Assignment line item";
            case QUIZ -> "Quiz line item";
            case ATTENDANCE -> "Attendance line item";
            case PROJECT -> "Project line item";
            case DISCUSSION -> "Discussion line item";
            case EXAM -> "Exam line item";
            case PRACTICAL -> "Practical line item";
            case PERFORMANCE -> "Performance line item";
            case PARTICIPATION -> "Participation line item";
            case MANUAL -> "Manual line item";
        };
    }
}
