package apps.sarafrika.elimika.course.model;

import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import apps.sarafrika.elimika.course.util.converter.CourseAssessmentLineItemTypeConverter;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "course_assessment_line_items")
public class CourseAssessmentLineItem extends BaseEntity {

    @Column(name = "course_assessment_uuid")
    private UUID courseAssessmentUuid;

    @Column(name = "title")
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "lesson_uuid")
    private UUID lessonUuid;

    @Column(name = "item_type")
    @Convert(converter = CourseAssessmentLineItemTypeConverter.class)
    private CourseAssessmentLineItemType itemType;

    @Column(name = "assignment_uuid")
    private UUID assignmentUuid;

    @Column(name = "quiz_uuid")
    private UUID quizUuid;

    /** Rubrics replacing the component's for this item, in marking order; empty inherits the component's. Never null. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "rubric_uuids")
    private List<UUID> rubricUuids = new ArrayList<>();

    @Column(name = "scheduled_instance_uuid")
    private UUID scheduledInstanceUuid;

    @Column(name = "max_score")
    private BigDecimal maxScore;

    @Column(name = "weight_percentage")
    private BigDecimal weightPercentage;

    @Column(name = "display_order")
    private Integer displayOrder;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "due_at")
    private LocalDateTime dueAt;

    /** Percentage the learner must reach on this task; null falls back to the course pass mark. */
    @Column(name = "pass_mark_percentage")
    private BigDecimal passMarkPercentage;

    /** A must-pass task below its pass mark blocks the course result, or counts as zero, per the policy. */
    @Column(name = "mandatory_pass")
    private Boolean mandatoryPass = Boolean.FALSE;

    /** Practice only: no weight in the component and no part in the grade. */
    @Column(name = "formative")
    private Boolean formative = Boolean.FALSE;

    /** Required to complete the course; an optional task with no score follows the optional-work rule. */
    @Column(name = "required")
    private Boolean required = Boolean.TRUE;

    /** Every piece of competency evidence the task gives counts as final-assessment evidence. */
    @Column(name = "final_assessment")
    private Boolean finalAssessment = Boolean.FALSE;

    @Column(name = "allow_reassessment")
    private Boolean allowReassessment = Boolean.TRUE;

    /** Counts for the grade only; the task may carry no competency evidence. */
    @Column(name = "academic_only")
    private Boolean academicOnly = Boolean.FALSE;

    @Column(name = "academic_only_reason")
    private String academicOnlyReason;

    /** Also assesses outcomes of earlier lessons. */
    @Column(name = "cumulative")
    private Boolean cumulative = Boolean.FALSE;

    @Column(name = "cumulative_reason")
    private String cumulativeReason;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "cumulative_outcome_uuids")
    private List<UUID> cumulativeOutcomeUuids = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_context")
    private TaskDeliveryContext deliveryContext = TaskDeliveryContext.INDEPENDENT;

    @Column(name = "expected_minutes")
    private Integer expectedMinutes;

    /** Instructions for the learner (HTML). */
    @Column(name = "instructions")
    private String instructions;

    /** How the work arrives; decides whether a backing assignment holds it. */
    @Enumerated(EnumType.STRING)
    @Column(name = "submission_type")
    private TaskSubmissionType submissionType;

    @Column(name = "resources")
    private String resources;

    public boolean isFormativeTask() {
        return Boolean.TRUE.equals(formative);
    }

    public boolean isRequiredTask() {
        return !Boolean.FALSE.equals(required);
    }

    /**
     * On a draft line item, the live line item it will be promoted onto. NULL means the edit
     * adds it. Preserves live uuids so line-item scores and rubric evaluations stay valid.
     */
    @Column(name = "source_line_item_uuid")
    private UUID sourceLineItemUuid;

    public void setRubricUuids(List<UUID> rubricUuids) {
        this.rubricUuids = rubricUuids == null ? new ArrayList<>() : new ArrayList<>(rubricUuids);
    }
}
