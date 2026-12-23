package apps.sarafrika.elimika.course.model;

import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.converter.CourseAssessmentAggregationStrategyConverter;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.shared.model.BaseEntity;
import apps.sarafrika.elimika.shared.utils.Filterable;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "course_assessments")
public class CourseAssessment extends BaseEntity {

    @Column(name = "course_uuid")
    @Filterable
    private UUID courseUuid;

    @Column(name = "assessment_type")
    @Filterable
    private String assessmentType;

    @Column(name = "title")
    @Filterable
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "weight_percentage")
    private BigDecimal weightPercentage;

    @Column(name = "aggregation_strategy")
    @Convert(converter = CourseAssessmentAggregationStrategyConverter.class)
    private CourseAssessmentAggregationStrategy aggregationStrategy;

    /** Rubrics every piece of work in this component is marked against, in marking order. Never null. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "rubric_uuids")
    private List<UUID> rubricUuids = new ArrayList<>();

    @Column(name = "sync_class_attendance")
    private Boolean syncClassAttendance;

    @Column(name = "is_required")
    @Filterable
    private Boolean isRequired;

    // NOT NULL in the schema with a DB default. Hibernate emits every mapped column on insert, so a
    // null here would be sent explicitly and defeat that default — initialise it on the Java side.
    @Column(name = "per_lesson")
    private Boolean perLesson = Boolean.FALSE;

    @Column(name = "active", nullable = false)
    @Filterable
    private Boolean active = Boolean.TRUE;

    /** The component's own pass mark; the course's when null. */
    @Column(name = "pass_mark_percentage")
    private BigDecimal passMarkPercentage;

    /** The component must reach its pass mark or the course result is a mandatory fail. */
    @Column(name = "must_pass")
    private Boolean mustPass = Boolean.FALSE;

    @Column(name = "allow_reassessment")
    private Boolean allowReassessment = Boolean.TRUE;

    @Enumerated(EnumType.STRING)
    @Column(name = "missing_work")
    private MissingWorkRule missingWork = MissingWorkRule.INHERIT;

    @Enumerated(EnumType.STRING)
    @Column(name = "optional_work")
    private OptionalWorkRule optionalWork = OptionalWorkRule.INHERIT;

    @Column(name = "can_be_exempted")
    private Boolean canBeExempted = Boolean.TRUE;

    /**
     * On a draft assessment, the live assessment it will be promoted onto. NULL means the
     * edit adds it. Preserves live assessment uuids so assessment scores stay valid.
     */
    @Column(name = "source_assessment_uuid")
    private UUID sourceAssessmentUuid;

    public void setRubricUuids(List<UUID> rubricUuids) {
        this.rubricUuids = rubricUuids == null ? new ArrayList<>() : new ArrayList<>(rubricUuids);
    }
}
