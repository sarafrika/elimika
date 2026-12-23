package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.AttendanceMethod;
import apps.sarafrika.elimika.course.util.enums.CompetencyVerificationMode;
import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.util.enums.SelectedAttempt;
import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** A course's assessment policy: the gates and reassessment rules the gradebook enforces. */
@Entity
@Table(name = "course_assessment_policies")
@Getter
@Setter
@NoArgsConstructor
public class CourseAssessmentPolicy extends BaseEntity {

    @Column(name = "course_uuid")
    private UUID courseUuid;

    /** The attendance component's percentage must reach this to pass; null for no gate. */
    @Column(name = "minimum_attendance_percentage")
    private BigDecimal minimumAttendancePercentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "mandatory_task_failure")
    private MandatoryTaskFailure mandatoryTaskFailure = MandatoryTaskFailure.BLOCK_COMPLETION;

    /** Grade revisions allowed per task, the first included; null for no limit. */
    @Column(name = "max_attempts")
    private Integer maxAttempts;

    @Enumerated(EnumType.STRING)
    @Column(name = "selected_attempt")
    private SelectedAttempt selectedAttempt = SelectedAttempt.LATEST;

    /** A reassessment's percentage is capped here; 100 for no cap. */
    @Column(name = "reassessment_cap_percentage")
    private BigDecimal reassessmentCapPercentage = new BigDecimal("100.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "missing_required_task")
    private MissingWorkRule missingRequiredTask = MissingWorkRule.HOLD_INCOMPLETE;

    @Enumerated(EnumType.STRING)
    @Column(name = "optional_task_without_score")
    private OptionalWorkRule optionalTaskWithoutScore = OptionalWorkRule.LEAVE_OUT;

    /** A rating below a criterion minimum: hold the course result, or score that task zero. */
    @Enumerated(EnumType.STRING)
    @Column(name = "mandatory_criterion_failure")
    private MandatoryTaskFailure mandatoryCriterionFailure = MandatoryTaskFailure.BLOCK_COMPLETION;

    /** The final grade is rounded to this many decimal places (0 to 2). */
    @Column(name = "decimal_places")
    private Integer decimalPlaces = 2;

    /** Percentage points taken off a task submitted after its due date; 0 for none. */
    @Column(name = "late_penalty_points")
    private BigDecimal latePenaltyPoints = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_method")
    private AttendanceMethod attendanceMethod = AttendanceMethod.SESSIONS;

    /** Credit for a session the learner arrived late to, when no minutes are recorded. */
    @Column(name = "late_credit_percentage")
    private BigDecimal lateCreditPercentage = new BigDecimal("50.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "all_excused")
    private AllExcusedRule allExcused = AllExcusedRule.LEAVE_OUT;

    /** Moderators may exempt a learner from a task that is not a must-pass task. */
    @Column(name = "allow_exemption")
    private Boolean allowExemption = Boolean.TRUE;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_mode")
    private CompetencyVerificationMode verificationMode = CompetencyVerificationMode.AUTOMATIC;

    /** The date the policy applies from; null for at once. */
    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    /** A verified competency reaches the skills wallet only once the course is passed. */
    @Column(name = "wallet_requires_pass")
    private Boolean walletRequiresPass = Boolean.FALSE;

    @Column(name = "certificate_enabled")
    private Boolean certificateEnabled = Boolean.TRUE;

    @Column(name = "certificate_title")
    private String certificateTitle;

    /** Comes after the learner's name. */
    @Column(name = "certificate_statement")
    private String certificateStatement;

    @Column(name = "certificate_signatory_name")
    private String certificateSignatoryName;

    @Column(name = "certificate_signatory_role")
    private String certificateSignatoryRole;

    @Column(name = "certificate_lists_competencies")
    private Boolean certificateListsCompetencies = Boolean.TRUE;
}
