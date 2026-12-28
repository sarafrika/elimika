package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Finds the competency or outcome a write should touch when it lands on a live course's draft.
 * <p>
 * A creator reads the live course, so the uuids they send are the live rows'. Opening a draft copies
 * the outcomes and competencies under new uuids, keeping their codes; this maps a live row to its draft
 * copy by code (by name when the code is gone), and passes a draft uuid straight through.
 */
@Component
@RequiredArgsConstructor
public class CourseCounterparts {

    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;

    /** The target course's competency for {@code competencyUuid}, named on {@code sourceCourseUuid} or on the target itself. */
    public CourseLearningOutcomeCompetency competency(UUID sourceCourseUuid, UUID targetCourseUuid, UUID competencyUuid) {
        List<CourseLearningOutcomeCompetency> target = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid);
        return find(target, competencyUuid, CourseLearningOutcomeCompetency::getUuid)
                .or(() -> sourceCourseUuid.equals(targetCourseUuid) ? Optional.empty()
                        : competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(sourceCourseUuid).stream()
                                .filter(live -> live.getUuid().equals(competencyUuid)).findFirst()
                                .flatMap(live -> target.stream().filter(copy -> sameKey(copy.getCode(), live.getCode()))
                                        .findFirst()
                                        .or(() -> target.stream().filter(copy -> sameKey(copy.getName(), live.getName())).findFirst())))
                .orElseThrow(() -> new ResourceNotFoundException("Competency " + competencyUuid + " is not one of this course's competencies"));
    }

    /** The target course's outcome for {@code outcomeUuid}, named on {@code sourceCourseUuid} or on the target itself. */
    public CourseLearningOutcome outcome(UUID sourceCourseUuid, UUID targetCourseUuid, UUID outcomeUuid) {
        List<CourseLearningOutcome> target = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid);
        return find(target, outcomeUuid, CourseLearningOutcome::getUuid)
                .or(() -> sourceCourseUuid.equals(targetCourseUuid) ? Optional.empty()
                        : outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(sourceCourseUuid).stream()
                                .filter(live -> live.getUuid().equals(outcomeUuid)).findFirst()
                                .flatMap(live -> target.stream().filter(copy -> sameKey(copy.getCode(), live.getCode())).findFirst()))
                .orElseThrow(() -> new ResourceNotFoundException("Outcome " + outcomeUuid + " is not one of this course's outcomes"));
    }

    public List<UUID> competencyUuids(UUID sourceCourseUuid, UUID targetCourseUuid, List<UUID> uuids) {
        List<UUID> out = new ArrayList<>();
        for (UUID uuid : uuids == null ? List.<UUID>of() : uuids) {
            out.add(competency(sourceCourseUuid, targetCourseUuid, uuid).getUuid());
        }
        return out;
    }

    public List<UUID> outcomeUuids(UUID sourceCourseUuid, UUID targetCourseUuid, List<UUID> uuids) {
        List<UUID> out = new ArrayList<>();
        for (UUID uuid : uuids == null ? List.<UUID>of() : uuids) {
            out.add(outcome(sourceCourseUuid, targetCourseUuid, uuid).getUuid());
        }
        return out;
    }

    private static <T> Optional<T> find(List<T> rows, UUID uuid, Function<T, UUID> key) {
        return rows.stream().filter(row -> Objects.equals(key.apply(row), uuid)).findFirst();
    }

    private static boolean sameKey(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }
}
