package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** What the builder sends to create or change a task. On an update, an omitted field keeps its value. */
@Schema(name = "CourseTaskRequest",
        description = "A task's details: what the learner does, where it happens and how it counts. Criteria and evidence are set through the line item.")
public record CourseTaskRequest(
        @Size(max = 255, message = "The title must be at most 255 characters")
        @JsonProperty("title") String title,
        @Schema(description = "The lesson the task belongs to; required when creating.")
        @JsonProperty("lesson_uuid") UUID lessonUuid,
        @Schema(description = "The component the task counts under; required when creating. Changing it moves the task.")
        @JsonProperty("course_assessment_uuid") UUID courseAssessmentUuid,
        @Schema(description = "audio, video, file (an assignment holds the submission), observation (the instructor marks what they saw) or quiz. File when omitted on create.")
        @JsonProperty("submission_type") TaskSubmissionType submissionType,
        @Size(max = 20000, message = "Instructions must be at most 20000 characters")
        @JsonProperty("instructions") String instructions,
        @Size(max = 2000, message = "Resources must be at most 2000 characters")
        @JsonProperty("resources") String resources,
        @JsonProperty("due_at") LocalDateTime dueAt,
        @Min(value = 1, message = "Expected minutes must be at least 1")
        @Max(value = 1440, message = "Expected minutes must be at most 1440")
        @JsonProperty("expected_minutes") Integer expectedMinutes,
        @JsonProperty("delivery_context") TaskDeliveryContext deliveryContext,
        @DecimalMin(value = "0.01", message = "The maximum score must be positive")
        @JsonProperty("max_score") BigDecimal maxScore,
        @DecimalMin(value = "0", message = "The weight must be between 0 and 100")
        @DecimalMax(value = "100", message = "The weight must be between 0 and 100")
        @JsonProperty("weight_percentage") BigDecimal weightPercentage,
        @DecimalMin(value = "0", message = "The pass mark must be between 0 and 100")
        @DecimalMax(value = "100", message = "The pass mark must be between 0 and 100")
        @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
        @JsonProperty("mandatory_pass") Boolean mandatoryPass,
        @JsonProperty("formative") Boolean formative,
        @JsonProperty("required") Boolean required,
        @JsonProperty("final_assessment") Boolean finalAssessment,
        @JsonProperty("allow_reassessment") Boolean allowReassessment,
        @JsonProperty("academic_only") Boolean academicOnly,
        @Size(max = 2000) @JsonProperty("academic_only_reason") String academicOnlyReason,
        @JsonProperty("cumulative") Boolean cumulative,
        @Size(max = 2000) @JsonProperty("cumulative_reason") String cumulativeReason,
        @Size(max = 50) @JsonProperty("cumulative_outcome_uuids") List<UUID> cumulativeOutcomeUuids,
        @Schema(description = "The quiz a quiz task is marked with; one of the lesson's quizzes.")
        @JsonProperty("quiz_uuid") UUID quizUuid
) {
}
