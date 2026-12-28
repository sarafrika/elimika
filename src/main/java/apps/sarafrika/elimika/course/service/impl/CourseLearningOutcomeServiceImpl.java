package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesDTO;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Learning outcomes and competencies follow the draft-over-live model, like prerequisites: a write to a
 * live, approved course lands on its shadow draft and is promoted with the rest of the edit.
 * <p>
 * Outcomes and competencies are two lists of the course. A competency, named by the creator, serves
 * one or more outcomes and names the rubrics that evidence it; the rubrics linked across the
 * competencies are the course's master rubric. Each row carries a code (CLO-nn, CMP-nn) given when it
 * is created and never reused in the course.
 * <p>
 * The outcome rows are the source; {@code courses.objectives} is rewritten from them as a list so the
 * catalogue, course pages and search, which all read that text, keep showing the outcomes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CourseLearningOutcomeServiceImpl implements CourseLearningOutcomeService {

    static final String OUTCOME_CODE = "CLO";
    static final String COMPETENCY_CODE = "CMP";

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
    public CourseLearningOutcomesDTO getOutcomes(UUID courseUuid) {
        // Same visibility as GET /courses/{uuid}: not found for a caller who may not read the course.
        courseService.getVisibleCourseByUuid(courseUuid);
        return toDto(courseUuid);
    }

    @Override
    public CourseLearningOutcomesDTO replaceOutcomes(UUID courseUuid, CourseLearningOutcomesRequest request) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        validate(request);
        boolean changed = apply(targetCourseUuid, targetCourseUuid.equals(courseUuid) ? null : courseUuid, request);
        if (changed) {
            Course target = targetCourseUuid.equals(courseUuid) ? course : courseRepository.findByUuid(targetCourseUuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + targetCourseUuid));
            target.setObjectives(objectivesText(request.outcomes()));
            courseRepository.save(target);
        }
        if (changed && !targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Learning outcome change to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
        return toDto(targetCourseUuid);
    }

    /**
     * The course names each competency once (ignoring case); each competency serves at least one
     * outcome of the request, each named once, and names each existing rubric once.
     */
    private void validate(CourseLearningOutcomesRequest request) {
        int outcomes = request.outcomes().size();
        Set<String> names = new HashSet<>();
        for (CourseLearningOutcomesRequest.Competency competency : request.competencies()) {
            String name = competency.cleanName();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Every competency needs a name");
            }
            if (!names.add(key(name))) {
                throw new IllegalArgumentException("A course names each competency once: \"" + name + "\" is repeated");
            }
            Set<Integer> seen = new HashSet<>();
            for (Integer index : competency.outcomes()) {
                if (index == null || index < 0 || index >= outcomes) {
                    throw new IllegalArgumentException("Competency \"" + name + "\" names outcome position " + index
                            + ", but the request has " + outcomes + " outcome(s)");
                }
                if (!seen.add(index)) {
                    throw new IllegalArgumentException("Competency \"" + name + "\" names outcome position " + index + " twice");
                }
            }
            EffectiveRubrics.requireValid(competency.rubrics(), assessmentRubricRepository);
        }
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /**
     * Lays both lists down in order. An item naming one of the course's rows keeps that row (its uuid
     * and code); any other item is a new row with the next unused code, and rows no item names are
     * deleted. A competency without a uuid whose name the course already has reuses that row.
     *
     * <p>A live course's edit lands on its draft, whose rows are copies under new uuids with the same
     * codes. An item naming a row of the live course ({@code liveCourseUuid}) keeps the draft's copy.
     *
     * @return whether anything changed
     */
    private boolean apply(UUID courseUuid, UUID liveCourseUuid, CourseLearningOutcomesRequest request) {
        List<CourseLearningOutcome> currentOutcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        List<CourseLearningOutcomeCompetency> currentCompetencies =
                competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        boolean changed = false;

        // Outcomes.
        Map<UUID, CourseLearningOutcome> outcomesByUuid = currentOutcomes.stream()
                .collect(Collectors.toMap(CourseLearningOutcome::getUuid, Function.identity()));
        if (liveCourseUuid != null) {
            Map<String, CourseLearningOutcome> byCode = currentOutcomes.stream().filter(row -> row.getCode() != null)
                    .collect(Collectors.toMap(CourseLearningOutcome::getCode, Function.identity(), (first, second) -> first));
            outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(liveCourseUuid).forEach(live -> {
                CourseLearningOutcome copy = live.getCode() == null ? null : byCode.get(live.getCode());
                if (copy != null) {
                    outcomesByUuid.putIfAbsent(live.getUuid(), copy);
                }
            });
        }
        Codes outcomeCodes = new Codes(OUTCOME_CODE, currentOutcomes.stream().map(CourseLearningOutcome::getCode).toList());
        Set<UUID> keptOutcomes = new HashSet<>();
        List<CourseLearningOutcome> desiredOutcomes = new ArrayList<>(request.outcomes().size());
        for (int index = 0; index < request.outcomes().size(); index++) {
            CourseLearningOutcomesRequest.Item item = request.outcomes().get(index);
            CourseLearningOutcome row = item.uuid() == null ? null : outcomesByUuid.get(item.uuid());
            if (row == null || !keptOutcomes.add(row.getUuid())) {
                row = new CourseLearningOutcome(courseUuid, outcomeCodes.take(), null, null);
                changed = true;
            }
            int displayOrder = index + 1;
            if (!item.cleanDescription().equals(row.getDescription())
                    || row.getLearningDomain() != item.learningDomain()
                    || !Objects.equals(item.cleanConditions(), row.getConditions())
                    || !Objects.equals(item.cleanStandard(), row.getPerformanceStandard())
                    || !Objects.equals(row.getDisplayOrder(), displayOrder)) {
                row.setDescription(item.cleanDescription());
                row.setLearningDomain(item.learningDomain());
                row.setConditions(item.cleanConditions());
                row.setPerformanceStandard(item.cleanStandard());
                row.setDisplayOrder(displayOrder);
                changed = true;
            }
            desiredOutcomes.add(row);
        }
        List<CourseLearningOutcome> removedOutcomes = currentOutcomes.stream()
                .filter(row -> !keptOutcomes.contains(row.getUuid())).toList();
        if (!removedOutcomes.isEmpty()) {
            outcomeRepository.deleteAll(removedOutcomes);
            changed = true;
        }
        List<CourseLearningOutcome> savedOutcomes = outcomeRepository.saveAll(desiredOutcomes);

        // Competencies.
        Map<UUID, CourseLearningOutcomeCompetency> byUuid = currentCompetencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        if (liveCourseUuid != null) {
            Map<String, CourseLearningOutcomeCompetency> byCode = currentCompetencies.stream().filter(row -> row.getCode() != null)
                    .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getCode, Function.identity(), (first, second) -> first));
            competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(liveCourseUuid).forEach(live -> {
                CourseLearningOutcomeCompetency copy = live.getCode() == null ? null : byCode.get(live.getCode());
                if (copy != null) {
                    byUuid.putIfAbsent(live.getUuid(), copy);
                }
            });
        }
        Map<String, CourseLearningOutcomeCompetency> byName = currentCompetencies.stream()
                .collect(Collectors.toMap(row -> key(row.getName()), Function.identity(), (first, second) -> first));
        Codes competencyCodes = new Codes(COMPETENCY_CODE,
                currentCompetencies.stream().map(CourseLearningOutcomeCompetency::getCode).toList());
        Set<UUID> keptCompetencies = new HashSet<>();
        List<CourseLearningOutcomeCompetency> desired = new ArrayList<>();
        for (int index = 0; index < request.competencies().size(); index++) {
            CourseLearningOutcomesRequest.Competency item = request.competencies().get(index);
            String name = item.cleanName();
            CourseLearningOutcomeCompetency row = item.uuid() == null ? null : byUuid.get(item.uuid());
            if (row == null) {
                row = byName.get(key(name));
            }
            if (row == null || !keptCompetencies.add(row.getUuid())) {
                row = new CourseLearningOutcomeCompetency(courseUuid, competencyCodes.take(), null, List.of(), List.of(), null);
                changed = true;
            }
            List<UUID> outcomes = item.outcomes().stream().map(i -> savedOutcomes.get(i).getUuid()).toList();
            List<UUID> rubrics = List.copyOf(item.rubrics());
            int displayOrder = index + 1;
            if (!name.equals(row.getName()) || !Objects.equals(item.cleanDescription(), row.getDescription())
                    || !Objects.equals(item.cleanLevel(), row.getLevel())
                    || !outcomes.equals(row.getOutcomeUuids()) || !rubrics.equals(row.getRubricUuids())
                    || !Objects.equals(row.getDisplayOrder(), displayOrder)) {
                row.setName(name);
                row.setDescription(item.cleanDescription());
                row.setLevel(item.cleanLevel());
                row.setOutcomeUuids(new ArrayList<>(outcomes));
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
        List<CourseLearningOutcomeCompetency> stale = currentCompetencies.stream()
                .filter(row -> !keptCompetencies.contains(row.getUuid())).toList();
        if (!stale.isEmpty()) {
            // Before the inserts, so a name moved from a removed row to a new one does not collide.
            competencyRepository.deleteAll(stale);
            competencyRepository.flush();
            changed = true;
        }
        competencyRepository.saveAll(desired);
        return changed;
    }

    /** The list the course editor has always written to objectives, so existing readers render it unchanged. */
    static String objectivesText(Collection<CourseLearningOutcomesRequest.Item> items) {
        if (items.isEmpty()) {
            return null;
        }
        return items.stream()
                .map(item -> "<li>" + item.cleanDescription()
                        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</li>")
                .collect(Collectors.joining("", "<ul>", "</ul>"));
    }

    private CourseLearningOutcomesDTO toDto(UUID courseUuid) {
        List<CourseLearningOutcome> outcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        return toDto(courseUuid, outcomes, competencies, assessmentRubricRepository, rubricVersions);
    }

    /** The two lists as the API shows them; shared with the preview so both describe a course the same way. */
    public static CourseLearningOutcomesDTO toDto(UUID courseUuid, List<CourseLearningOutcome> outcomes,
                                                  List<CourseLearningOutcomeCompetency> competencies,
                                                  AssessmentRubricRepository assessmentRubricRepository,
                                                  RubricVersions rubricVersions) {
        List<UUID> rubricUuids = competencies.stream().flatMap(row -> row.getRubricUuids().stream()).distinct().toList();
        // Each linked rubric with its version standing, so the editor can offer an upgrade to a newer version.
        Map<UUID, CourseLearningOutcomesDTO.Rubric> rubrics = new HashMap<>();
        for (AssessmentRubric rubric : rubricUuids.isEmpty() ? List.<AssessmentRubric>of() : assessmentRubricRepository.findByUuidIn(rubricUuids)) {
            AssessmentRubric latest = rubricVersions.latestOf(rubric);
            rubrics.put(rubric.getUuid(), new CourseLearningOutcomesDTO.Rubric(rubric.getUuid(),
                    Objects.toString(rubric.getTitle(), ""), RubricVersions.versionOf(rubric),
                    latest.getUuid().equals(rubric.getUuid()) ? null : latest.getUuid()));
        }
        List<CourseLearningOutcomesDTO.Outcome> outcomeDtos = outcomes.stream()
                .map(row -> new CourseLearningOutcomesDTO.Outcome(row.getUuid(), row.getCode(), row.getDescription(),
                        row.getLearningDomain(), row.getConditions(), row.getPerformanceStandard(),
                        competencies.stream().filter(c -> c.servesOutcome(row.getUuid()))
                                .map(CourseLearningOutcomeCompetency::getUuid).toList(),
                        row.getDisplayOrder() == null ? 0 : row.getDisplayOrder()))
                .toList();
        List<CourseLearningOutcomesDTO.Competency> competencyDtos = competencies.stream()
                .map(row -> new CourseLearningOutcomesDTO.Competency(row.getUuid(), row.getCode(), row.getName(),
                        row.getDescription(), row.getLevel(), List.copyOf(row.getOutcomeUuids()), List.copyOf(row.getRubricUuids()),
                        row.getRubricUuids().stream()
                                .map(uuid -> rubrics.getOrDefault(uuid, new CourseLearningOutcomesDTO.Rubric(uuid, null, null, null)))
                                .toList(),
                        row.getAttainmentThresholdPercentage(), row.getMinimumQualifyingTasks(), row.getEvidenceAggregation(),
                        row.getRequiredForCompletion(), row.getFinalEvidenceRequired(), row.getWalletEligible(),
                        row.getDisplayOrder() == null ? 0 : row.getDisplayOrder()))
                .toList();
        return new CourseLearningOutcomesDTO(courseUuid, outcomeDtos, competencyDtos);
    }

    /** Hands out PREFIX-nn codes above every number the course has used, so a code is never reused. */
    static final class Codes {
        private static final Pattern NUMBER = Pattern.compile("-(\\d+)$");
        private final String prefix;
        private final Set<String> used = new HashSet<>();
        private int next;

        Codes(String prefix, Collection<String> existing) {
            this.prefix = prefix;
            for (String code : existing) {
                if (code == null) {
                    continue;
                }
                used.add(code);
                Matcher matcher = NUMBER.matcher(code);
                if (matcher.find()) {
                    next = Math.max(next, Integer.parseInt(matcher.group(1)));
                }
            }
        }

        String take() {
            String code;
            do {
                code = prefix + "-" + String.format("%02d", ++next);
            } while (used.contains(code));
            used.add(code);
            return code;
        }
    }
}
