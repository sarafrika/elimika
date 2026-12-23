package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "course_assessment_line_item_scores")
public class CourseAssessmentLineItemScore extends BaseEntity {

    @Column(name = "line_item_uuid")
    private UUID lineItemUuid;

    @Column(name = "enrollment_uuid")
    private UUID enrollmentUuid;

    @Column(name = "score")
    private BigDecimal score;

    @Column(name = "max_score")
    private BigDecimal maxScore;

    @Column(name = "percentage")
    private BigDecimal percentage;

    @Column(name = "comments")
    private String comments;

    @Column(name = "graded_at")
    private LocalDateTime gradedAt;

    @Column(name = "graded_by_uuid")
    private UUID gradedByUuid;

    @Column(name = "excused")
    private Boolean excused = Boolean.FALSE;

    /** A rating fell below a criterion minimum the task sets. */
    @Column(name = "criteria_gate_failed")
    private Boolean criteriaGateFailed = Boolean.FALSE;

    /** When the work was submitted, if the grade came from a submission. */
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    /** The work was submitted after the task's due date and the policy's late penalty came off. */
    @Column(name = "late")
    private Boolean late = Boolean.FALSE;

    @Column(name = "late_penalty_points")
    private BigDecimal latePenaltyPoints;
}
