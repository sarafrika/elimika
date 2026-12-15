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
 * What learners can do by the end of a course, the competency (a taxonomy skill) it develops, and the
 * rubrics that evidence it. Assessment components may newly attach only rubrics linked here.
 */
@Entity
@Table(name = "course_learning_outcomes")
@Getter
@Setter
@NoArgsConstructor
public class CourseLearningOutcome extends BaseEntity {

    @Column(name = "course_uuid")
    private UUID courseUuid;

    @Column(name = "description")
    private String description;

    /** Required on write; null only on outcomes backfilled from the old objectives text. */
    @Column(name = "skill_uuid")
    private UUID skillUuid;

    /** In the order the creator listed them. Never null. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "rubric_uuids")
    private List<UUID> rubricUuids = new ArrayList<>();

    @Column(name = "display_order")
    private Integer displayOrder;

    public CourseLearningOutcome(UUID courseUuid, String description, UUID skillUuid, List<UUID> rubricUuids,
                                 Integer displayOrder) {
        this.courseUuid = courseUuid;
        this.description = description;
        this.skillUuid = skillUuid;
        this.rubricUuids = new ArrayList<>(rubricUuids);
        this.displayOrder = displayOrder;
    }

    public CourseLearningOutcome copyTo(UUID targetCourseUuid) {
        return new CourseLearningOutcome(targetCourseUuid, description, skillUuid, rubricUuids, displayOrder);
    }
}
