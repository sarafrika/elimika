package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The rubrics a line item is marked against: its own list when it has one, else its component's.
 * Every piece of work is marked against all of them, and the item counts as graded only once each
 * one has a completed evaluation.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EffectiveRubrics {

    public static List<UUID> of(CourseAssessment assessment, CourseAssessmentLineItem lineItem) {
        if (lineItem != null && !lineItem.getRubricUuids().isEmpty()) {
            return List.copyOf(lineItem.getRubricUuids());
        }
        return assessment == null ? List.of() : List.copyOf(assessment.getRubricUuids());
    }

    /** A rubric list names each existing rubric once. */
    public static void requireValid(List<UUID> rubricUuids, AssessmentRubricRepository rubricRepository) {
        if (rubricUuids == null || rubricUuids.isEmpty()) {
            return;
        }
        if (rubricUuids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Rubric list cannot contain an empty entry");
        }
        Set<UUID> distinct = new HashSet<>(rubricUuids);
        if (distinct.size() != rubricUuids.size()) {
            throw new IllegalArgumentException("A rubric can be attached only once");
        }
        for (UUID rubricUuid : distinct) {
            if (!rubricRepository.existsByUuid(rubricUuid)) {
                throw new ResourceNotFoundException(String.format("Assessment rubric with ID %s not found", rubricUuid));
            }
        }
    }
}
