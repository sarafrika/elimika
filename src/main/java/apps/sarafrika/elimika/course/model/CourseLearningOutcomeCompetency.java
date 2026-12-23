package apps.sarafrika.elimika.course.model;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A competency of a course: the skill evidence is collected for. Named by the creator, unique within
 * the course (ignoring case), serving one or more of the course's outcomes and evidenced by the rubrics
 * it links. The rubrics across a course's competencies are its master rubric.
 */
@Entity
@Table(name = "course_learning_outcome_competencies")
@Getter
@Setter
@NoArgsConstructor
public class CourseLearningOutcomeCompetency extends BaseEntity {

    @Column(name = "course_uuid")
    private UUID courseUuid;

    /** CMP-nn, given once per course and never reused. */
    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "level")
    private String level;

    /** The outcomes this competency contributes to, in order; at least one on every saved row. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "outcome_uuids")
    private List<UUID> outcomeUuids = new ArrayList<>();

    @Column(name = "skill_uuid")
    private UUID skillUuid;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "rubric_uuids")
    private List<UUID> rubricUuids = new ArrayList<>();

    @Column(name = "display_order")
    private Integer displayOrder;

    @Column(name = "attainment_threshold_percentage")
    private BigDecimal attainmentThresholdPercentage = new BigDecimal("70.00");

    @Column(name = "minimum_qualifying_tasks")
    private Integer minimumQualifyingTasks = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_aggregation")
    private CompetencyEvidenceAggregation evidenceAggregation = CompetencyEvidenceAggregation.WEIGHTED;

    @Column(name = "required_for_completion")
    private Boolean requiredForCompletion = Boolean.TRUE;

    @Column(name = "final_evidence_required")
    private Boolean finalEvidenceRequired = Boolean.FALSE;

    @Column(name = "wallet_eligible")
    private Boolean walletEligible = Boolean.TRUE;

    public CourseLearningOutcomeCompetency(UUID courseUuid, String code, String name, List<UUID> outcomeUuids,
                                           List<UUID> rubricUuids, Integer displayOrder) {
        this.courseUuid = courseUuid;
        this.code = code;
        this.name = name;
        this.outcomeUuids = new ArrayList<>(outcomeUuids);
        this.rubricUuids = new ArrayList<>(rubricUuids);
        this.displayOrder = displayOrder;
    }

    public boolean servesOutcome(UUID outcomeUuid) {
        return outcomeUuids != null && outcomeUuids.contains(outcomeUuid);
    }

    /**
     * A copy for another course. {@code outcomes} maps this course's outcome uuids to the target's; an
     * outcome with no counterpart is dropped from the copy.
     */
    public CourseLearningOutcomeCompetency copyTo(UUID targetCourseUuid, Map<UUID, UUID> outcomes) {
        List<UUID> targetOutcomes = outcomeUuids.stream().map(outcomes::get).filter(Objects::nonNull).toList();
        CourseLearningOutcomeCompetency copy = new CourseLearningOutcomeCompetency(targetCourseUuid, code, name,
                targetOutcomes, rubricUuids, displayOrder);
        copy.setDescription(description);
        copy.setLevel(level);
        copy.setSkillUuid(skillUuid);
        copy.setAttainmentThresholdPercentage(attainmentThresholdPercentage);
        copy.setMinimumQualifyingTasks(minimumQualifyingTasks);
        copy.setEvidenceAggregation(evidenceAggregation);
        copy.setRequiredForCompletion(requiredForCompletion);
        copy.setFinalEvidenceRequired(finalEvidenceRequired);
        copy.setWalletEligible(walletEligible);
        return copy;
    }
}
