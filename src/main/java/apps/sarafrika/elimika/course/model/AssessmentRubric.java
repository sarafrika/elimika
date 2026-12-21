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
@Table(name = "assessment_rubrics")
public class AssessmentRubric extends BaseEntity {

    @Column(name = "title")
    @Filterable
    private String title;

    @Column(name = "description")
    @Filterable
    private String description;


    @Column(name = "rubric_type")
    @Filterable
    private String rubricType;

    @Column(name = "course_creator_uuid")
    @Filterable
    private UUID courseCreatorUuid;

    @Column(name = "is_public")
    @Filterable
    private Boolean isPublic;

    @Column(name = "status")
    @Convert(converter = ContentStatusConverter.class)
    @Filterable
    private ContentStatus status;

    @Column(name = "is_active")
    @Filterable
    private Boolean isActive;

    @Column(name = "total_weight", precision = 5, scale = 2)
    private java.math.BigDecimal totalWeight;

    @Column(name = "weight_unit", length = 20)
    private String weightUnit;


    @Column(name = "uses_custom_levels")
    private Boolean usesCustomLevels;

    @Column(name = "max_score", precision = 5, scale = 2)
    private java.math.BigDecimal maxScore;

    @Column(name = "min_passing_score", precision = 5, scale = 2)
    private java.math.BigDecimal minPassingScore;

    /** Shared by every version of the rubric; version 1 has it equal to its own uuid. */
    @Column(name = "family_uuid")
    private UUID familyUuid;

    /** 1 for the first version, then counting up within the family. */
    @Column(name = "version_number")
    private Integer versionNumber = 1;

    /** The next version, once one was created; null on the latest version. */
    @Column(name = "superseded_by_uuid")
    private UUID supersededByUuid;
}
