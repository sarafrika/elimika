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
 * One piece of competency evidence an assessment task produces: the learner's rating on one of the
 * task's rubric criteria, or, with no criterion, the task's own mark, counted for a competency with
 * an evidence weight. A task's rows are independent of its academic weight.
 */
@Entity
@Table(name = "course_assessment_line_item_evidence")
@Getter
@Setter
@NoArgsConstructor
public class CourseAssessmentLineItemEvidence extends BaseEntity {

    @Column(name = "line_item_uuid")
    private UUID lineItemUuid;

    @Column(name = "competency_uuid")
    private UUID competencyUuid;

    /** The criterion's rubric; null when the task's own mark is the evidence. */
    @Column(name = "rubric_uuid")
    private UUID rubricUuid;

    /** The criterion; null when the task's own mark is the evidence. */
    @Column(name = "criteria_uuid")
    private UUID criteriaUuid;

    /** Relative weight among the competency's evidence under weighted aggregation. Positive. */
    @Column(name = "evidence_weight")
    private BigDecimal evidenceWeight = BigDecimal.ONE;

    /** Evidence from a final assessment; a competency may require at least one such piece. */
    @Column(name = "counts_as_final")
    private Boolean countsAsFinal = Boolean.FALSE;

    @Column(name = "display_order")
    private Integer displayOrder;

    /** The competency cannot be attained unless this source reaches its minimum. */
    @Column(name = "required")
    private Boolean required = Boolean.FALSE;

    /** The percentage this source must reach to qualify; the competency threshold when null. */
    @Column(name = "minimum_percentage")
    private BigDecimal minimumPercentage;

    public CourseAssessmentLineItemEvidence(UUID lineItemUuid, UUID competencyUuid, UUID rubricUuid, UUID criteriaUuid,
                                            BigDecimal evidenceWeight, Boolean countsAsFinal, Integer displayOrder) {
        this.lineItemUuid = lineItemUuid;
        this.competencyUuid = competencyUuid;
        this.rubricUuid = rubricUuid;
        this.criteriaUuid = criteriaUuid;
        this.evidenceWeight = evidenceWeight;
        this.countsAsFinal = countsAsFinal;
        this.displayOrder = displayOrder;
    }

    public CourseAssessmentLineItemEvidence(UUID lineItemUuid, UUID competencyUuid, UUID rubricUuid, UUID criteriaUuid,
                                            BigDecimal evidenceWeight, Boolean countsAsFinal, Integer displayOrder,
                                            Boolean required, BigDecimal minimumPercentage) {
        this(lineItemUuid, competencyUuid, rubricUuid, criteriaUuid, evidenceWeight, countsAsFinal, displayOrder);
        this.required = required == null ? Boolean.FALSE : required;
        this.minimumPercentage = minimumPercentage;
    }

    public boolean isRequiredSource() {
        return Boolean.TRUE.equals(required);
    }

    public CourseAssessmentLineItemEvidence copyTo(UUID targetLineItemUuid, UUID targetCompetencyUuid) {
        return new CourseAssessmentLineItemEvidence(targetLineItemUuid, targetCompetencyUuid, rubricUuid, criteriaUuid,
                evidenceWeight, countsAsFinal, displayOrder, required, minimumPercentage);
    }
}
