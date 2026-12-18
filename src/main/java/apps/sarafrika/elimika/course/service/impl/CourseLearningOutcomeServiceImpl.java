package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomeDTO;
import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesRequest;
import apps.sarafrika.elimika.course.internal.EffectiveRubrics;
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
import apps.sarafrika.elimika.skills.spi.SkillLookupService;
import apps.sarafrika.elimika.skills.spi.SkillSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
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
 * Each outcome develops one or more competencies (taxonomy skills), and each competency names the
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
    private final SkillLookupService skillLookupService;
    private final AssessmentRubricRepository assessmentRubricRepository;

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
        validate(items, currentCompetencies);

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
     * An outcome names each competency once. Every competency must exist; a retired one may stay on an
     * outcome of the course but may not be newly linked. Each competency names each existing rubric once.
     */
    private void validate(List<CourseLearningOutcomesRequest.Item> items,
                          Map<UUID, List<CourseLearningOutcomeCompetency>> currentCompetencies) {
        Set<UUID> skills = new HashSet<>();
        for (CourseLearningOutcomesRequest.Item item : items) {
            Set<UUID> ownSkills = new HashSet<>();
            for (CourseLearningOutcomesRequest.Competency competency : item.competencies()) {
                if (!ownSkills.add(competency.skillUuid())) {
                    throw new IllegalArgumentException("An outcome names each competency once: "
                            + competency.skillUuid() + " is repeated on \"" + item.description().trim() + "\"");
                }
                EffectiveRubrics.requireValid(competency.rubrics(), assessmentRubricRepository);
            }
            skills.addAll(ownSkills);
        }
        if (skills.isEmpty()) {
            return;
        }
        Map<UUID, SkillSummary> found = skillLookupService.findByUuids(skills).stream()
                .collect(Collectors.toMap(SkillSummary::uuid, Function.identity()));
        List<UUID> unknown = skills.stream().filter(uuid -> !found.containsKey(uuid)).toList();
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown competency skill(s): " + unknown);
        }
        Set<UUID> alreadyLinked = currentCompetencies.values().stream()
                .flatMap(List::stream)
                .map(CourseLearningOutcomeCompetency::getSkillUuid)
                .collect(Collectors.toSet());
        List<String> retired = skills.stream()
                .filter(uuid -> !found.get(uuid).active() && !alreadyLinked.contains(uuid))
                .map(uuid -> found.get(uuid).name())
                .toList();
        if (!retired.isEmpty()) {
            throw new IllegalArgumentException("Retired skill(s) cannot be linked as a competency: " + retired);
        }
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
            // Before the inserts, so a skill moved from a removed link to a new one does not collide.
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
        Map<UUID, CourseLearningOutcomeCompetency> bySkill = existing.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getSkillUuid, Function.identity(),
                        (first, second) -> first));
        Set<UUID> kept = new HashSet<>();
        boolean changed = false;
        for (int index = 0; index < wanted.size(); index++) {
            CourseLearningOutcomesRequest.Competency item = wanted.get(index);
            CourseLearningOutcomeCompetency row = item.uuid() == null ? null : byUuid.get(item.uuid());
            if (row == null) {
                row = bySkill.get(item.skillUuid());
            }
            if (row == null || !kept.add(row.getUuid())) {
                row = new CourseLearningOutcomeCompetency(outcome.getUuid(), null, List.of(), null);
                changed = true;
            }
            List<UUID> rubrics = List.copyOf(item.rubrics());
            int displayOrder = index + 1;
            if (!item.skillUuid().equals(row.getSkillUuid()) || !rubrics.equals(row.getRubricUuids())
                    || !Objects.equals(row.getDisplayOrder(), displayOrder)) {
                row.setSkillUuid(item.skillUuid());
                row.setRubricUuids(new ArrayList<>(rubrics));
                row.setDisplayOrder(displayOrder);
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
        Map<UUID, SkillSummary> skills = skillLookupService.findByUuids(all.stream()
                        .map(CourseLearningOutcomeCompetency::getSkillUuid).distinct().toList())
                .stream()
                .collect(Collectors.toMap(SkillSummary::uuid, Function.identity()));
        Map<UUID, String> rubricTitles = assessmentRubricRepository.findByUuidIn(all.stream()
                        .flatMap(row -> row.getRubricUuids().stream()).distinct().toList())
                .stream()
                .collect(Collectors.toMap(AssessmentRubric::getUuid, rubric -> Objects.toString(rubric.getTitle(), "")));
        return rows.stream()
                .map(row -> new CourseLearningOutcomeDTO(
                        row.getUuid(),
                        row.getCourseUuid(),
                        row.getDescription(),
                        competencies.getOrDefault(row.getUuid(), List.of()).stream()
                                .map(competency -> toDto(competency, skills, rubricTitles))
                                .toList(),
                        row.getDisplayOrder() == null ? 0 : row.getDisplayOrder()))
                .toList();
    }

    private static CourseLearningOutcomeDTO.Competency toDto(CourseLearningOutcomeCompetency row,
                                                            Map<UUID, SkillSummary> skills,
                                                            Map<UUID, String> rubricTitles) {
        SkillSummary skill = skills.get(row.getSkillUuid());
        return new CourseLearningOutcomeDTO.Competency(
                row.getUuid(),
                row.getSkillUuid(),
                skill == null ? null : skill.name(),
                List.copyOf(row.getRubricUuids()),
                row.getRubricUuids().stream()
                        .map(uuid -> new CourseLearningOutcomeDTO.Rubric(uuid, rubricTitles.get(uuid)))
                        .toList(),
                row.getDisplayOrder() == null ? 0 : row.getDisplayOrder());
    }
}
