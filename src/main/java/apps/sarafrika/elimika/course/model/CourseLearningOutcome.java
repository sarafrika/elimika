package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * What learners can do by the end of a course. The competencies it develops, each with the rubrics
 * that evidence it, are {@link CourseLearningOutcomeCompetency} rows. Assessment components may newly
 * attach only rubrics linked through one of them.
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

    @Column(name = "display_order")
    private Integer displayOrder;

    public CourseLearningOutcome(UUID courseUuid, String description, Integer displayOrder) {
        this.courseUuid = courseUuid;
        this.description = description;
        this.displayOrder = displayOrder;
    }

    public CourseLearningOutcome copyTo(UUID targetCourseUuid) {
        return new CourseLearningOutcome(targetCourseUuid, description, displayOrder);
    }
}
