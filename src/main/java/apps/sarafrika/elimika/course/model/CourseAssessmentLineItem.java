package apps.sarafrika.elimika.course.model;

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
