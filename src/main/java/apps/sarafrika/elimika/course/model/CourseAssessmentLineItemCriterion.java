package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * One criterion an assessment task is marked on, with its weight within the task. A task's rows are
 * its selection from the master rubric; a task without rows is marked on every criterion of its
 * rubrics, equally weighted.
 */
@Entity
@Table(name = "course_assessment_line_item_criteria")
@Getter
@Setter
@NoArgsConstructor
public class CourseAssessmentLineItemCriterion extends BaseEntity {

    @Column(name = "line_item_uuid")
    private UUID lineItemUuid;

    @Column(name = "rubric_uuid")
    private UUID rubricUuid;

    @Column(name = "criteria_uuid")
    private UUID criteriaUuid;

    /** Share of the task, in percent; a task's rows add up to 100. */
    @Column(name = "weight_percentage")
    private BigDecimal weightPercentage;

    @Column(name = "display_order")
    private Integer displayOrder;

    /** The scoring level (by level order) the rating must reach on this task, or null for no minimum. */
    @Column(name = "minimum_level_order")
    private Integer minimumLevelOrder;

    public CourseAssessmentLineItemCriterion(UUID lineItemUuid, UUID rubricUuid, UUID criteriaUuid,
                                             BigDecimal weightPercentage, Integer displayOrder) {
        this.lineItemUuid = lineItemUuid;
        this.rubricUuid = rubricUuid;
        this.criteriaUuid = criteriaUuid;
        this.weightPercentage = weightPercentage;
        this.displayOrder = displayOrder;
    }

    public CourseAssessmentLineItemCriterion(UUID lineItemUuid, UUID rubricUuid, UUID criteriaUuid,
                                             BigDecimal weightPercentage, Integer displayOrder, Integer minimumLevelOrder) {
        this(lineItemUuid, rubricUuid, criteriaUuid, weightPercentage, displayOrder);
        this.minimumLevelOrder = minimumLevelOrder;
    }

    public CourseAssessmentLineItemCriterion copyTo(UUID targetLineItemUuid) {
        return new CourseAssessmentLineItemCriterion(targetLineItemUuid, rubricUuid, criteriaUuid, weightPercentage, displayOrder,
                minimumLevelOrder);
    }
}
