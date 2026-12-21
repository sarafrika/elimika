package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseRubricUpgradeDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.CourseRubricAssociation;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseRubricAssociationRepository;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Re-points a course from one version of a rubric to the family's latest: the competencies, components
 * and line items that list it, the task criteria selections and competency evidence that name its
 * criteria (matched by position, then name; unmatched rows are dropped), and the course's rubric
 * associations. Evaluations already recorded keep the version they were graded against.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class CourseRubricUpgrade {

    private final AssessmentRubricRepository rubricRepository;
    private final RubricVersions rubricVersions;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository criterionRepository;
    private final CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    private final CourseRubricAssociationRepository associationRepository;
    private final LessonRepository lessonRepository;
    private final AssignmentRepository assignmentRepository;
    private final QuizRepository quizRepository;

    public CourseRubricUpgradeDTO upgrade(UUID courseUuid, UUID rubricUuid) {
        AssessmentRubric from = rubricRepository.findByUuid(rubricUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment rubric with ID " + rubricUuid + " not found"));
        AssessmentRubric to = rubricVersions.latestOf(from);
        if (to.getUuid().equals(from.getUuid())) {
            throw new IllegalStateException("Rubric '" + from.getTitle() + "' v" + RubricVersions.versionOf(from) + " is already the latest version");
        }
        Map<UUID, UUID> criteria = rubricVersions.mapCriteria(from.getUuid(), to.getUuid());

        int competencies = 0;
        List<UUID> outcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .map(CourseLearningOutcome::getUuid).toList();
        if (!outcomes.isEmpty()) {
            for (CourseLearningOutcomeCompetency competency : competencyRepository.findByOutcomeUuidInOrderByDisplayOrderAscIdAsc(outcomes)) {
                if (swap(competency.getRubricUuids(), from.getUuid(), to.getUuid())) {
                    competencyRepository.save(competency);
                    competencies++;
                }
            }
        }

        int components = 0;
        int lineItems = 0;
        int criteriaRows = 0;
        int evidenceRows = 0;
        int dropped = 0;
        for (CourseAssessment assessment : assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid)) {
            if (swap(assessment.getRubricUuids(), from.getUuid(), to.getUuid())) {
                assessmentRepository.save(assessment);
                components++;
            }
            for (CourseAssessmentLineItem item : lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())) {
                if (swap(item.getRubricUuids(), from.getUuid(), to.getUuid())) {
                    lineItemRepository.save(item);
                    lineItems++;
                }
                for (CourseAssessmentLineItemCriterion row : criterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid())) {
                    if (!from.getUuid().equals(row.getRubricUuid())) {
                        continue;
                    }
                    UUID target = criteria.get(row.getCriteriaUuid());
                    if (target == null) {
                        criterionRepository.delete(row);
                        dropped++;
                    } else {
                        row.setRubricUuid(to.getUuid());
                        row.setCriteriaUuid(target);
                        criterionRepository.save(row);
                        criteriaRows++;
                    }
                }
                for (CourseAssessmentLineItemEvidence row : evidenceRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid())) {
                    if (!from.getUuid().equals(row.getRubricUuid())) {
                        continue;
                    }
                    UUID target = criteria.get(row.getCriteriaUuid());
                    if (target == null) {
                        evidenceRepository.delete(row);
                        dropped++;
                    } else {
                        row.setRubricUuid(to.getUuid());
                        row.setCriteriaUuid(target);
                        evidenceRepository.save(row);
                        evidenceRows++;
                    }
                }
            }
        }
        int tasks = 0;
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid)) {
            for (Assignment assignment : assignmentRepository.findByLessonUuid(lesson.getUuid())) {
                if (from.getUuid().equals(assignment.getRubricUuid())) {
                    assignment.setRubricUuid(to.getUuid());
                    assignmentRepository.save(assignment);
                    tasks++;
                }
            }
            for (Quiz quiz : quizRepository.findByLessonUuid(lesson.getUuid())) {
                if (from.getUuid().equals(quiz.getRubricUuid())) {
                    quiz.setRubricUuid(to.getUuid());
                    quizRepository.save(quiz);
                    tasks++;
                }
            }
        }
        for (CourseRubricAssociation association : associationRepository.findByCourseUuid(courseUuid)) {
            if (from.getUuid().equals(association.getRubricUuid())) {
                association.setRubricUuid(to.getUuid());
                associationRepository.save(association);
            }
        }
        return new CourseRubricUpgradeDTO(courseUuid, from.getUuid(), RubricVersions.versionOf(from), to.getUuid(),
                RubricVersions.versionOf(to), competencies, components, lineItems, tasks, criteriaRows, evidenceRows, dropped);
    }

    /** Replaces one uuid in a list in place, keeping order and dropping a duplicate of the target. */
    private static boolean swap(List<UUID> uuids, UUID from, UUID to) {
        if (uuids == null || !uuids.contains(from)) {
            return false;
        }
        List<UUID> next = new ArrayList<>();
        for (UUID uuid : uuids) {
            UUID candidate = uuid.equals(from) ? to : uuid;
            if (!next.contains(candidate)) {
                next.add(candidate);
            }
        }
        uuids.clear();
        uuids.addAll(next);
        return true;
    }
}
