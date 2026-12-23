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
 * A criterion's default evidence link: the competency the criterion gives evidence for, with the
 * weight, required flag and source minimum a task starts with when it picks the criterion.
 */
@Entity
@Table(name = "rubric_criteria_competency_links")
@Getter
@Setter
@NoArgsConstructor
public class RubricCriterionCompetencyLink extends BaseEntity {

    @Column(name = "criteria_uuid")
    private UUID criteriaUuid;

    @Column(name = "competency_uuid")
    private UUID competencyUuid;

    @Column(name = "evidence_weight")
    private BigDecimal evidenceWeight = BigDecimal.ONE;

    @Column(name = "required")
    private Boolean required = Boolean.FALSE;

    /** The percentage the source must reach; the competency threshold when null. */
    @Column(name = "minimum_percentage")
    private BigDecimal minimumPercentage;

    @Column(name = "display_order")
    private Integer displayOrder;

    public RubricCriterionCompetencyLink(UUID criteriaUuid, UUID competencyUuid, BigDecimal evidenceWeight,
                                         Boolean required, BigDecimal minimumPercentage, Integer displayOrder) {
        this.criteriaUuid = criteriaUuid;
        this.competencyUuid = competencyUuid;
        this.evidenceWeight = evidenceWeight;
        this.required = required;
        this.minimumPercentage = minimumPercentage;
        this.displayOrder = displayOrder;
    }

    public RubricCriterionCompetencyLink copyTo(UUID targetCriteriaUuid, UUID targetCompetencyUuid) {
        return new RubricCriterionCompetencyLink(targetCriteriaUuid, targetCompetencyUuid, evidenceWeight, required,
                minimumPercentage, displayOrder);
    }
}
