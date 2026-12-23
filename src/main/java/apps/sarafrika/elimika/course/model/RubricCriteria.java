package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import apps.sarafrika.elimika.shared.utils.Filterable;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "rubric_criteria")
public class RubricCriteria extends BaseEntity {

    @Column(name = "rubric_uuid")
    @Filterable
    private UUID rubricUuid;

    @Column(name = "component_name")
    @Filterable
    private String componentName;

    @Column(name = "description")
    private String description;

    @Column(name = "display_order")
    @Filterable
    private Integer displayOrder;

    /** What a learner visibly does when they meet the criterion. */
    @Column(name = "observable_evidence")
    private String observableEvidence;

    /** The criterion's grading weight in the master rubric; a task may use its own. */
    @Column(name = "weight_percentage")
    private BigDecimal weightPercentage;

    /** The scoring level (by level order) a rating must reach, or null for no minimum. */
    @Column(name = "minimum_level_order")
    private Integer minimumLevelOrder;

}