package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomeDTO;
import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesRequest;
import apps.sarafrika.elimika.course.internal.EffectiveRubrics;
import apps.sarafrika.elimika.course.internal.RubricVersions;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.course.service.CourseLearningOutcomeService;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.course.service.CourseService;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Learning outcomes follow the draft-over-live model, like prerequisites: a write to a live, approved
 * course lands on its shadow draft and is promoted with the rest of the edit.
 * <p>
 * Each outcome develops one or more competencies, named by the creator, and each competency names the
 * rubrics that evidence it. The rubrics linked across the outcomes are the course's master rubric.
 * <p>
 * The outcome rows are the source; {@code courses.objectives} is rewritten from them as a list so the
 * catalogue, course pages and search, which all read that text, keep showing the outcomes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CourseLearningOutcomeServiceImpl implements CourseLearningOutcomeService {

    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final CourseRepository courseRepository;
    private final CourseService courseService;
    private final CourseDraftService courseDraftService;
    private final CoursePendingEditService coursePendingEditService;
    private final AssessmentRubricRepository assessmentRubricRepository;
    private final RubricVersions rubricVersions;

    @Override
    @Transactional(readOnly = true)
    public List<CourseLearningOutcomeDTO> getOutcomes(UUID courseUuid) {
        // Same visibility as GET /courses/{uuid}: not found for a caller who may not read the course.
        courseService.getVisibleCourseByUuid(courseUuid);
        return toDtos(outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid));
    }

    @Override
    public List<CourseLearningOutcomeDTO> replaceOutcomes(UUID courseUuid, CourseLearningOutcomesRequest request) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        List<CourseLearningOutcome> current = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid);
        Map<UUID, List<CourseLearningOutcomeCompetency>> currentCompetencies = competenciesOf(current);
        List<CourseLearningOutcomesRequest.Item> items = request.outcomes();
        validate(items);

        boolean changed = apply(targetCourseUuid, items, current, currentCompetencies);
        if (changed) {
            Course target = targetCourseUuid.equals(courseUuid) ? course : courseRepository.findByUuid(targetCourseUuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + targetCourseUuid));
            target.setObjectives(objectivesText(items));
            courseRepository.save(target);
        }

        if (changed && !targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Learning outcome change to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
        return toDtos(outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid));
    }

    /**
     * An outcome names each competency once (ignoring case), and each competency names each existing
     * rubric once.
     */
    private void validate(List<CourseLearningOutcomesRequest.Item> items) {
        for (CourseLearningOutcomesRequest.Item item : items) {
            Set<String> names = new HashSet<>();
            for (CourseLearningOutcomesRequest.Competency competency : item.competencies()) {
                String name = competency.cleanName();
                if (name.isEmpty()) {
                    throw new IllegalArgumentException("A competency needs a name on \"" + item.description().trim() + "\"");
                }
                if (!names.add(key(name))) {
                    throw new IllegalArgumentException("An outcome names each competency once: \"" + name
                            + "\" is repeated on \"" + item.description().trim() + "\"");
                }
                EffectiveRubrics.requireValid(competency.rubrics(), assessmentRubricRepository);
            }
        }
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /**
     * Lays the list down in order. An item naming one of the course's outcomes keeps that row (and its
     * uuid); any other item is a new row, and rows no item names are deleted. Under each kept outcome
     * its competencies are matched the same way, by uuid or else by skill.
     *
     * @return whether anything changed
     */
    private boolean apply(UUID courseUuid, List<CourseLearningOutcomesRequest.Item> items,
                          List<CourseLearningOutcome> current,
                          Map<UUID, List<CourseLearningOutcomeCompetency>> currentCompetencies) {
        Map<UUID, CourseLearningOutcome> byUuid = current.stream()
                .collect(Collectors.toMap(CourseLearningOutcome::getUuid, Function.identity()));
        Set<UUID> kept = new HashSet<>();
        List<CourseLearningOutcome> desired = new ArrayList<>(items.size());
        boolean changed = false;
        for (int index = 0; index < items.size(); index++) {
            CourseLearningOutcomesRequest.Item item = items.get(index);
            CourseLearningOutcome row = item.uuid() == null ? null : byUuid.get(item.uuid());
            if (row == null || !kept.add(row.getUuid())) {
                row = new CourseLearningOutcome(courseUuid, null, null);
                changed = true;
            }
            String description = item.description().trim();
            int displayOrder = index + 1;
            if (!description.equals(row.getDescription()) || !Objects.equals(row.getDisplayOrder(), displayOrder)) {
                row.setDescription(description);
                row.setDisplayOrder(displayOrder);
                changed = true;
            }
            desired.add(row);
        }
        List<CourseLearningOutcome> removed = current.stream().filter(row -> !kept.contains(row.getUuid())).toList();
        if (!removed.isEmpty()) {
            // Their competencies go with them (ON DELETE CASCADE).
            outcomeRepository.deleteAll(removed);
            changed = true;
        }
        List<CourseLearningOutcome> saved = outcomeRepository.saveAll(desired);

        List<CourseLearningOutcomeCompetency> staleCompetencies = new ArrayList<>();
        List<CourseLearningOutcomeCompetency> desiredCompetencies = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            CourseLearningOutcome outcome = saved.get(index);
            List<CourseLearningOutcomeCompetency> existing = kept.contains(outcome.getUuid())
                    ? currentCompetencies.getOrDefault(outcome.getUuid(), List.of())
                    : List.of();
            changed |= applyCompetencies(outcome, items.get(index).competencies(), existing,
                    desiredCompetencies, staleCompetencies);
        }
        if (!staleCompetencies.isEmpty()) {
            // Before the inserts, so a name moved from a removed row to a new one does not collide.
            competencyRepository.deleteAll(staleCompetencies);
            competencyRepository.flush();
            changed = true;
        }
        competencyRepository.saveAll(desiredCompetencies);
        return changed;
    }

    private boolean applyCompetencies(CourseLearningOutcome outcome,
                                      List<CourseLearningOutcomesRequest.Competency> wanted,
                                      List<CourseLearningOutcomeCompetency> existing,
                                      List<CourseLearningOutcomeCompetency> desired,
                                      List<CourseLearningOutcomeCompetency> stale) {
        Map<UUID, CourseLearningOutcomeCompetency> byUuid = existing.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        Map<String, CourseLearningOutcomeCompetency> byName = existing.stream()
                .collect(Collectors.toMap(row -> key(row.getName()), Function.identity(), (first, second) -> first));
        Set<UUID> kept = new HashSet<>();
        boolean changed = false;
        for (int index = 0; index < wanted.size(); index++) {
            CourseLearningOutcomesRequest.Competency item = wanted.get(index);
            CourseLearningOutcomeCompetency row = item.uuid() == null ? null : byUuid.get(item.uuid());
            String name = item.cleanName();
            if (row == null) {
                row = byName.get(key(name));
            }
            if (row == null || !kept.add(row.getUuid())) {
                row = new CourseLearningOutcomeCompetency(outcome.getUuid(), null, List.of(), null);
                changed = true;
            }
            List<UUID> rubrics = List.copyOf(item.rubrics());
            int displayOrder = index + 1;
            if (!name.equals(row.getName()) || !rubrics.equals(row.getRubricUuids())
                    || !Objects.equals(row.getDisplayOrder(), displayOrder)) {
                row.setName(name);
                row.setRubricUuids(new ArrayList<>(rubrics));
                row.setDisplayOrder(displayOrder);
                changed = true;
            }
            if (row.getAttainmentThresholdPercentage() == null
                    || row.getAttainmentThresholdPercentage().compareTo(item.threshold()) != 0
                    || !Objects.equals(row.getMinimumQualifyingTasks(), item.minimumTasks())
                    || row.getEvidenceAggregation() != item.aggregation()
                    || !Objects.equals(row.getRequiredForCompletion(), item.required())
                    || !Objects.equals(row.getFinalEvidenceRequired(), item.finalRequired())
                    || !Objects.equals(row.getWalletEligible(), item.wallet())) {
                row.setAttainmentThresholdPercentage(item.threshold());
                row.setMinimumQualifyingTasks(item.minimumTasks());
                row.setEvidenceAggregation(item.aggregation());
                row.setRequiredForCompletion(item.required());
                row.setFinalEvidenceRequired(item.finalRequired());
                row.setWalletEligible(item.wallet());
                changed = true;
            }
            desired.add(row);
        }
        existing.stream().filter(row -> !kept.contains(row.getUuid())).forEach(stale::add);
        return changed;
    }

    /** The list the course editor has always written to objectives, so existing readers render it unchanged. */
    static String objectivesText(Collection<CourseLearningOutcomesRequest.Item> items) {
        if (items.isEmpty()) {
            return null;
        }
        return items.stream()
                .map(item -> "<li>" + item.description().trim()
                        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</li>")
                .collect(Collectors.joining("", "<ul>", "</ul>"));
    }

    private Map<UUID, List<CourseLearningOutcomeCompetency>> competenciesOf(List<CourseLearningOutcome> outcomes) {
        if (outcomes.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<CourseLearningOutcomeCompetency>> byOutcome = new HashMap<>();
        for (CourseLearningOutcomeCompetency competency : competencyRepository
                .findByOutcomeUuidInOrderByDisplayOrderAscIdAsc(outcomes.stream().map(CourseLearningOutcome::getUuid).toList())) {
            byOutcome.computeIfAbsent(competency.getOutcomeUuid(), key -> new ArrayList<>()).add(competency);
        }
        return byOutcome;
    }

    private List<CourseLearningOutcomeDTO> toDtos(List<CourseLearningOutcome> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<CourseLearningOutcomeCompetency>> competencies = competenciesOf(rows);
        List<CourseLearningOutcomeCompetency> all = competencies.values().stream().flatMap(List::stream).toList();
        List<AssessmentRubric> allRubrics = assessmentRubricRepository.findByUuidIn(all.stream()
                .flatMap(row -> row.getRubricUuids().stream()).distinct().toList());
        // Each linked rubric with its version standing, so the editor can offer an upgrade to a newer version.
        Map<UUID, CourseLearningOutcomeDTO.Rubric> rubrics = new HashMap<>();
        for (AssessmentRubric rubric : allRubrics) {
            AssessmentRubric latest = rubricVersions.latestOf(rubric);
            rubrics.put(rubric.getUuid(), new CourseLearningOutcomeDTO.Rubric(rubric.getUuid(),
                    Objects.toString(rubric.getTitle(), ""), RubricVersions.versionOf(rubric),
                    latest.getUuid().equals(rubric.getUuid()) ? null : latest.getUuid()));
        }
        return rows.stream()
                .map(row -> new CourseLearningOutcomeDTO(
                        row.getUuid(),
                        row.getCourseUuid(),
                        row.getDescription(),
                        competencies.getOrDefault(row.getUuid(), List.of()).stream()
                                .map(competency -> toDto(competency, rubrics))
                                .toList(),
                        row.getDisplayOrder() == null ? 0 : row.getDisplayOrder()))
                .toList();
    }

    private static CourseLearningOutcomeDTO.Competency toDto(CourseLearningOutcomeCompetency row,
                                                            Map<UUID, CourseLearningOutcomeDTO.Rubric> rubrics) {
        return new CourseLearningOutcomeDTO.Competency(
                row.getUuid(),
                row.getName(),
                List.copyOf(row.getRubricUuids()),
                row.getRubricUuids().stream()
                        .map(uuid -> rubrics.getOrDefault(uuid, new CourseLearningOutcomeDTO.Rubric(uuid, null, null, null)))
                        .toList(),
                row.getAttainmentThresholdPercentage(),
                row.getMinimumQualifyingTasks(),
                row.getEvidenceAggregation(),
                row.getRequiredForCompletion(),
                row.getFinalEvidenceRequired(),
                row.getWalletEligible(),
                row.getDisplayOrder() == null ? 0 : row.getDisplayOrder());
    }
}
