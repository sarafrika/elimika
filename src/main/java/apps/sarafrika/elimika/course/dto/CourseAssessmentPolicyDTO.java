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
import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.AttendanceMethod;
import apps.sarafrika.elimika.course.util.enums.CompetencyVerificationMode;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** A course's assessment policy, as read and replaced through {@code /courses/{uuid}/assessment-policy}. */
@Schema(name = "CourseAssessmentPolicy",
        description = "The pass mark, precision, the gates (attendance, must-pass tasks, criterion minimums), missing and late work, "
                + "attendance, the reassessment rules, verification, the effective date and the certificate wording")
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
        @Schema(description = "**[OPTIONAL]** Decimal places the final grade is rounded to: 0, 1 or 2 (default).", example = "2")
        @Min(value = 0, message = "Decimal places must be between 0 and 2")
        @Max(value = 2, message = "Decimal places must be between 0 and 2")
        @JsonProperty("decimal_places") Integer decimalPlaces,
        @Schema(description = "**[OPTIONAL]** Percentage points taken off a task submitted after its due date; 0 (default) for none.", example = "10")
        @DecimalMin(value = "0", message = "The late penalty must be between 0 and 100")
        @DecimalMax(value = "100", message = "The late penalty must be between 0 and 100")
        @JsonProperty("late_penalty_points") BigDecimal latePenaltyPoints,
        @Schema(description = "**[OPTIONAL]** How sessions turn into attendance: minutes (each session weighs its length) or sessions (default; every session alike).")
        @JsonProperty("attendance_method") AttendanceMethod attendanceMethod,
        @Schema(description = "**[OPTIONAL]** Credit for a session the learner arrived late to, when no minutes are recorded; 50 by default.", example = "50")
        @DecimalMin(value = "0", message = "The late credit must be between 0 and 100")
        @DecimalMax(value = "100", message = "The late credit must be between 0 and 100")
        @JsonProperty("late_credit_percentage") BigDecimal lateCreditPercentage,
        @Schema(description = "**[OPTIONAL]** A learner excused from every session: leave_out (default) attendance, or hold_incomplete the result.")
        @JsonProperty("all_excused") AllExcusedRule allExcused,
        @Schema(description = "**[OPTIONAL]** Moderators may exempt a learner from a task that is not a must-pass task; true by default.")
        @JsonProperty("allow_exemption") Boolean allowExemption,
        @Schema(description = "**[OPTIONAL]** How an attained competency becomes a verified one: automatic (default), manual or hybrid. Never changes a grade or an attainment.")
        @JsonProperty("verification_mode") CompetencyVerificationMode verificationMode,
        @Schema(description = "**[OPTIONAL]** The date the policy applies from; null for at once.")
        @JsonProperty("effective_from") LocalDate effectiveFrom,
        @Schema(description = "**[OPTIONAL]** A verified competency reaches the skills wallet only once the course is passed; false by default.")
        @JsonProperty("wallet_requires_pass") Boolean walletRequiresPass,
        @Schema(description = "**[OPTIONAL]** Whether a passing result earns a course certificate; true by default.")
        @JsonProperty("certificate_enabled") Boolean certificateEnabled,
        @Schema(description = "**[OPTIONAL]** The certificate's title; \"Certificate of completion\" when empty.", example = "Certificate of completion")
        @Size(max = 70, message = "The certificate title must be at most 70 characters")
        @JsonProperty("certificate_title") String certificateTitle,
        @Schema(description = "**[OPTIONAL]** The wording after the learner's name; \"has successfully completed the course\" when empty.")
        @Size(max = 160, message = "The certificate wording must be at most 160 characters")
        @JsonProperty("certificate_statement") String certificateStatement,
        @Schema(description = "**[OPTIONAL]** Who signs the certificate; empty to sign by hand.")
        @Size(max = 70, message = "The signatory name must be at most 70 characters")
        @JsonProperty("certificate_signatory_name") String certificateSignatoryName,
        @Schema(description = "**[OPTIONAL]** The signatory's role.", example = "Academic director")
        @Size(max = 70, message = "The signatory role must be at most 70 characters")
        @JsonProperty("certificate_signatory_role") String certificateSignatoryRole,
        @Schema(description = "**[OPTIONAL]** List the competencies the learner has shown on the certificate; true by default.")
        @JsonProperty("certificate_lists_competencies") Boolean certificateListsCompetencies,
        @Schema(description = "**[READ-ONLY]** Whether the course has saved a policy; false means the defaults apply.", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("saved") Boolean saved,
        @Schema(description = "**[READ-ONLY]**", accessMode = Schema.AccessMode.READ_ONLY)
        @JsonProperty("updated_date") LocalDateTime updatedDate
) {
}
