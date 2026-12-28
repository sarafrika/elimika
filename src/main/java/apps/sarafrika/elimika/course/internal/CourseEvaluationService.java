package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseEvidencePlanDTO;
import apps.sarafrika.elimika.course.dto.CriterionCompetencyLinksRequest;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricCriterionCompetencyLink;
import apps.sarafrika.elimika.course.model.RubricScoring;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricCriterionCompetencyLinkRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringRepository;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.course.dto.MasterRubricRequest;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.QuizQuestion;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.repository.QuizQuestionRepository;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.dto.CompetencyCriterionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The Evaluation step of the course builder: the course's master rubrics read as one piece, the
 * competencies each criterion gives evidence for (a criterion's default links, copied onto a task
 * when the task picks the criterion), and the plan of what picking a set of criteria does to a
 * task's evidence rows.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class CourseEvaluationService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");

    private final CourseRepository courseRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository competencyRepository;
    private final AssessmentRubricRepository rubricRepository;
    private final RubricCriteriaRepository criteriaRepository;
    private final RubricScoringLevelRepository levelRepository;
    private final RubricScoringRepository scoringRepository;
    private final RubricCriterionCompetencyLinkRepository linkRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository lineItemCriterionRepository;
    private final CourseAssessmentLineItemEvidenceRepository lineItemEvidenceRepository;
    private final RubricVersions rubricVersions;
    private final CourseDraftService courseDraftService;
    private final CourseCounterparts counterparts;
    private final CoursePendingEditService coursePendingEditService;
    private final LessonRepository lessonRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;

    // ------------------------------------------------------------------- read

    @Transactional(readOnly = true)
    public CourseEvaluationDTO read(UUID courseUuid) {
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        Map<UUID, CourseLearningOutcomeCompetency> competenciesByUuid = competencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        // The master rubrics: those the competencies link, then any a task marks against.
        Set<UUID> rubricUuids = new LinkedHashSet<>();
        competencies.forEach(competency -> rubricUuids.addAll(competency.getRubricUuids()));

        // Tasks of the course and the criteria they mark on, by rubric; and the quizzes they use.
        Map<UUID, List<CourseEvaluationDTO.TaskUse>> tasksByRubric = new HashMap<>();
        Map<UUID, Set<UUID>> tasksByCriterion = new HashMap<>();
        Map<UUID, List<CourseEvaluationDTO.TaskUse>> tasksByQuiz = new HashMap<>();
        for (CourseAssessment assessment : assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid)) {
            if (Boolean.FALSE.equals(assessment.getActive())) {
                continue;
            }
            for (CourseAssessmentLineItem item : lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())) {
                if (Boolean.FALSE.equals(item.getActive())) {
                    continue;
                }
                if (item.getQuizUuid() != null) {
                    tasksByQuiz.computeIfAbsent(item.getQuizUuid(), key -> new ArrayList<>())
                            .add(new CourseEvaluationDTO.TaskUse(item.getUuid(), item.getTitle(), List.of()));
                }
                List<CourseAssessmentLineItemCriterion> selection = lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid());
                for (UUID rubricUuid : EffectiveRubrics.of(assessment, item)) {
                    rubricUuids.add(rubricUuid);
                    List<UUID> chosen = selection.stream().filter(row -> rubricUuid.equals(row.getRubricUuid()))
                            .map(CourseAssessmentLineItemCriterion::getCriteriaUuid).toList();
                    tasksByRubric.computeIfAbsent(rubricUuid, key -> new ArrayList<>())
                            .add(new CourseEvaluationDTO.TaskUse(item.getUuid(), item.getTitle(), chosen));
                    if (chosen.isEmpty()) {
                        criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid).forEach(criterion ->
                                tasksByCriterion.computeIfAbsent(criterion.getUuid(), key -> new LinkedHashSet<>()).add(item.getUuid()));
                    } else {
                        chosen.forEach(criterion -> tasksByCriterion.computeIfAbsent(criterion, key -> new LinkedHashSet<>()).add(item.getUuid()));
                    }
                }
            }
        }

        Map<UUID, AssessmentRubric> rubrics = rubricUuids.isEmpty() ? Map.of()
                : rubricRepository.findByUuidIn(List.copyOf(rubricUuids)).stream()
                .collect(Collectors.toMap(AssessmentRubric::getUuid, Function.identity()));
        List<CourseEvaluationDTO.Rubric> rubricDtos = new ArrayList<>();
        List<CourseEvaluationDTO.Criterion> allCriteria = new ArrayList<>();
        for (UUID rubricUuid : rubricUuids) {
            AssessmentRubric rubric = rubrics.get(rubricUuid);
            if (rubric == null) {
                continue;
            }
            List<RubricScoringLevel> levels = levelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid);
            List<RubricCriteria> criteria = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid);
            Map<UUID, Map<UUID, String>> cells = new HashMap<>();
            for (RubricScoring cell : scoringRepository.findByRubricUuid(rubricUuid)) {
                cells.computeIfAbsent(cell.getCriteriaUuid(), key -> new HashMap<>()).put(cell.getRubricScoringLevelUuid(), cell.getDescription());
            }
            Map<UUID, List<RubricCriterionCompetencyLink>> links = criteria.isEmpty() ? Map.of()
                    : linkRepository.findByCriteriaUuidInOrderByDisplayOrderAscIdAsc(criteria.stream().map(RubricCriteria::getUuid).toList()).stream()
                    .filter(link -> competenciesByUuid.containsKey(link.getCompetencyUuid()))
                    .collect(Collectors.groupingBy(RubricCriterionCompetencyLink::getCriteriaUuid));
            List<CourseEvaluationDTO.Criterion> criterionDtos = new ArrayList<>();
            BigDecimal weightTotal = null;
            for (int index = 0; index < criteria.size(); index++) {
                RubricCriteria criterion = criteria.get(index);
                if (criterion.getWeightPercentage() != null) {
                    weightTotal = (weightTotal == null ? BigDecimal.ZERO : weightTotal).add(criterion.getWeightPercentage());
                }
                List<CourseEvaluationDTO.Link> linkDtos = links.getOrDefault(criterion.getUuid(), List.of()).stream()
                        .map(link -> {
                            CourseLearningOutcomeCompetency competency = competenciesByUuid.get(link.getCompetencyUuid());
                            return new CourseEvaluationDTO.Link(competency.getUuid(), competency.getCode(), competency.getName(),
                                    link.getEvidenceWeight(), Boolean.TRUE.equals(link.getRequired()), link.getMinimumPercentage());
                        }).toList();
                Map<UUID, String> descriptors = cells.getOrDefault(criterion.getUuid(), Map.of());
                // Criteria are coded across the whole course, so two rubrics never share a code.
                CourseEvaluationDTO.Criterion dto = new CourseEvaluationDTO.Criterion(criterion.getUuid(), rubricUuid,
                        "EC-" + String.format("%02d", allCriteria.size() + 1), criterion.getComponentName(), criterion.getDescription(),
                        criterion.getObservableEvidence(), criterion.getWeightPercentage(), criterion.getMinimumLevelOrder(),
                        criterion.getDisplayOrder(),
                        levels.stream().filter(level -> descriptors.containsKey(level.getUuid()))
                                .map(level -> new CourseEvaluationDTO.Descriptor(level.getUuid(), descriptors.get(level.getUuid()))).toList(),
                        linkDtos, List.copyOf(tasksByCriterion.getOrDefault(criterion.getUuid(), Set.of())));
                criterionDtos.add(dto);
                allCriteria.add(dto);
            }
            AssessmentRubric latest = rubricVersions.latestOf(rubric);
            rubricDtos.add(new CourseEvaluationDTO.Rubric(rubricUuid, rubricDtos.size() + 1, rubric.getTitle(), RubricVersions.versionOf(rubric),
                    latest.getUuid().equals(rubricUuid) ? null : latest.getUuid(), rubricVersions.isLocked(rubricUuid),
                    competencies.stream().filter(c -> c.getRubricUuids().contains(rubricUuid)).map(CourseLearningOutcomeCompetency::getUuid).toList(),
                    levels.stream().map(level -> new CourseEvaluationDTO.Level(level.getUuid(), level.getName(), level.getDescription(),
                            level.getPoints(), level.getLevelOrder(), level.getIsPassing())).toList(),
                    criterionDtos, weightTotal, tasksByRubric.getOrDefault(rubricUuid, List.of())));
        }
        // Quizzes: the instruments that need no rubric, in lesson order.
        List<CourseEvaluationDTO.Quiz> quizDtos = new ArrayList<>();
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid)) {
            if (Boolean.FALSE.equals(lesson.getActive())) {
                continue;
            }
            for (Quiz quiz : quizRepository.findByLessonUuid(lesson.getUuid())) {
                if (Boolean.FALSE.equals(quiz.getActive())) {
                    continue;
                }
                List<QuizQuestion> questions = quizQuestionRepository.findByQuizUuidOrderByDisplayOrderAsc(quiz.getUuid());
                BigDecimal points = questions.stream().map(q -> q.getPoints() == null ? BigDecimal.ZERO : q.getPoints()).reduce(BigDecimal.ZERO, BigDecimal::add);
                quizDtos.add(new CourseEvaluationDTO.Quiz(quiz.getUuid(), quizDtos.size() + 1, quiz.getTitle(), lesson.getUuid(),
                        lesson.getLessonNumber(), lesson.getTitle(), questions.size(), points, tasksByQuiz.getOrDefault(quiz.getUuid(), List.of())));
            }
        }
        return new CourseEvaluationDTO(courseUuid, rubricDtos, allCriteria, quizDtos);
    }

    // ------------------------------------------------------------ master rubrics

    private static final List<MasterRubricRequest.Level> DEFAULT_LEVELS = List.of(
            new MasterRubricRequest.Level("Not demonstrated", BigDecimal.ZERO, false),
            new MasterRubricRequest.Level("Emerging", BigDecimal.ONE, false),
            new MasterRubricRequest.Level("Developing", new BigDecimal("2"), true),
            new MasterRubricRequest.Level("Proficient", new BigDecimal("3"), true),
            new MasterRubricRequest.Level("Advanced", new BigDecimal("4"), true));

    /**
     * Makes a master rubric for the course: a draft rubric of the course's creator with its rating scale, linked
     * to the competencies it gives evidence for, so it lists in the Evaluation step and its criteria can be added
     * and linked. On a live, approved course the link lands on its draft.
     */
    public CourseEvaluationDTO createMasterRubric(UUID courseUuid, MasterRubricRequest request) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        // The creator names the live course's competencies; on a draft they are its copies.
        List<CourseLearningOutcomeCompetency> chosen = new ArrayList<>();
        for (UUID competencyUuid : new java.util.LinkedHashSet<>(request.competencyUuids())) {
            try {
                chosen.add(counterparts.competency(courseUuid, targetCourseUuid, competencyUuid));
            } catch (ResourceNotFoundException notFound) {
                throw new IllegalArgumentException("Every competency the rubric gives evidence for must be one of this course's competencies");
            }
        }
        AssessmentRubric rubric = new AssessmentRubric();
        rubric.setTitle(request.title().trim());
        rubric.setDescription(request.description() == null || request.description().isBlank() ? null : request.description().trim());
        rubric.setRubricType("performance");
        rubric.setCourseCreatorUuid(course.getCourseCreatorUuid());
        rubric.setStatus(ContentStatus.DRAFT);
        rubric.setIsActive(true);
        rubric.setIsPublic(false);
        rubric.setUsesCustomLevels(true);
        rubric.setTotalWeight(new BigDecimal("100.00"));
        rubric.setWeightUnit("percentage");
        rubric.setVersionNumber(1);
        rubric = rubricRepository.save(rubric);
        rubric.setFamilyUuid(rubric.getUuid());
        rubric = rubricRepository.saveAndFlush(rubric);
        List<MasterRubricRequest.Level> levels = request.levels() == null || request.levels().isEmpty() ? DEFAULT_LEVELS : request.levels();
        for (int index = 0; index < levels.size(); index++) {
            MasterRubricRequest.Level spec = levels.get(index);
            RubricScoringLevel level = new RubricScoringLevel();
            level.setRubricUuid(rubric.getUuid());
            level.setName(spec.name().trim());
            level.setPoints(spec.points() == null ? BigDecimal.valueOf(index) : spec.points());
            level.setLevelOrder(index + 1);
            level.setIsPassing(Boolean.TRUE.equals(spec.passing()));
            levelRepository.save(level);
        }
        for (CourseLearningOutcomeCompetency competency : chosen) {
            List<UUID> linked = new ArrayList<>(competency.getRubricUuids());
            linked.add(rubric.getUuid());
            competency.setRubricUuids(linked);
            competencyRepository.save(competency);
        }
        competencyRepository.flush();
        if (!targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Master rubric added to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
        return read(targetCourseUuid);
    }

    /**
     * Adds a criterion to one of a competency's rubrics and links it to the competency as it is made: the
     * studio's "each criterion becomes a rubric criterion". The rubric must be one the competency links and
     * not frozen. On a live, approved course the change lands on its draft.
     */
    public CourseEvaluationDTO addCompetencyCriterion(UUID courseUuid, UUID competencyUuid, CompetencyCriterionRequest request) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        CourseLearningOutcomeCompetency competency = counterparts.competency(courseUuid, targetCourseUuid, competencyUuid);
        UUID rubricUuid = request.rubricUuid();
        if (rubricUuid == null) {
            if (competency.getRubricUuids().size() != 1) {
                throw new IllegalArgumentException(competency.getRubricUuids().isEmpty()
                        ? "\"" + competency.getName() + "\" has no rubric yet; build one or use an existing rubric first"
                        : "\"" + competency.getName() + "\" links several rubrics; say which one the criterion goes into");
            }
            rubricUuid = competency.getRubricUuids().getFirst();
        } else if (!competency.getRubricUuids().contains(rubricUuid)) {
            throw new IllegalArgumentException("The rubric is not one \"" + competency.getName() + "\" links");
        }
        AssessmentRubric rubric = rubricRepository.findByUuid(rubricUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Rubric not found with UUID: " + request.rubricUuid()));
        rubricVersions.requireNoGradedWork(rubric.getUuid());
        List<RubricScoringLevel> levels = levelRepository.findByRubricUuidOrderByLevelOrder(rubric.getUuid());
        if (request.minimumLevelOrder() != null && levels.stream().noneMatch(level -> request.minimumLevelOrder().equals(level.getLevelOrder()))) {
            throw new IllegalArgumentException("The minimum rating is not one of the rubric's levels");
        }
        List<RubricCriteria> existing = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubric.getUuid());
        RubricCriteria criterion = new RubricCriteria();
        criterion.setRubricUuid(rubric.getUuid());
        criterion.setComponentName(request.name().trim());
        criterion.setObservableEvidence(request.observableEvidence() == null || request.observableEvidence().isBlank() ? null : request.observableEvidence().trim());
        criterion.setWeightPercentage(request.weightPercentage() == null ? null : request.weightPercentage().setScale(2, RoundingMode.HALF_UP));
        criterion.setMinimumLevelOrder(request.minimumLevelOrder());
        criterion.setDisplayOrder(existing.size() + 1);
        criterion = criteriaRepository.saveAndFlush(criterion);
        Set<UUID> levelUuids = levels.stream().map(RubricScoringLevel::getUuid).collect(Collectors.toSet());
        for (CompetencyCriterionRequest.Descriptor descriptor : request.descriptors() == null ? List.<CompetencyCriterionRequest.Descriptor>of() : request.descriptors()) {
            if (descriptor.levelUuid() == null || !levelUuids.contains(descriptor.levelUuid())
                    || descriptor.description() == null || descriptor.description().isBlank()) {
                continue;
            }
            scoringRepository.save(new RubricScoring(criterion.getUuid(), descriptor.levelUuid(), descriptor.description().trim()));
        }
        linkRepository.save(new RubricCriterionCompetencyLink(criterion.getUuid(), competency.getUuid(),
                (request.evidenceWeight() == null ? BigDecimal.ONE : request.evidenceWeight()).setScale(2, RoundingMode.HALF_UP),
                Boolean.TRUE.equals(request.required()),
                request.minimumPercentage() == null ? null : request.minimumPercentage().setScale(2, RoundingMode.HALF_UP), 1));
        linkRepository.flush();
        if (!targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Criterion added to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
        return read(targetCourseUuid);
    }

    /** Takes a master rubric out of the course by unlinking it from every competency; refused while a task marks against it. */
    public CourseEvaluationDTO removeMasterRubric(UUID courseUuid, UUID rubricUuid) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        CourseEvaluationDTO current = read(targetCourseUuid);
        CourseEvaluationDTO.Rubric listed = current.rubrics().stream().filter(r -> r.uuid().equals(rubricUuid)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Rubric " + rubricUuid + " is not one of this course's master rubrics"));
        if (!listed.tasks().isEmpty()) {
            throw new IllegalArgumentException("\"" + listed.title() + "\" is used by " + listed.tasks().size()
                    + (listed.tasks().size() == 1 ? " task" : " tasks") + "; change their rubric first");
        }
        for (CourseLearningOutcomeCompetency competency : competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid)) {
            if (competency.getRubricUuids().contains(rubricUuid)) {
                competency.setRubricUuids(competency.getRubricUuids().stream().filter(uuid -> !uuid.equals(rubricUuid)).collect(Collectors.toList()));
                competencyRepository.save(competency);
            }
        }
        competencyRepository.flush();
        if (!targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
        }
        return read(targetCourseUuid);
    }

    // ------------------------------------------------------------------ links

    /**
     * Replaces the competencies one criterion gives evidence for, within this course. The criterion
     * must belong to one of the course's master rubrics and every competency to the course. On a live,
     * approved course the change lands on its draft, like the outcomes.
     */
    public CourseEvaluationDTO replaceLinks(UUID courseUuid, UUID criteriaUuid, CriterionCompetencyLinksRequest request) {
        Course course = courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        RubricCriteria criterion = criteriaRepository.findByUuid(criteriaUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Rubric criterion not found with UUID: " + criteriaUuid));
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(targetCourseUuid);
        Map<UUID, CourseLearningOutcomeCompetency> byUuid = competencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        if (competencies.stream().noneMatch(c -> c.getRubricUuids().contains(criterion.getRubricUuid()))) {
            throw new IllegalArgumentException("Criterion \"" + criterion.getComponentName()
                    + "\" belongs to a rubric no competency of this course links; link the rubric to a competency first");
        }
        Set<UUID> seen = new HashSet<>();
        List<RubricCriterionCompetencyLink> rows = new ArrayList<>();
        for (int index = 0; index < request.links().size(); index++) {
            CriterionCompetencyLinksRequest.Link link = request.links().get(index);
            UUID competencyUuid;
            try {
                competencyUuid = counterparts.competency(courseUuid, targetCourseUuid, link.competencyUuid()).getUuid();
            } catch (ResourceNotFoundException notFound) {
                throw new IllegalArgumentException("Competency " + link.competencyUuid() + " is not one of this course's competencies");
            }
            if (!byUuid.containsKey(competencyUuid)) {
                throw new IllegalArgumentException("Competency " + link.competencyUuid() + " is not one of this course's competencies");
            }
            if (!seen.add(competencyUuid)) {
                throw new IllegalArgumentException("A criterion links each competency once");
            }
            rows.add(new RubricCriterionCompetencyLink(criterion.getUuid(), competencyUuid,
                    link.weight().setScale(2, RoundingMode.HALF_UP), link.isRequired(),
                    link.minimumPercentage() == null ? null : link.minimumPercentage().setScale(2, RoundingMode.HALF_UP), index + 1));
        }
        linkRepository.deleteAll(linkRepository.findByCriteriaUuidAndCompetencyUuidIn(criterion.getUuid(), byUuid.keySet()));
        linkRepository.flush();
        linkRepository.saveAll(rows);
        if (!targetCourseUuid.equals(courseUuid) && course.getParentCourseUuid() == null) {
            coursePendingEditService.submitOrRefresh(courseUuid, targetCourseUuid);
            log.info("Criterion link change to live course {} routed to draft {} for review", courseUuid, targetCourseUuid);
        }
        return read(targetCourseUuid);
    }

    // ------------------------------------------------------------------- plan

    /**
     * What choosing these criteria for the task would do: the criteria filled in (a missing weight takes
     * the criterion's master weight, scaled so the chosen criteria total 100%; a missing minimum takes the
     * master's), the task's evidence rows kept, added from the criteria's links, and removed.
     */
    @Transactional(readOnly = true)
    public CourseEvidencePlanDTO.Result plan(UUID courseUuid, UUID assessmentUuid, UUID lineItemUuid, CourseEvidencePlanDTO.Request request) {
        CourseAssessment assessment = assessmentRepository.findByUuid(assessmentUuid)
                .filter(found -> courseUuid.equals(found.getCourseUuid()))
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found with UUID: " + assessmentUuid));
        CourseAssessmentLineItem item = lineItemRepository.findByUuid(lineItemUuid)
                .filter(found -> assessment.getUuid().equals(found.getCourseAssessmentUuid()))
                .orElseThrow(() -> new ResourceNotFoundException("Line item not found with UUID: " + lineItemUuid));
        List<CourseLearningOutcomeCompetency> competencies = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid);
        Map<UUID, CourseLearningOutcomeCompetency> competenciesByUuid = competencies.stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, Function.identity()));
        Set<UUID> masterRubrics = competencies.stream().flatMap(c -> c.getRubricUuids().stream()).collect(Collectors.toSet());

        // The criteria, validated and filled in.
        Map<UUID, RubricCriteria> chosen = new LinkedHashMap<>();
        Map<UUID, CourseAssessmentLineItemCriterionDTO> requested = new LinkedHashMap<>();
        for (CourseAssessmentLineItemCriterionDTO dto : request.criteria()) {
            RubricCriteria criterion = criteriaRepository.findByUuidAndRubricUuid(dto.criteriaUuid(), dto.rubricUuid())
                    .orElseThrow(() -> new IllegalArgumentException("Criterion " + dto.criteriaUuid() + " does not belong to rubric " + dto.rubricUuid()));
            if (!masterRubrics.contains(dto.rubricUuid())) {
                throw new IllegalArgumentException("Rubric " + dto.rubricUuid() + " is not part of this course's master rubric");
            }
            if (chosen.putIfAbsent(criterion.getUuid(), criterion) != null) {
                throw new IllegalArgumentException("\"" + criterion.getComponentName() + "\" is chosen twice. Keep one.");
            }
            requested.put(criterion.getUuid(), dto);
        }
        if (chosen.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one criterion");
        }
        List<CourseAssessmentLineItemCriterionDTO> criteria = fillWeights(chosen, requested);
        List<UUID> rubricUuids = criteria.stream().map(CourseAssessmentLineItemCriterionDTO::rubricUuid).distinct().toList();

        // Evidence: keep what the task has for chosen criteria (and its task-mark rows), add the links of new criteria.
        Map<UUID, String> criterionNames = chosen.values().stream()
                .collect(Collectors.toMap(RubricCriteria::getUuid, RubricCriteria::getComponentName));
        List<CourseAssessmentLineItemEvidence> existing = lineItemEvidenceRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid());
        List<CourseAssessmentLineItemEvidenceDTO> kept = new ArrayList<>();
        List<CourseAssessmentLineItemEvidenceDTO> removed = new ArrayList<>();
        Set<String> have = new HashSet<>();
        for (CourseAssessmentLineItemEvidence row : existing) {
            CourseLearningOutcomeCompetency competency = competenciesByUuid.get(row.getCompetencyUuid());
            CourseAssessmentLineItemEvidenceDTO dto = new CourseAssessmentLineItemEvidenceDTO(row.getCompetencyUuid(),
                    competency == null ? null : competency.getName(), row.getRubricUuid(), row.getCriteriaUuid(),
                    row.getCriteriaUuid() == null ? null : criterionNames.get(row.getCriteriaUuid()), row.getEvidenceWeight(),
                    row.getCountsAsFinal(), row.getRequired(), row.getMinimumPercentage(), null);
            if (competency != null && (row.getCriteriaUuid() == null || chosen.containsKey(row.getCriteriaUuid()))) {
                kept.add(dto);
                have.add(row.getCompetencyUuid() + "|" + row.getCriteriaUuid());
            } else {
                removed.add(dto);
            }
        }
        List<CourseAssessmentLineItemEvidenceDTO> added = new ArrayList<>();
        List<String> unlinked = new ArrayList<>();
        Map<UUID, List<RubricCriterionCompetencyLink>> links = linkRepository.findByCriteriaUuidInOrderByDisplayOrderAscIdAsc(chosen.keySet()).stream()
                .filter(link -> competenciesByUuid.containsKey(link.getCompetencyUuid()))
                .collect(Collectors.groupingBy(RubricCriterionCompetencyLink::getCriteriaUuid));
        for (RubricCriteria criterion : chosen.values()) {
            boolean any = kept.stream().anyMatch(dto -> criterion.getUuid().equals(dto.criteriaUuid()));
            for (RubricCriterionCompetencyLink link : links.getOrDefault(criterion.getUuid(), List.of())) {
                if (have.add(link.getCompetencyUuid() + "|" + criterion.getUuid())) {
                    added.add(new CourseAssessmentLineItemEvidenceDTO(link.getCompetencyUuid(),
                            competenciesByUuid.get(link.getCompetencyUuid()).getName(), criterion.getRubricUuid(), criterion.getUuid(),
                            criterion.getComponentName(), link.getEvidenceWeight(), false, link.getRequired(), link.getMinimumPercentage(), null));
                }
                any = true;
            }
            if (!any) {
                unlinked.add(criterion.getComponentName());
            }
        }
        List<CourseAssessmentLineItemEvidenceDTO> evidence = new ArrayList<>(kept);
        evidence.addAll(added);
        Set<UUID> competencyUuids = evidence.stream().map(CourseAssessmentLineItemEvidenceDTO::competencyUuid)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<CourseEvidencePlanDTO.Named> namedCompetencies = competencies.stream()
                .filter(c -> competencyUuids.contains(c.getUuid()))
                .map(c -> new CourseEvidencePlanDTO.Named(c.getUuid(), c.getCode(), c.getName())).toList();
        Set<UUID> outcomeUuids = competencies.stream().filter(c -> competencyUuids.contains(c.getUuid()))
                .flatMap(c -> c.getOutcomeUuids().stream()).collect(Collectors.toSet());
        List<CourseEvidencePlanDTO.Named> namedOutcomes = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                .filter(o -> outcomeUuids.contains(o.getUuid()))
                .map(o -> new CourseEvidencePlanDTO.Named(o.getUuid(), o.getCode(), o.getDescription())).toList();
        return new CourseEvidencePlanDTO.Result(item.getUuid(), rubricUuids, criteria, kept, added, removed, evidence,
                unlinked, namedCompetencies, namedOutcomes);
    }

    /**
     * Weights the caller gave are kept; the rest share what is left in proportion to their master weights
     * (equally when none has one). The result totals 100% unless the caller's own weights already exceed it.
     */
    private static List<CourseAssessmentLineItemCriterionDTO> fillWeights(Map<UUID, RubricCriteria> chosen,
                                                                          Map<UUID, CourseAssessmentLineItemCriterionDTO> requested) {
        BigDecimal given = BigDecimal.ZERO;
        BigDecimal masterTotal = BigDecimal.ZERO;
        for (RubricCriteria criterion : chosen.values()) {
            BigDecimal weight = requested.get(criterion.getUuid()).weightPercentage();
            if (weight != null) {
                given = given.add(weight);
            } else {
                masterTotal = masterTotal.add(criterion.getWeightPercentage() == null ? BigDecimal.ONE : criterion.getWeightPercentage());
            }
        }
        BigDecimal left = ONE_HUNDRED.subtract(given).max(BigDecimal.ZERO);
        List<CourseAssessmentLineItemCriterionDTO> result = new ArrayList<>();
        BigDecimal assigned = BigDecimal.ZERO;
        List<RubricCriteria> missing = chosen.values().stream().filter(c -> requested.get(c.getUuid()).weightPercentage() == null).toList();
        int order = 0;
        for (RubricCriteria criterion : chosen.values()) {
            CourseAssessmentLineItemCriterionDTO dto = requested.get(criterion.getUuid());
            BigDecimal weight = dto.weightPercentage();
            if (weight == null) {
                boolean last = criterion == missing.get(missing.size() - 1);
                BigDecimal share = criterion.getWeightPercentage() == null ? BigDecimal.ONE : criterion.getWeightPercentage();
                weight = last ? left.subtract(assigned)
                        : masterTotal.signum() == 0 ? BigDecimal.ZERO : left.multiply(share).divide(masterTotal, 2, RoundingMode.HALF_UP);
                assigned = assigned.add(weight);
            }
            Integer minimum = dto.minimumLevelOrder() != null ? dto.minimumLevelOrder() : criterion.getMinimumLevelOrder();
            result.add(new CourseAssessmentLineItemCriterionDTO(criterion.getRubricUuid(), null, criterion.getUuid(),
                    criterion.getComponentName(), weight.setScale(2, RoundingMode.HALF_UP), minimum, ++order));
        }
        return result;
    }

    /** The competencies of a course that a criterion is linked to, as evidence defaults. */
    @Transactional(readOnly = true)
    public List<RubricCriterionCompetencyLink> linksOf(UUID criteriaUuid, Set<UUID> competencyUuids) {
        return linkRepository.findByCriteriaUuidAndCompetencyUuidIn(criteriaUuid, competencyUuids);
    }

    static boolean sameCourse(CourseLearningOutcome outcome, UUID courseUuid) {
        return Objects.equals(outcome.getCourseUuid(), courseUuid);
    }
}
