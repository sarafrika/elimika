package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.course.util.enums.LearningDomain;
import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * One learning outcome of a course: what a learner can do at the end, under what conditions and to
 * what standard. Its competencies are the course's {@link CourseLearningOutcomeCompetency} rows that
 * list it in {@code outcome_uuids}.
 */
@Entity
@Table(name = "course_learning_outcomes")
@Getter
@Setter
@NoArgsConstructor
public class CourseLearningOutcome extends BaseEntity {

    @Column(name = "course_uuid")
    private UUID courseUuid;

    /** CLO-nn, given once per course and never reused. */
    @Column(name = "code")
    private String code;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "learning_domain")
    private LearningDomain learningDomain;

    @Column(name = "conditions")
    private String conditions;

    @Column(name = "performance_standard")
    private String performanceStandard;

    @Column(name = "display_order")
    private Integer displayOrder;

    public CourseLearningOutcome(UUID courseUuid, String code, String description, Integer displayOrder) {
        this.courseUuid = courseUuid;
        this.code = code;
        this.description = description;
        this.displayOrder = displayOrder;
    }

    public CourseLearningOutcome copyTo(UUID targetCourseUuid) {
        CourseLearningOutcome copy = new CourseLearningOutcome(targetCourseUuid, code, description, displayOrder);
        copy.setLearningDomain(learningDomain);
        copy.setConditions(conditions);
        copy.setPerformanceStandard(performanceStandard);
        return copy;
    }
}
