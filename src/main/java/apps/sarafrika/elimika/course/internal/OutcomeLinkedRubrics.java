package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An assessment component or line item marks work only against rubrics that evidence one of the
 * course's learning outcomes, not against any rubric in the library.
 * <p>
 * The rule applies to rubrics being newly attached. Rubrics a row already carries (including those a line
 * item inherits from its component) stay valid, so components set up before outcomes existed keep working
 * until someone changes their rubrics.
 */
@Component
@RequiredArgsConstructor
public class OutcomeLinkedRubrics {

    private final CourseLearningOutcomeRepository outcomeRepository;

    public void requireLinked(UUID courseUuid, List<UUID> requested, Collection<UUID> alreadyAttached) {
        if (requested == null || requested.isEmpty()) {
            return;
        }
        Set<UUID> added = new HashSet<>(requested);
        added.removeAll(alreadyAttached);
        if (added.isEmpty()) {
            return;
        }
        added.removeAll(outcomeRepository.findLinkedRubricUuids(courseUuid));
        if (!added.isEmpty()) {
            throw new IllegalArgumentException("Rubric(s) " + requested.stream().filter(added::contains).toList()
                    + " are not linked to any of this course's learning outcomes. Link each rubric to an outcome "
                    + "before attaching it to an assessment component.");
        }
    }
}
