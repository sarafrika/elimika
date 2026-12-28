package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.shared.model.BaseEntity;
import apps.sarafrika.elimika.course.util.converter.ContentStatusConverter;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.shared.utils.Filterable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "lessons")
public class Lesson extends BaseEntity {

    // Lesson duration is defined when classes are scheduled; no time estimates are persisted here.
    @Column(name = "course_uuid")
    @Filterable
    private UUID courseUuid;

    @Column(name = "lesson_number")
    @Filterable
    private Integer lessonNumber;

    @Column(name = "title")
    @Filterable
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "learning_objectives")
    private String learningObjectives;

    @Column(name = "status")
    @Convert(converter = ContentStatusConverter.class)
    @Filterable
    private ContentStatus status;

    @Column(name = "active")
    @Filterable
    private Boolean active;

    /**
     * On a draft lesson, the live lesson this one will be promoted onto. NULL means the
     * edit adds this lesson. Promotion updates matched live lessons in place so their
     * uuids survive and learner progress rows stay valid.
     */
    @Column(name = "source_lesson_uuid")
    private UUID sourceLessonUuid;

    /** Competencies of the course this lesson teaches. Planned, not assessed: the lesson's tasks give the evidence. */
    @Column(name = "planned_competency_uuids", columnDefinition = "uuid[]")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.ARRAY)
    private java.util.List<UUID> plannedCompetencyUuids = new java.util.ArrayList<>();

    /** Outcomes this lesson teaches beyond those its planned competencies serve. */
    @Column(name = "planned_outcome_uuids", columnDefinition = "uuid[]")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.ARRAY)
    private java.util.List<UUID> plannedOutcomeUuids = new java.util.ArrayList<>();

    @Column(name = "outcome_rationale")
    private String outcomeRationale;

    /** The lesson is deliberately not assessed, so having no task is not a gap. */
    @Column(name = "assessment_exempt", nullable = false)
    private Boolean assessmentExempt = false;

    @Column(name = "exemption_reason")
    private String exemptionReason;
}
