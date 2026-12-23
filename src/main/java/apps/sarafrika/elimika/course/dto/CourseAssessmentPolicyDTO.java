package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.util.enums.SelectedAttempt;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** A course's assessment policy, as read and replaced through {@code /courses/{uuid}/assessment-policy}. */
@Schema(name = "CourseAssessmentPolicy",
        description = "The pass mark, the gates (attendance, must-pass tasks) and the reassessment rules the gradebook enforces")
public record CourseAssessmentPolicyDTO(
        @Schema(description = "**[READ-ONLY]**", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("course_uuid") UUID courseUuid,
        @Schema(description = "Final grade, in percent, at or above which the course is passed; null means any graded result passes.", example = "70")
        @DecimalMin(value = "0", message = "The pass mark must be between 0 and 100")
        @DecimalMax(value = "100", message = "The pass mark must be between 0 and 100")
        @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
        @Schema(description = "The attendance component's percentage must reach this to pass; null for no attendance gate.", example = "75")
        @DecimalMin(value = "0", message = "The attendance minimum must be between 0 and 100")
        @DecimalMax(value = "100", message = "The attendance minimum must be between 0 and 100")
        @JsonProperty("minimum_attendance_percentage") BigDecimal minimumAttendancePercentage,
        @Schema(description = "What a must-pass task below its pass mark does: block_completion (default) or zero_task.")
        @JsonProperty("mandatory_task_failure") MandatoryTaskFailure mandatoryTaskFailure,
        @Schema(description = "Grade revisions allowed per task, the first included; null for no limit. A regrade counts as a reassessment.", example = "2")
        @Min(value = 1, message = "A task allows at least one attempt")
        @Max(value = 20, message = "A task allows at most 20 attempts")
        @JsonProperty("max_attempts") Integer maxAttempts,
        @Schema(description = "Which attempt stands: latest (default) or best.")
        @JsonProperty("selected_attempt") SelectedAttempt selectedAttempt,
        @Schema(description = "A reassessment's percentage is capped here; 100 (default) for no cap.", example = "100")
        @DecimalMin(value = "0", message = "The reassessment cap must be between 0 and 100")
        @DecimalMax(value = "100", message = "The reassessment cap must be between 0 and 100")
        @JsonProperty("reassessment_cap_percentage") BigDecimal reassessmentCapPercentage,
        @Schema(description = "**[OPTIONAL]** A required task with no score: hold_incomplete (default) holds the result, score_zero counts it as zero unless it is a must-pass task.")
        @JsonProperty("missing_required_task") MissingWorkRule missingRequiredTask,
        @Schema(description = "**[OPTIONAL]** An optional task with no score: leave_out (default) of the total, or score_zero.")
        @JsonProperty("optional_task_without_score") OptionalWorkRule optionalTaskWithoutScore,
        @Schema(description = "**[OPTIONAL]** A rating below a criterion minimum a task sets: block_completion (default) holds the course result, zero_task scores that task zero unless the task is a must-pass task.")
        @JsonProperty("mandatory_criterion_failure") MandatoryTaskFailure mandatoryCriterionFailure,
        @Schema(description = "**[READ-ONLY]** Whether the course has saved a policy; false means the defaults apply.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("saved") Boolean saved,
        @Schema(description = "**[READ-ONLY]**", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("updated_date") LocalDateTime updatedDate
) {
}
