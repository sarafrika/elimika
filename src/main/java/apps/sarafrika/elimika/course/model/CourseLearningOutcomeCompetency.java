package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One competency a learning outcome develops, named by the course creator, and, in marking order,
 * the rubrics that evidence it. Every rubric linked this way across a course's outcomes makes up the
 * course's master rubric, the only rubrics its assessment components may newly attach.
 */
@Entity
@Table(name = "course_learning_outcome_competencies")
@Getter
@Setter
@NoArgsConstructor
public class CourseLearningOutcomeCompetency extends BaseEntity {

    @Column(name = "outcome_uuid")
    private UUID outcomeUuid;

    /** The creator's own name for the competency; unique within the outcome, case-insensitively. */
    @Column(name = "name")
    private String name;

    /** Optional link to the platform taxonomy, reserved for admins. Never written by creators. */
    @Column(name = "skill_uuid")
    private UUID skillUuid;

    /** In the order the creator listed them. Never null. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "rubric_uuids")
    private List<UUID> rubricUuids = new ArrayList<>();

    @Column(name = "display_order")
    private Integer displayOrder;

    public CourseLearningOutcomeCompetency(UUID outcomeUuid, String name, List<UUID> rubricUuids, Integer displayOrder) {
        this.outcomeUuid = outcomeUuid;
        this.name = name;
        this.rubricUuids = new ArrayList<>(rubricUuids);
        this.displayOrder = displayOrder;
    }

    public CourseLearningOutcomeCompetency copyTo(UUID targetOutcomeUuid) {
        CourseLearningOutcomeCompetency copy = new CourseLearningOutcomeCompetency(targetOutcomeUuid, name, rubricUuids, displayOrder);
        copy.setSkillUuid(skillUuid);
        return copy;
    }
}
