package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoring;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRubricEvaluationRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringRepository;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rubric versions. A rubric is <em>locked</em> once work has been graded against it or a published
 * course marks against it: its criteria, scoring levels and matrix cells may no longer change, so
 * learners keep being graded against what the course promised. A change goes into a new version, a
 * fresh rubric row in the same family with the next version number; the old row points at it and
 * drops out of pickers. Courses re-point to the new version explicitly; recorded evaluations stay on
 * the version they were graded against.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class RubricVersions {

    private final AssessmentRubricRepository rubricRepository;
    private final RubricCriteriaRepository criteriaRepository;
    private final RubricScoringLevelRepository levelRepository;
    private final RubricScoringRepository scoringRepository;
    private final CourseAssessmentLineItemRubricEvaluationRepository evaluationRepository;

    /** Whether the rubric's structure is frozen. */
    @Transactional(readOnly = true)
    public boolean isLocked(UUID rubricUuid) {
        return evaluationRepository.existsByRubricUuid(rubricUuid) || rubricRepository.isUsedByPublishedCourse(rubricUuid);
    }

    /** Refuses a structural change to a locked rubric. */
    @Transactional(readOnly = true)
    public void requireEditable(UUID rubricUuid) {
        if (isLocked(rubricUuid)) {
            AssessmentRubric rubric = rubricRepository.findByUuid(rubricUuid).orElse(null);
            String name = rubric == null ? rubricUuid.toString() : "'" + rubric.getTitle() + "' v" + versionOf(rubric);
            throw new IllegalStateException("Rubric " + name + " is in use (graded work or a published course marks against it) "
                    + "and can no longer change; create a new version and upgrade the course to it");
        }
    }

    /**
     * Refuses adding to a rubric that learners have already been marked against. A published course that
     * merely links the rubric does not stop a criterion being added: nothing marked changes, and a task that
     * marks on every criterion shows the addition in the preview.
     */
    @Transactional(readOnly = true)
    public void requireNoGradedWork(UUID rubricUuid) {
        if (evaluationRepository.existsByRubricUuid(rubricUuid)) {
            AssessmentRubric rubric = rubricRepository.findByUuid(rubricUuid).orElse(null);
            String name = rubric == null ? rubricUuid.toString() : "'" + rubric.getTitle() + "' v" + versionOf(rubric);
            throw new IllegalStateException("Rubric " + name + " is in use (learners have been marked against it) and cannot gain "
                    + "a criterion; create a new version and upgrade the course to it");
        }
    }

    /** The latest version of the rubric's family, which may be the rubric itself. */
    @Transactional(readOnly = true)
    public AssessmentRubric latestOf(AssessmentRubric rubric) {
        UUID family = familyOf(rubric);
        return rubricRepository.findByFamilyUuidAndSupersededByUuidIsNull(family).orElse(rubric);
    }

    public static UUID familyOf(AssessmentRubric rubric) {
        return rubric.getFamilyUuid() == null ? rubric.getUuid() : rubric.getFamilyUuid();
    }

    public static int versionOf(AssessmentRubric rubric) {
        return rubric.getVersionNumber() == null ? 1 : rubric.getVersionNumber();
    }

    /**
     * Creates the next version of a rubric: the rubric row, its criteria, levels and cells copied as
     * new rows. Only the family's latest version can be continued.
     */
    public AssessmentRubric newVersion(UUID rubricUuid) {
        AssessmentRubric source = rubricRepository.findByUuid(rubricUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment rubric with ID " + rubricUuid + " not found"));
        if (source.getSupersededByUuid() != null) {
            throw new IllegalStateException("Rubric '" + source.getTitle() + "' v" + versionOf(source)
                    + " already has a newer version; continue from the latest one");
        }
        AssessmentRubric next = new AssessmentRubric();
        next.setTitle(source.getTitle());
        next.setDescription(source.getDescription());
        next.setRubricType(source.getRubricType());
        next.setCourseCreatorUuid(source.getCourseCreatorUuid());
        next.setIsPublic(source.getIsPublic());
        next.setStatus(source.getStatus());
        next.setIsActive(source.getIsActive());
        next.setTotalWeight(source.getTotalWeight());
        next.setWeightUnit(source.getWeightUnit());
        next.setUsesCustomLevels(source.getUsesCustomLevels());
        next.setMaxScore(source.getMaxScore());
        next.setMinPassingScore(source.getMinPassingScore());
        next.setFamilyUuid(familyOf(source));
        next.setVersionNumber(versionOf(source) + 1);
        next = rubricRepository.saveAndFlush(next);

        Map<UUID, UUID> criteria = new HashMap<>();
        for (RubricCriteria c : criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(source.getUuid())) {
            RubricCriteria copy = new RubricCriteria();
            copy.setRubricUuid(next.getUuid());
            copy.setComponentName(c.getComponentName());
            copy.setDescription(c.getDescription());
            copy.setDisplayOrder(c.getDisplayOrder());
            copy.setObservableEvidence(c.getObservableEvidence());
            copy.setWeightPercentage(c.getWeightPercentage());
            copy.setMinimumLevelOrder(c.getMinimumLevelOrder());
            criteria.put(c.getUuid(), criteriaRepository.save(copy).getUuid());
        }
        Map<UUID, UUID> levels = new HashMap<>();
        for (RubricScoringLevel l : levelRepository.findByRubricUuidOrderByLevelOrder(source.getUuid())) {
            RubricScoringLevel copy = new RubricScoringLevel();
            copy.setRubricUuid(next.getUuid());
            copy.setName(l.getName());
            copy.setDescription(l.getDescription());
            copy.setPoints(l.getPoints());
            copy.setLevelOrder(l.getLevelOrder());
            copy.setColorCode(l.getColorCode());
            copy.setIsPassing(l.getIsPassing());
            levels.put(l.getUuid(), levelRepository.save(copy).getUuid());
        }
        for (RubricScoring cell : scoringRepository.findByRubricUuid(source.getUuid())) {
            UUID criterion = criteria.get(cell.getCriteriaUuid());
            UUID level = levels.get(cell.getRubricScoringLevelUuid());
            if (criterion == null || level == null) {
                continue;
            }
            RubricScoring copy = new RubricScoring();
            copy.setCriteriaUuid(criterion);
            copy.setRubricScoringLevelUuid(level);
            copy.setDescription(cell.getDescription());
            scoringRepository.save(copy);
        }
        if (source.getFamilyUuid() == null) {
            source.setFamilyUuid(source.getUuid());
        }
        source.setSupersededByUuid(next.getUuid());
        rubricRepository.save(source);
        return next;
    }

    /**
     * Maps a version's criteria onto another version's by position, then by name: the identity a
     * course's task mappings carry across an upgrade.
     */
    @Transactional(readOnly = true)
    public Map<UUID, UUID> mapCriteria(UUID fromRubricUuid, UUID toRubricUuid) {
        var from = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(fromRubricUuid);
        var to = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(toRubricUuid);
        Map<String, UUID> toByName = new HashMap<>();
        for (RubricCriteria c : to) {
            toByName.putIfAbsent(key(c.getComponentName()), c.getUuid());
        }
        Map<UUID, UUID> mapping = new HashMap<>();
        for (int i = 0; i < from.size(); i++) {
            RubricCriteria source = from.get(i);
            UUID target = i < to.size() && key(to.get(i).getComponentName()).equals(key(source.getComponentName()))
                    ? to.get(i).getUuid()
                    : toByName.get(key(source.getComponentName()));
            if (target == null && i < to.size()) {
                target = to.get(i).getUuid();
            }
            if (target != null) {
                mapping.put(source.getUuid(), target);
            }
        }
        return mapping;
    }

    private static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
