package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.dto.CourseEditDiffDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoring;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.model.AssignmentAttachment;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import apps.sarafrika.elimika.course.model.CourseCategoryMapping;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.RubricCriterionCompetencyLink;
import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.LearningDomain;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CoursePrerequisite;
import apps.sarafrika.elimika.course.model.CourseRequirement;
import apps.sarafrika.elimika.course.model.CourseSkill;
import apps.sarafrika.elimika.course.model.CourseTrainingRequirement;
import apps.sarafrika.elimika.course.model.CourseVersionSnapshot;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.LessonContent;
import apps.sarafrika.elimika.course.model.LessonPracticeActivity;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.QuizQuestion;
import apps.sarafrika.elimika.course.model.QuizQuestionOption;
import apps.sarafrika.elimika.course.repository.AssignmentAttachmentRepository;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringRepository;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseCategoryMappingRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.RubricCriterionCompetencyLinkRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CoursePrerequisiteRepository;
import apps.sarafrika.elimika.course.repository.CourseRequirementRepository;
import apps.sarafrika.elimika.course.repository.CourseSkillRepository;
import apps.sarafrika.elimika.course.repository.CourseTrainingRequirementRepository;
import apps.sarafrika.elimika.course.repository.CourseVersionSnapshotRepository;
import apps.sarafrika.elimika.course.repository.LessonContentRepository;
import apps.sarafrika.elimika.course.repository.LessonPracticeActivityRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.QuizQuestionOptionRepository;
import apps.sarafrika.elimika.course.repository.QuizQuestionRepository;
import apps.sarafrika.elimika.course.repository.QuizRepository;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.course.util.CourseRevenueShareValidator;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.AssignmentScope;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.CoursePrerequisiteType;
import apps.sarafrika.elimika.course.util.enums.PracticeActivityGrouping;
import apps.sarafrika.elimika.course.util.enums.PracticeActivityType;
import apps.sarafrika.elimika.course.util.enums.QuestionType;
import apps.sarafrika.elimika.course.util.enums.QuizScope;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.skills.spi.SkillLookupService;
import apps.sarafrika.elimika.skills.spi.SkillSummary;
import apps.sarafrika.elimika.shared.storage.util.FileUrlResolver;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Draft-over-live editing for published courses.
 * <p>
 * Cloning a course produces a shadow course row plus a copy of every authoring row beneath
 * it. Learner data (progress, attempts, submissions) and class scheduling rows are never
 * cloned — they stay bound to the live tree, which is why promotion updates live rows in
 * place rather than swapping them.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CourseDraftServiceImpl implements CourseDraftService {

    private final CourseRepository courseRepository;
    private final CourseCategoryMappingRepository mappingRepository;
    private final LessonRepository lessonRepository;
    private final LessonContentRepository lessonContentRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizQuestionOptionRepository quizQuestionOptionRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentAttachmentRepository assignmentAttachmentRepository;
    private final LessonPracticeActivityRepository practiceActivityRepository;
    private final CourseAssessmentRepository assessmentRepository;
    private final CourseAssessmentLineItemRepository lineItemRepository;
    private final CourseAssessmentLineItemCriterionRepository lineItemCriterionRepository;
    private final CourseRequirementRepository requirementRepository;
    private final CourseTrainingRequirementRepository trainingRequirementRepository;
    private final CoursePrerequisiteRepository prerequisiteRepository;
    private final CourseLearningOutcomeRepository learningOutcomeRepository;
    private final CourseLearningOutcomeCompetencyRepository learningOutcomeCompetencyRepository;
    private final RubricCriterionCompetencyLinkRepository criterionLinkRepository;
    private final CourseAssessmentLineItemEvidenceRepository lineItemEvidenceRepository;
    private final SkillLookupService skillLookupService;
    private final CourseSkillRepository courseSkillRepository;
    private final AssessmentRubricRepository assessmentRubricRepository;
    private final RubricCriteriaRepository rubricCriteriaRepository;
    private final RubricScoringLevelRepository rubricScoringLevelRepository;
    private final RubricScoringRepository rubricScoringRepository;
    private final CourseVersionSnapshotRepository snapshotRepository;
    private final ObjectMapper objectMapper;

    private static final String COURSE_NOT_FOUND = "Course not found with UUID: %s";
    private static final String DRAFT_NOT_FOUND = "No open draft edit for course: %s";

    /**
     * Shape of the JSON in {@code course_version_snapshots.snapshot}.
     * <p>
     * 1 — the original tree. Carried no quiz answer options, no assignment attachments, no
     * practice activities, and dropped the scoring columns from quizzes and questions, so a
     * v1 row records roughly half a course and cannot be restored from.
     * 2 — every content column of every table beneath the course, rubric pointers included.
     * Rubric bodies were still referenced rather than embedded.
     * 3 — referenced rubrics embedded by value under {@code rubrics}: the rubric, its criteria,
     * its scoring levels and the matrix cells between them. Rubrics are shared library objects, so
     * a pointer alone could not say what a learner was actually graded against once the rubric was
     * edited.
     * 4 — structured prerequisites under {@code prerequisites}. Restoring an older row leaves the
     * course's current prerequisites alone rather than clearing them.
     * 5 — learning outcomes under {@code learning_outcomes}, each with its competency and rubric list;
     * the rubrics they link are embedded under {@code rubrics} too. Restoring an older row leaves the
     * course's current outcomes alone.
     * 6 — an outcome's competencies as rows under {@code competencies}, each with its skill and rubric
     * list. A v5 outcome's own {@code skill_uuid} and {@code rubric_uuids} are read as its one competency.
     * 7 — competencies carry the creator's {@code name}; {@code skill_uuid} is optional. Restoring a v6
     * row names each competency after its skill.
     * 8 — line items carry their task-specific {@code criteria} (rubric, criterion, weight). Older rows
     * restore with no selection, i.e. every criterion equally weighted.
     * 9 — competencies carry their attainment rules (threshold, minimum qualifying tasks, aggregation,
     * required/final/wallet flags) and line items their competency {@code evidence} rows, each naming
     * its competency by outcome position and name so a restore can re-point it. Older rows restore
     * with default rules and no evidence.
     * 10 — outcomes carry {@code code}, {@code learning_domain}, {@code conditions} and
     * {@code performance_standard}; competencies are a root list under {@code competencies}, each with
     * {@code code}, {@code description}, {@code level} and the {@code outcome_codes} it serves; evidence
     * names its competency by name alone. A v9 competency nested under an outcome restores as a course
     * competency serving that outcome, same-named rows under several outcomes merging into one.
     * 11 — competencies carry their criteria's default evidence links ({@code criteria_links}: rubric,
     * criterion, weight, required, minimum), line item criteria their {@code minimum_level_order} and
     * evidence rows {@code required} and {@code minimum_percentage}. Rubric snapshots carry each
     * criterion's observable evidence, master weight and minimum rating.
     * 12 — components carry their pass mark, must-pass, reassessment, missing-work, optional-work and
     * exemption rules; line items their classification (formative, required, final assessment,
     * reassessment, academic-only with reason, cumulative with reason and earlier outcome codes,
     * delivery context, expected minutes).
     * <p>
     * Rows written before this field existed have no {@code schema_version} key at all; read
     * an absent key as 1.
     */
    static final int SNAPSHOT_SCHEMA_VERSION = 13;

    // ---------------------------------------------------------------- open / find

    @Override
    public Course openDraft(UUID liveCourseUuid) {
        Course live = findCourse(liveCourseUuid);

        Optional<Course> existing = courseRepository.findByParentCourseUuid(liveCourseUuid);
        if (existing.isPresent()) {
            return existing.get();
        }

        Course draft = new Course();
        copyCourseFields(live, draft);
        draft.setCourseCreatorUuid(live.getCourseCreatorUuid());
        draft.setParentCourseUuid(live.getUuid());
        // A draft is DRAFT/inactive/unapproved, which is exactly what the existing catalogue
        // filters exclude — no new conditions are needed to hide it from learners.
        draft.setStatus(ContentStatus.DRAFT);
        draft.setActive(false);
        draft.setAdminApproved(false);
        draft = courseRepository.save(draft);

        cloneCategories(live.getUuid(), draft.getUuid());
        ContentIdMap clonedContent = cloneLessonTree(live.getUuid(), draft.getUuid(), CloneMode.DRAFT);
        Map<UUID, UUID> clonedItems = cloneAssessments(live.getUuid(), draft.getUuid(), clonedContent, CloneMode.DRAFT);
        cloneRequirements(live.getUuid(), draft.getUuid(), CloneMode.DRAFT);
        cloneTrainingRequirements(live.getUuid(), draft.getUuid(), CloneMode.DRAFT);
        clonePrerequisites(live.getUuid(), draft.getUuid());
        OutcomeIds draftIds = cloneLearningOutcomes(live.getUuid(), draft.getUuid());
        copyLineItemEvidence(clonedItems, draftIds.competencies());
        remapLessonPlans(draft.getUuid(), draftIds);

        log.info("Opened draft {} for live course {}", draft.getUuid(), liveCourseUuid);
        return draft;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Course> findDraft(UUID liveCourseUuid) {
        return courseRepository.findByParentCourseUuid(liveCourseUuid);
    }

    // ---------------------------------------------------------------- duplicate

    @Override
    public Course duplicate(UUID sourceCourseUuid, String name, String courseCode) {
        Course source = findCourse(sourceCourseUuid);
        if (source.getParentCourseUuid() != null) {
            // A shadow draft is an edit of another course, not a course of its own.
            throw new ResourceNotFoundException(String.format(COURSE_NOT_FOUND, sourceCourseUuid));
        }

        Course copy = new Course();
        copyCourseFields(source, copy);
        copy.setName(name);
        copy.setCourseCode(courseCode);
        copy.setCourseCreatorUuid(source.getCourseCreatorUuid());
        copy.setStatus(ContentStatus.DRAFT);
        copy.setActive(false);
        copy.setAdminApproved(false);
        // Media stays with the source; the creator uploads fresh media for the copy.
        copy.setThumbnailUrl(null);
        copy.setBannerUrl(null);
        copy.setIntroVideoUrl(null);
        copy = courseRepository.save(copy);

        cloneCategories(source.getUuid(), copy.getUuid());
        ContentIdMap clonedContent = cloneLessonTree(source.getUuid(), copy.getUuid(), CloneMode.COPY);
        Map<UUID, UUID> copiedItems = cloneAssessments(source.getUuid(), copy.getUuid(), clonedContent, CloneMode.COPY);
        cloneRequirements(source.getUuid(), copy.getUuid(), CloneMode.COPY);
        cloneTrainingRequirements(source.getUuid(), copy.getUuid(), CloneMode.COPY);
        clonePrerequisites(source.getUuid(), copy.getUuid());
        OutcomeIds copyIds = cloneLearningOutcomes(source.getUuid(), copy.getUuid());
        copyLineItemEvidence(copiedItems, copyIds.competencies());
        remapLessonPlans(copy.getUuid(), copyIds);
        cloneSkills(source.getUuid(), copy.getUuid());

        log.info("Duplicated course {} as new draft course {}", sourceCourseUuid, copy.getUuid());
        return copy;
    }

    // ---------------------------------------------------------------- promote

    @Override
    public void promote(UUID liveCourseUuid, UUID pendingEditUuid) {
        Course live = findCourse(liveCourseUuid);
        Course draft = courseRepository.findByParentCourseUuid(liveCourseUuid)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(DRAFT_NOT_FOUND, liveCourseUuid)));

        copyCourseFields(draft, live);
        CourseRevenueShareValidator.validate(live);
        courseRepository.save(live);

        promoteCategories(draft.getUuid(), live.getUuid());
        ContentIdMap promotedContent = promoteLessons(draft.getUuid(), live.getUuid());
        Map<UUID, UUID> promotedItems = promoteAssessments(draft.getUuid(), live.getUuid(), promotedContent);
        promoteRequirements(draft.getUuid(), live.getUuid());
        promoteTrainingRequirements(draft.getUuid(), live.getUuid());
        promotePrerequisites(draft.getUuid(), live.getUuid());
        OutcomeIds liveIds = promoteLearningOutcomes(draft.getUuid(), live.getUuid());
        copyLineItemEvidence(promotedItems, liveIds.competencies());
        remapLessonPlans(live.getUuid(), liveIds);

        // Snapshot the resulting live tree before the draft goes away, so the version
        // history records what actually went live rather than what was proposed.
        writeSnapshot(live.getUuid(), pendingEditUuid);

        courseRepository.delete(draft);
        log.info("Promoted draft {} onto live course {}", draft.getUuid(), liveCourseUuid);
    }

    @Override
    public void discard(UUID liveCourseUuid) {
        courseRepository.findByParentCourseUuid(liveCourseUuid).ifPresent(draft -> {
            courseRepository.delete(draft);
            log.info("Discarded draft {} for live course {}; live course untouched", draft.getUuid(), liveCourseUuid);
        });
    }

    // ---------------------------------------------------------------- cloning

    /**
     * {@code DRAFT} builds a shadow edit: every row links back to its source so promotion can
     * update the live rows in place, and files are shared because the draft replaces the live tree.
     * {@code COPY} builds an independent course: no source links, no stored files (media, uploaded
     * lesson files, assignment attachments), no class-specific rows, and lessons removed from the
     * source left behind.
     */
    private enum CloneMode { DRAFT, COPY }

    private void cloneCategories(UUID liveCourseUuid, UUID draftCourseUuid) {
        for (CourseCategoryMapping mapping : mappingRepository.findByCourseUuid(liveCourseUuid)) {
            CourseCategoryMapping copy = new CourseCategoryMapping();
            copy.setCourseUuid(draftCourseUuid);
            copy.setCategoryUuid(mapping.getCategoryUuid());
            mappingRepository.save(copy);
        }
    }

    private ContentIdMap cloneLessonTree(UUID liveCourseUuid, UUID draftCourseUuid, CloneMode mode) {
        ContentIdMap clonedContent = new ContentIdMap();
        for (Lesson liveLesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(liveCourseUuid)) {
            if (mode == CloneMode.COPY && isRemovedLesson(liveLesson)) {
                continue;
            }
            Lesson draftLesson = new Lesson();
            copyLessonFields(liveLesson, draftLesson);
            draftLesson.setCourseUuid(draftCourseUuid);
            if (mode == CloneMode.DRAFT) {
                draftLesson.setSourceLessonUuid(liveLesson.getUuid());
            } else {
                // A new course's lessons start unpublished, like any lesson a creator adds.
                draftLesson.setStatus(ContentStatus.DRAFT);
                draftLesson.setActive(false);
            }
            draftLesson = lessonRepository.save(draftLesson);
            clonedContent.lessons().put(liveLesson.getUuid(), draftLesson.getUuid());

            cloneLessonContent(liveLesson.getUuid(), draftLesson.getUuid(), mode);
            cloneQuizzes(liveLesson.getUuid(), draftLesson.getUuid(), clonedContent, mode);
            cloneAssignments(liveLesson.getUuid(), draftLesson.getUuid(), clonedContent, mode);
            clonePracticeActivities(liveLesson.getUuid(), draftLesson.getUuid());
        }
        return clonedContent;
    }

    /** A published lesson that was later deactivated: removed from the course, kept only for learner history. */
    private static boolean isRemovedLesson(Lesson lesson) {
        return lesson.getStatus() != ContentStatus.DRAFT && !Boolean.TRUE.equals(lesson.getActive());
    }

    private void cloneLessonContent(UUID liveLessonUuid, UUID draftLessonUuid, CloneMode mode) {
        for (LessonContent liveContent : lessonContentRepository.findByLessonUuidOrderByDisplayOrderAsc(liveLessonUuid)) {
            // A copy never shares stored files with its source: deleting either side would delete the file.
            // Text and external links are copied; uploaded files are left for the creator to re-upload.
            if (mode == CloneMode.COPY && FileUrlResolver.toKey(liveContent.getFileUrl()) != null) {
                continue;
            }
            LessonContent copy = new LessonContent();
            copyContentFields(liveContent, copy);
            copy.setLessonUuid(draftLessonUuid);
            if (mode == CloneMode.DRAFT) {
                copy.setSourceContentUuid(liveContent.getUuid());
            }
            lessonContentRepository.save(copy);
        }
    }

    private void cloneQuizzes(UUID liveLessonUuid, UUID draftLessonUuid, ContentIdMap clonedContent, CloneMode mode) {
        for (Quiz liveQuiz : quizRepository.findByLessonUuid(liveLessonUuid)) {
            if (mode == CloneMode.COPY && liveQuiz.getScope() == QuizScope.CLASS_CLONE) {
                continue;
            }
            Quiz draftQuiz = new Quiz();
            copyQuizFields(liveQuiz, draftQuiz);
            draftQuiz.setLessonUuid(draftLessonUuid);
            if (mode == CloneMode.DRAFT) {
                draftQuiz.setSourceQuizUuid(liveQuiz.getUuid());
            }
            draftQuiz = quizRepository.save(draftQuiz);
            clonedContent.quizzes().put(liveQuiz.getUuid(), draftQuiz.getUuid());

            for (QuizQuestion liveQuestion : quizQuestionRepository.findByQuizUuidOrderByDisplayOrderAsc(liveQuiz.getUuid())) {
                QuizQuestion draftQuestion = new QuizQuestion();
                copyQuestionFields(liveQuestion, draftQuestion);
                draftQuestion.setQuizUuid(draftQuiz.getUuid());
                if (mode == CloneMode.DRAFT) {
                    draftQuestion.setSourceQuestionUuid(liveQuestion.getUuid());
                }
                draftQuestion = quizQuestionRepository.save(draftQuestion);

                for (QuizQuestionOption liveOption :
                        quizQuestionOptionRepository.findByQuestionUuidOrderByDisplayOrderAsc(liveQuestion.getUuid())) {
                    QuizQuestionOption draftOption = new QuizQuestionOption();
                    copyOptionFields(liveOption, draftOption);
                    draftOption.setQuestionUuid(draftQuestion.getUuid());
                    if (mode == CloneMode.DRAFT) {
                        draftOption.setSourceOptionUuid(liveOption.getUuid());
                    }
                    quizQuestionOptionRepository.save(draftOption);
                }
            }
        }
    }

    private void cloneAssignments(UUID liveLessonUuid, UUID draftLessonUuid, ContentIdMap clonedContent, CloneMode mode) {
        for (Assignment liveAssignment : assignmentRepository.findByLessonUuid(liveLessonUuid)) {
            if (mode == CloneMode.COPY && liveAssignment.getScope() == AssignmentScope.CLASS_CLONE) {
                continue;
            }
            Assignment draftAssignment = new Assignment();
            copyAssignmentFields(liveAssignment, draftAssignment);
            draftAssignment.setLessonUuid(draftLessonUuid);
            if (mode == CloneMode.DRAFT) {
                draftAssignment.setSourceAssignmentUuid(liveAssignment.getUuid());
            }
            draftAssignment = assignmentRepository.save(draftAssignment);
            clonedContent.assignments().put(liveAssignment.getUuid(), draftAssignment.getUuid());

            // Attachments carry no learner references, so they are copied wholesale and
            // replaced wholesale on promotion. They are stored files, so a copy leaves them out.
            if (mode == CloneMode.COPY) {
                continue;
            }
            for (AssignmentAttachment liveAttachment :
                    assignmentAttachmentRepository.findByAssignmentUuid(liveAssignment.getUuid())) {
                AssignmentAttachment copy = new AssignmentAttachment();
                copyAttachmentFields(liveAttachment, copy);
                copy.setAssignmentUuid(draftAssignment.getUuid());
                assignmentAttachmentRepository.save(copy);
            }
        }
    }

    private void clonePracticeActivities(UUID liveLessonUuid, UUID draftLessonUuid) {
        for (LessonPracticeActivity liveActivity :
                practiceActivityRepository.findByLessonUuidOrderByDisplayOrderAsc(liveLessonUuid)) {
            LessonPracticeActivity copy = new LessonPracticeActivity();
            copyPracticeActivityFields(liveActivity, copy);
            copy.setLessonUuid(draftLessonUuid);
            practiceActivityRepository.save(copy);
        }
    }

    /** Clones the components and their line items; returns source line item → clone. */
    private Map<UUID, UUID> cloneAssessments(UUID liveCourseUuid, UUID draftCourseUuid, ContentIdMap clonedContent, CloneMode mode) {
        Map<UUID, UUID> items = new LinkedHashMap<>();
        for (CourseAssessment liveAssessment :
                assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(liveCourseUuid)) {
            CourseAssessment draftAssessment = new CourseAssessment();
            copyAssessmentFields(liveAssessment, draftAssessment);
            draftAssessment.setCourseUuid(draftCourseUuid);
            if (mode == CloneMode.DRAFT) {
                draftAssessment.setSourceAssessmentUuid(liveAssessment.getUuid());
            }
            draftAssessment = assessmentRepository.save(draftAssessment);

            for (CourseAssessmentLineItem liveItem :
                    lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(liveAssessment.getUuid())) {
                // Line items bound to a class's scheduled instance belong to that class, not the course.
                if (mode == CloneMode.COPY && liveItem.getScheduledInstanceUuid() != null) {
                    continue;
                }
                CourseAssessmentLineItem draftItem = new CourseAssessmentLineItem();
                copyLineItemFields(liveItem, draftItem, clonedContent);
                draftItem.setCourseAssessmentUuid(draftAssessment.getUuid());
                if (mode == CloneMode.DRAFT) {
                    draftItem.setSourceLineItemUuid(liveItem.getUuid());
                }
                draftItem = lineItemRepository.save(draftItem);
                copyLineItemCriteria(liveItem.getUuid(), draftItem.getUuid());
                items.put(liveItem.getUuid(), draftItem.getUuid());
            }
        }
        return items;
    }

    private void cloneRequirements(UUID liveCourseUuid, UUID draftCourseUuid, CloneMode mode) {
        for (CourseRequirement live : requirementRepository.findByCourseUuid(liveCourseUuid)) {
            CourseRequirement copy = new CourseRequirement();
            copyRequirementFields(live, copy);
            copy.setCourseUuid(draftCourseUuid);
            if (mode == CloneMode.DRAFT) {
                copy.setSourceRequirementUuid(live.getUuid());
            }
            requirementRepository.save(copy);
        }
    }

    private void cloneTrainingRequirements(UUID liveCourseUuid, UUID draftCourseUuid, CloneMode mode) {
        for (CourseTrainingRequirement live : trainingRequirementRepository.findByCourseUuid(liveCourseUuid)) {
            CourseTrainingRequirement copy = new CourseTrainingRequirement();
            copyTrainingRequirementFields(live, copy);
            copy.setCourseUuid(draftCourseUuid);
            if (mode == CloneMode.DRAFT) {
                copy.setSourceRequirementUuid(live.getUuid());
            }
            trainingRequirementRepository.save(copy);
        }
    }

    private void clonePrerequisites(UUID liveCourseUuid, UUID draftCourseUuid) {
        for (CoursePrerequisite live : prerequisiteRepository.findByCourseUuidOrderByIdAsc(liveCourseUuid)) {
            prerequisiteRepository.save(new CoursePrerequisite(
                    draftCourseUuid, live.getPrerequisiteCourseUuid(), Boolean.TRUE.equals(live.getIsMandatory())));
        }
    }

    /** Source outcome and competency uuids → their counterparts on another course. */
    private record OutcomeIds(Map<UUID, UUID> outcomes, Map<UUID, UUID> competencies) {
    }

    /**
     * Re-points every lesson plan of a course at that course's competencies and outcomes after they were
     * copied under new uuids. A plan entry with no counterpart (its competency was deleted) is dropped.
     */
    private void remapLessonPlans(UUID courseUuid, OutcomeIds ids) {
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid)) {
            List<UUID> competencies = remap(lesson.getPlannedCompetencyUuids(), ids.competencies());
            List<UUID> outcomes = remap(lesson.getPlannedOutcomeUuids(), ids.outcomes());
            if (!competencies.equals(lesson.getPlannedCompetencyUuids()) || !outcomes.equals(lesson.getPlannedOutcomeUuids())) {
                lesson.setPlannedCompetencyUuids(new ArrayList<>(competencies));
                lesson.setPlannedOutcomeUuids(new ArrayList<>(outcomes));
                lessonRepository.save(lesson);
            }
        }
    }

    private static List<UUID> remap(List<UUID> uuids, Map<UUID, UUID> counterparts) {
        if (uuids == null || uuids.isEmpty()) {
            return List.of();
        }
        return uuids.stream().map(uuid -> counterparts.containsValue(uuid) ? uuid : counterparts.get(uuid))
                .filter(Objects::nonNull).distinct().toList();
    }

    /** Clones the outcomes and the competencies; returns both maps of source → clone. */
    private OutcomeIds cloneLearningOutcomes(UUID sourceCourseUuid, UUID targetCourseUuid) {
        Map<UUID, UUID> outcomes = new LinkedHashMap<>();
        for (CourseLearningOutcome outcome :
                learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(sourceCourseUuid)) {
            CourseLearningOutcome copy = learningOutcomeRepository.save(outcome.copyTo(targetCourseUuid));
            outcomes.put(outcome.getUuid(), copy.getUuid());
        }
        return new OutcomeIds(outcomes, cloneCompetencies(sourceCourseUuid, targetCourseUuid, outcomes));
    }

    /** Copies the source course's competencies onto the target, re-pointed at the target's outcomes. */
    private Map<UUID, UUID> cloneCompetencies(UUID sourceCourseUuid, UUID targetCourseUuid, Map<UUID, UUID> outcomes) {
        Map<UUID, UUID> competencies = new LinkedHashMap<>();
        for (CourseLearningOutcomeCompetency competency :
                learningOutcomeCompetencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(sourceCourseUuid)) {
            CourseLearningOutcomeCompetency copy = learningOutcomeCompetencyRepository.save(competency.copyTo(targetCourseUuid, outcomes));
            competencies.put(competency.getUuid(), copy.getUuid());
        }
        // The criteria's default evidence links name competencies, so they are copied with them.
        if (!competencies.isEmpty()) {
            for (RubricCriterionCompetencyLink link : criterionLinkRepository.findByCompetencyUuidInOrderByDisplayOrderAscIdAsc(competencies.keySet())) {
                criterionLinkRepository.save(link.copyTo(link.getCriteriaUuid(), competencies.get(link.getCompetencyUuid())));
            }
        }
        return competencies;
    }

    /**
     * Copies each source task's competency evidence onto its counterpart, re-pointed at the counterpart
     * competencies. Runs after the outcomes are copied, since the evidence refers to them.
     */
    private void copyLineItemEvidence(Map<UUID, UUID> lineItems, Map<UUID, UUID> competencies) {
        for (Map.Entry<UUID, UUID> entry : lineItems.entrySet()) {
            lineItemEvidenceRepository.deleteByLineItemUuid(entry.getValue());
            lineItemEvidenceRepository.flush();
            for (CourseAssessmentLineItemEvidence row :
                    lineItemEvidenceRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(entry.getKey())) {
                UUID competencyUuid = competencies.get(row.getCompetencyUuid());
                if (competencyUuid != null) {
                    lineItemEvidenceRepository.save(row.copyTo(entry.getValue(), competencyUuid));
                }
            }
        }
    }

    /** Only a duplicate needs this: skill tags are not part of the draft-over-live tree. */
    private void cloneSkills(UUID sourceCourseUuid, UUID targetCourseUuid) {
        for (CourseSkill skill : courseSkillRepository.findByCourseUuidOrderByWeightDescIdAsc(sourceCourseUuid)) {
            courseSkillRepository.save(new CourseSkill(
                    targetCourseUuid, skill.getSkillUuid(), skill.getLevel(), skill.getWeight()));
        }
    }

    // ---------------------------------------------------------------- promotion

    private void promoteCategories(UUID draftCourseUuid, UUID liveCourseUuid) {
        Set<UUID> desired = mappingRepository.findByCourseUuid(draftCourseUuid).stream()
                .map(CourseCategoryMapping::getCategoryUuid)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<CourseCategoryMapping> current = mappingRepository.findByCourseUuid(liveCourseUuid);
        Set<UUID> currentUuids = current.stream()
                .map(CourseCategoryMapping::getCategoryUuid)
                .collect(Collectors.toSet());

        // Category mappings carry no learner data, so they can be reconciled by delete/insert.
        current.stream()
                .filter(m -> !desired.contains(m.getCategoryUuid()))
                .forEach(mappingRepository::delete);

        desired.stream()
                .filter(categoryUuid -> !currentUuids.contains(categoryUuid))
                .forEach(categoryUuid -> {
                    CourseCategoryMapping mapping = new CourseCategoryMapping();
                    mapping.setCourseUuid(liveCourseUuid);
                    mapping.setCategoryUuid(categoryUuid);
                    mappingRepository.save(mapping);
                });
    }

    /**
     * Reconciles the live lesson tree against the draft. Never deletes: a lesson the edit
     * removed is deactivated instead, because lesson_progress and content_progress reference
     * these rows with RESTRICT and learners keep their completion history.
     */
    private ContentIdMap promoteLessons(UUID draftCourseUuid, UUID liveCourseUuid) {
        ContentIdMap promotedContent = new ContentIdMap();
        List<Lesson> draftLessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draftCourseUuid);
        Map<UUID, Lesson> liveLessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(liveCourseUuid).stream()
                .collect(Collectors.toMap(Lesson::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();

        for (Lesson draftLesson : draftLessons) {
            Lesson target = draftLesson.getSourceLessonUuid() == null
                    ? null
                    : liveLessons.get(draftLesson.getSourceLessonUuid());

            if (target == null) {
                target = new Lesson();
                target.setCourseUuid(liveCourseUuid);
            }
            copyLessonFields(draftLesson, target);
            target.setCourseUuid(liveCourseUuid);
            target.setSourceLessonUuid(null);
            target = lessonRepository.save(target);
            retained.add(target.getUuid());
            promotedContent.lessons().put(draftLesson.getUuid(), target.getUuid());

            promoteContent(draftLesson.getUuid(), target.getUuid());
            promoteQuizzes(draftLesson.getUuid(), target.getUuid(), promotedContent);
            promoteAssignments(draftLesson.getUuid(), target.getUuid(), promotedContent);
            promotePracticeActivities(draftLesson.getUuid(), target.getUuid());
        }

        deactivateRemoved(liveLessons.values(), retained);
        return promotedContent;
    }

    private void deactivateRemoved(Iterable<Lesson> liveLessons, Set<UUID> retained) {
        for (Lesson liveLesson : liveLessons) {
            if (!retained.contains(liveLesson.getUuid()) && !Boolean.FALSE.equals(liveLesson.getActive())) {
                liveLesson.setActive(false);
                lessonRepository.save(liveLesson);
                log.debug("Deactivated lesson {} removed by an approved edit", liveLesson.getUuid());
            }
        }
    }

    private void promoteContent(UUID draftLessonUuid, UUID liveLessonUuid) {
        List<LessonContent> draftContent = lessonContentRepository.findByLessonUuidOrderByDisplayOrderAsc(draftLessonUuid);
        Map<UUID, LessonContent> liveContent =
                lessonContentRepository.findByLessonUuidOrderByDisplayOrderAsc(liveLessonUuid).stream()
                        .collect(Collectors.toMap(LessonContent::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (LessonContent draft : draftContent) {
            LessonContent target = draft.getSourceContentUuid() == null
                    ? null
                    : liveContent.get(draft.getSourceContentUuid());
            if (target == null) {
                target = new LessonContent();
            }
            copyContentFields(draft, target);
            target.setLessonUuid(liveLessonUuid);
            target.setSourceContentUuid(null);
            target = lessonContentRepository.save(target);
            retained.add(target.getUuid());
        }

        // content_progress references lesson_contents with RESTRICT, so removed content is
        // marked not-required and moved out of the way rather than deleted.
        liveContent.values().stream()
                .filter(c -> !retained.contains(c.getUuid()))
                .forEach(c -> {
                    c.setIsRequired(false);
                    c.setDisplayOrder(Integer.MAX_VALUE);
                    lessonContentRepository.save(c);
                });
    }

    private void promoteQuizzes(UUID draftLessonUuid, UUID liveLessonUuid, ContentIdMap promotedContent) {
        List<Quiz> draftQuizzes = quizRepository.findByLessonUuid(draftLessonUuid);
        Map<UUID, Quiz> liveQuizzes = quizRepository.findByLessonUuid(liveLessonUuid).stream()
                .collect(Collectors.toMap(Quiz::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (Quiz draft : draftQuizzes) {
            Quiz target = draft.getSourceQuizUuid() == null ? null : liveQuizzes.get(draft.getSourceQuizUuid());
            if (target == null) {
                target = new Quiz();
            }
            copyQuizFields(draft, target);
            target.setLessonUuid(liveLessonUuid);
            target.setSourceQuizUuid(null);
            target = quizRepository.save(target);
            retained.add(target.getUuid());
            promotedContent.quizzes().put(draft.getUuid(), target.getUuid());

            promoteQuestions(draft.getUuid(), target.getUuid());
        }

        liveQuizzes.values().stream()
                .filter(q -> !retained.contains(q.getUuid()) && !Boolean.FALSE.equals(q.getActive()))
                .forEach(q -> {
                    q.setActive(false);
                    quizRepository.save(q);
                });
    }

    private void promoteQuestions(UUID draftQuizUuid, UUID liveQuizUuid) {
        List<QuizQuestion> draftQuestions = quizQuestionRepository.findByQuizUuidOrderByDisplayOrderAsc(draftQuizUuid);
        Map<UUID, QuizQuestion> liveQuestions = quizQuestionRepository.findByQuizUuidOrderByDisplayOrderAsc(liveQuizUuid).stream()
                .collect(Collectors.toMap(QuizQuestion::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (QuizQuestion draft : draftQuestions) {
            QuizQuestion target = draft.getSourceQuestionUuid() == null
                    ? null
                    : liveQuestions.get(draft.getSourceQuestionUuid());
            if (target == null) {
                target = new QuizQuestion();
            }
            copyQuestionFields(draft, target);
            target.setQuizUuid(liveQuizUuid);
            target.setSourceQuestionUuid(null);
            target = quizQuestionRepository.save(target);
            retained.add(target.getUuid());

            promoteOptions(draft.getUuid(), target.getUuid());
        }

        // quiz_responses reference questions, so a removed question is pushed to the end of
        // the order rather than deleted.
        liveQuestions.values().stream()
                .filter(q -> !retained.contains(q.getUuid()))
                .forEach(q -> {
                    q.setDisplayOrder(Integer.MAX_VALUE);
                    quizQuestionRepository.save(q);
                });
    }

    private void promoteOptions(UUID draftQuestionUuid, UUID liveQuestionUuid) {
        List<QuizQuestionOption> draftOptions =
                quizQuestionOptionRepository.findByQuestionUuidOrderByDisplayOrderAsc(draftQuestionUuid);
        Map<UUID, QuizQuestionOption> liveOptions =
                quizQuestionOptionRepository.findByQuestionUuidOrderByDisplayOrderAsc(liveQuestionUuid).stream()
                        .collect(Collectors.toMap(QuizQuestionOption::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        for (QuizQuestionOption draft : draftOptions) {
            QuizQuestionOption target = draft.getSourceOptionUuid() == null
                    ? null
                    : liveOptions.get(draft.getSourceOptionUuid());
            if (target == null) {
                target = new QuizQuestionOption();
            }
            copyOptionFields(draft, target);
            target.setQuestionUuid(liveQuestionUuid);
            target.setSourceOptionUuid(null);
            quizQuestionOptionRepository.save(target);
        }
    }

    private void promoteAssignments(UUID draftLessonUuid, UUID liveLessonUuid, ContentIdMap promotedContent) {
        List<Assignment> draftAssignments = assignmentRepository.findByLessonUuid(draftLessonUuid);
        Map<UUID, Assignment> liveAssignments = assignmentRepository.findByLessonUuid(liveLessonUuid).stream()
                .collect(Collectors.toMap(Assignment::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (Assignment draft : draftAssignments) {
            Assignment target = draft.getSourceAssignmentUuid() == null
                    ? null
                    : liveAssignments.get(draft.getSourceAssignmentUuid());
            if (target == null) {
                target = new Assignment();
            }
            copyAssignmentFields(draft, target);
            target.setLessonUuid(liveLessonUuid);
            target.setSourceAssignmentUuid(null);
            target = assignmentRepository.save(target);
            retained.add(target.getUuid());
            promotedContent.assignments().put(draft.getUuid(), target.getUuid());

            replaceAttachments(draft.getUuid(), target.getUuid());
        }

        // assignment_submissions reference assignments, so a removed assignment is
        // unpublished rather than deleted.
        liveAssignments.values().stream()
                .filter(a -> !retained.contains(a.getUuid()) && !Boolean.FALSE.equals(a.getIsPublished()))
                .forEach(a -> {
                    a.setIsPublished(false);
                    assignmentRepository.save(a);
                });
    }

    private void replaceAttachments(UUID draftAssignmentUuid, UUID liveAssignmentUuid) {
        assignmentAttachmentRepository.findByAssignmentUuid(liveAssignmentUuid)
                .forEach(assignmentAttachmentRepository::delete);
        for (AssignmentAttachment draft : assignmentAttachmentRepository.findByAssignmentUuid(draftAssignmentUuid)) {
            AssignmentAttachment copy = new AssignmentAttachment();
            copyAttachmentFields(draft, copy);
            copy.setAssignmentUuid(liveAssignmentUuid);
            assignmentAttachmentRepository.save(copy);
        }
    }

    private void promotePracticeActivities(UUID draftLessonUuid, UUID liveLessonUuid) {
        practiceActivityRepository.findByLessonUuidOrderByDisplayOrderAsc(liveLessonUuid)
                .forEach(practiceActivityRepository::delete);
        for (LessonPracticeActivity draft : practiceActivityRepository.findByLessonUuidOrderByDisplayOrderAsc(draftLessonUuid)) {
            LessonPracticeActivity copy = new LessonPracticeActivity();
            copyPracticeActivityFields(draft, copy);
            copy.setLessonUuid(liveLessonUuid);
            practiceActivityRepository.save(copy);
        }
    }

    /**
     * Reconciles assessments and their line items in place. Like lessons, removed rows are
     * deactivated rather than deleted because assessment and line-item scores reference them.
     */
    /** Promotes the components and their line items; returns draft line item → live. */
    private Map<UUID, UUID> promoteAssessments(UUID draftCourseUuid, UUID liveCourseUuid, ContentIdMap promotedContent) {
        Map<UUID, UUID> items = new LinkedHashMap<>();
        List<CourseAssessment> draftAssessments =
                assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(draftCourseUuid);
        Map<UUID, CourseAssessment> liveAssessments =
                assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(liveCourseUuid).stream()
                        .collect(Collectors.toMap(CourseAssessment::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (CourseAssessment draft : draftAssessments) {
            CourseAssessment target = draft.getSourceAssessmentUuid() == null
                    ? null
                    : liveAssessments.get(draft.getSourceAssessmentUuid());
            if (target == null) {
                target = new CourseAssessment();
            }
            copyAssessmentFields(draft, target);
            target.setCourseUuid(liveCourseUuid);
            target.setSourceAssessmentUuid(null);
            target = assessmentRepository.save(target);
            retained.add(target.getUuid());

            items.putAll(promoteLineItems(draft.getUuid(), target.getUuid(), promotedContent));
        }

        liveAssessments.values().stream()
                .filter(a -> !retained.contains(a.getUuid()) && !Boolean.FALSE.equals(a.getActive()))
                .forEach(a -> {
                    a.setActive(false);
                    assessmentRepository.save(a);
                });
        return items;
    }

    private Map<UUID, UUID> promoteLineItems(UUID draftAssessmentUuid, UUID liveAssessmentUuid, ContentIdMap promotedContent) {
        Map<UUID, UUID> items = new LinkedHashMap<>();
        List<CourseAssessmentLineItem> draftItems =
                lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(draftAssessmentUuid);
        Map<UUID, CourseAssessmentLineItem> liveItems =
                lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(liveAssessmentUuid).stream()
                        .collect(Collectors.toMap(CourseAssessmentLineItem::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (CourseAssessmentLineItem draft : draftItems) {
            CourseAssessmentLineItem target = draft.getSourceLineItemUuid() == null
                    ? null
                    : liveItems.get(draft.getSourceLineItemUuid());
            if (target == null) {
                target = new CourseAssessmentLineItem();
            }
            copyLineItemFields(draft, target, promotedContent);
            target.setCourseAssessmentUuid(liveAssessmentUuid);
            target.setSourceLineItemUuid(null);
            target = lineItemRepository.save(target);
            // The selection carries no learner data: replace the live rows with the draft's.
            lineItemCriterionRepository.deleteByLineItemUuid(target.getUuid());
            lineItemCriterionRepository.flush();
            copyLineItemCriteria(draft.getUuid(), target.getUuid());
            retained.add(target.getUuid());
            items.put(draft.getUuid(), target.getUuid());
        }

        liveItems.values().stream()
                .filter(i -> !retained.contains(i.getUuid()) && !Boolean.FALSE.equals(i.getActive()))
                .forEach(i -> {
                    i.setActive(false);
                    lineItemRepository.save(i);
                });
        return items;
    }

    /**
     * Requirements carry no learner data, so a removed one is hard-deleted. Matched ones are
     * updated in place by source link, preserving their uuids, and new ones are inserted.
     */
    private void promoteRequirements(UUID draftCourseUuid, UUID liveCourseUuid) {
        List<CourseRequirement> draftReqs = requirementRepository.findByCourseUuid(draftCourseUuid);
        Map<UUID, CourseRequirement> liveReqs = requirementRepository.findByCourseUuid(liveCourseUuid).stream()
                .collect(Collectors.toMap(CourseRequirement::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        for (CourseRequirement draft : draftReqs) {
            CourseRequirement target = draft.getSourceRequirementUuid() == null
                    ? null
                    : liveReqs.get(draft.getSourceRequirementUuid());
            if (target == null) {
                target = new CourseRequirement();
            }
            copyRequirementFields(draft, target);
            target.setCourseUuid(liveCourseUuid);
            target.setSourceRequirementUuid(null);
            target = requirementRepository.save(target);
            retained.add(target.getUuid());
        }
        liveReqs.values().stream()
                .filter(r -> !retained.contains(r.getUuid()))
                .forEach(requirementRepository::delete);
    }

    private void promoteTrainingRequirements(UUID draftCourseUuid, UUID liveCourseUuid) {
        List<CourseTrainingRequirement> draftReqs = trainingRequirementRepository.findByCourseUuid(draftCourseUuid);
        Map<UUID, CourseTrainingRequirement> liveReqs =
                trainingRequirementRepository.findByCourseUuid(liveCourseUuid).stream()
                        .collect(Collectors.toMap(CourseTrainingRequirement::getUuid, Function.identity(), (a, b) -> a, HashMap::new));

        Set<UUID> retained = new LinkedHashSet<>();
        List<CourseTrainingRequirement> promoted = new ArrayList<>();
        // Linked rows first, so an unlinked copy of the same requirement matches a row that is
        // already being kept rather than being inserted beside it.
        List<CourseTrainingRequirement> ordered = new ArrayList<>(draftReqs);
        ordered.sort(Comparator.comparing(r -> r.getSourceRequirementUuid() == null));
        for (CourseTrainingRequirement draft : ordered) {
            // The same requirement twice in one draft (a re-submitted add) is published once.
            if (promoted.stream().anyMatch(kept -> CourseTrainingRequirementServiceImpl.sameRequirement(kept, draft))) {
                continue;
            }
            CourseTrainingRequirement target = draft.getSourceRequirementUuid() == null
                    ? null
                    : liveReqs.get(draft.getSourceRequirementUuid());
            if (target == null) {
                // An unlinked row that repeats a live requirement reuses that row instead of adding
                // a second copy of it (and keeps its uuid, which application answers reference).
                target = liveReqs.values().stream()
                        .filter(live -> !retained.contains(live.getUuid()))
                        .filter(live -> CourseTrainingRequirementServiceImpl.sameRequirement(live, draft))
                        .findFirst()
                        .orElseGet(CourseTrainingRequirement::new);
            }
            copyTrainingRequirementFields(draft, target);
            target.setCourseUuid(liveCourseUuid);
            target.setSourceRequirementUuid(null);
            target = trainingRequirementRepository.save(target);
            retained.add(target.getUuid());
            promoted.add(target);
        }
        liveReqs.values().stream()
                .filter(r -> !retained.contains(r.getUuid()))
                .forEach(trainingRequirementRepository::delete);
    }

    /**
     * Prerequisites carry no learner data and are identified by the pair, so they reconcile by
     * prerequisite uuid: kept pairs keep their row, removed ones are deleted, new ones inserted.
     * <p>
     * The cycle check runs again here because it ran against the live graph when the draft was
     * edited, and another course's edit may have been promoted since.
     */
    private void promotePrerequisites(UUID draftCourseUuid, UUID liveCourseUuid) {
        Map<UUID, Boolean> desired = new LinkedHashMap<>();
        prerequisiteRepository.findByCourseUuidOrderByIdAsc(draftCourseUuid)
                .forEach(p -> desired.put(p.getPrerequisiteCourseUuid(), Boolean.TRUE.equals(p.getIsMandatory())));
        if (!desired.isEmpty() && prerequisiteRepository.reaches(desired.keySet(), liveCourseUuid)) {
            throw new IllegalStateException("Course " + liveCourseUuid + " cannot be promoted: its prerequisites "
                    + "now form a cycle with another course. Edit the prerequisites and resubmit.");
        }

        Map<UUID, CoursePrerequisite> current = new HashMap<>();
        for (CoursePrerequisite live : prerequisiteRepository.findByCourseUuidOrderByIdAsc(liveCourseUuid)) {
            if (desired.containsKey(live.getPrerequisiteCourseUuid())) {
                current.put(live.getPrerequisiteCourseUuid(), live);
            } else {
                prerequisiteRepository.delete(live);
            }
        }
        prerequisiteRepository.flush();
        desired.forEach((prerequisiteUuid, mandatory) -> {
            CoursePrerequisite row = current.get(prerequisiteUuid);
            if (row == null) {
                prerequisiteRepository.save(new CoursePrerequisite(liveCourseUuid, prerequisiteUuid, mandatory));
            } else if (!mandatory.equals(row.getIsMandatory())) {
                row.setIsMandatory(mandatory);
                prerequisiteRepository.save(row);
            }
        });
    }

    /**
     * Outcomes carry no learner data and nothing points at them, so the live list is simply replaced by
     * the draft's, row for row in display order, reusing live rows to keep their uuids where it can.
     */
    /** Promotes the outcomes and competencies; returns draft competency → live competency. */
    private OutcomeIds promoteLearningOutcomes(UUID draftCourseUuid, UUID liveCourseUuid) {
        Map<UUID, UUID> outcomes = new LinkedHashMap<>();
        List<CourseLearningOutcome> desired =
                learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(draftCourseUuid);
        List<CourseLearningOutcome> current =
                learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(liveCourseUuid);
        for (int index = 0; index < desired.size(); index++) {
            CourseLearningOutcome source = desired.get(index);
            CourseLearningOutcome target = index < current.size() ? current.get(index) : source.copyTo(liveCourseUuid);
            target.setDescription(source.getDescription());
            target.setDisplayOrder(source.getDisplayOrder());
            target = learningOutcomeRepository.save(target);
            outcomes.put(source.getUuid(), target.getUuid());
        }
        if (current.size() > desired.size()) {
            learningOutcomeRepository.deleteAll(current.subList(desired.size(), current.size()));
        }
        // Competencies carry no learner data: replace the live rows outright, then re-point the evidence (cascade-deleted) below.
        learningOutcomeCompetencyRepository.deleteAll(
                learningOutcomeCompetencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(liveCourseUuid));
        learningOutcomeCompetencyRepository.flush();
        return new OutcomeIds(outcomes, cloneCompetencies(draftCourseUuid, liveCourseUuid, outcomes));
    }

    // ---------------------------------------------------------------- restore

    /**
     * {@inheritDoc}
     * <p>
     * Implemented as clone-then-replace rather than as a diff. {@link #openDraft} already knows how
     * to produce a draft course row, so restore borrows it and then throws the cloned children away
     * and rebuilds them from the snapshot. A draft has no learner data hanging off it — that is the
     * whole point of the shadow row — so wiping its children costs nothing, and rebuilding from one
     * source is far easier to reason about than reconciling two trees field by field.
     */
    @Override
    public Course restore(UUID liveCourseUuid, Integer versionNumber) {
        CourseVersionSnapshot version = snapshotRepository
                .findByCourseUuidAndVersionNumber(liveCourseUuid, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Course %s has no version %s", liveCourseUuid, versionNumber)));

        // Refuse rather than overwrite. An open draft is somebody's unfinished work, and restoring
        // over it would destroy an edit that was never reviewed or rejected.
        if (courseRepository.findByParentCourseUuid(liveCourseUuid).isPresent()) {
            throw new IllegalStateException(
                    "Course " + liveCourseUuid + " already has an open edit. Promote or discard it before "
                            + "restoring version " + versionNumber + ".");
        }

        Course draft = openDraft(liveCourseUuid);
        JsonNode tree = version.getSnapshot();

        wipeDraftChildren(draft.getUuid());
        applyCourseNode(draft, tree.path("course"));
        courseRepository.save(draft);

        restoreCategories(draft.getUuid(), tree.path("category_uuids"));
        restoreLessons(draft.getUuid(), liveCourseUuid, tree.path("lessons"));
        // Outcomes before assessments: a task's competency evidence refers to the restored competencies.
        if (tree.has("learning_outcomes")) {
            restoreLearningOutcomes(draft.getUuid(), tree);
        }
        restoreLessonPlans(draft.getUuid(), tree.path("lessons"));
        restoreAssessments(draft.getUuid(), liveCourseUuid, tree.path("assessments"));
        restoreRequirements(draft.getUuid(), tree.path("requirements"));
        restoreTrainingRequirements(draft.getUuid(), tree.path("training_requirements"));
        if (tree.has("prerequisites")) {
            restorePrerequisites(draft.getUuid(), liveCourseUuid, tree.path("prerequisites"));
        }

        log.info("Restored course {} version {} into draft {}", liveCourseUuid, versionNumber, draft.getUuid());
        return draft;
    }

    /**
     * Everything {@link #openDraft} cloned, removed so the snapshot can be laid down cleanly.
     * Deleting a draft lesson cascades to its content, quizzes, assignments and practice activities.
     */
    private void wipeDraftChildren(UUID draftCourseUuid) {
        // Assessments go first: their line items reference the draft's quizzes and assignments,
        // which the lesson delete would otherwise try to cascade away underneath them.
        assessmentRepository.deleteAll(assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(draftCourseUuid));
        assessmentRepository.flush();
        lessonRepository.deleteAll(lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draftCourseUuid));
        requirementRepository.deleteAll(requirementRepository.findByCourseUuid(draftCourseUuid));
        trainingRequirementRepository.deleteAll(trainingRequirementRepository.findByCourseUuid(draftCourseUuid));
        mappingRepository.deleteAll(mappingRepository.findByCourseUuid(draftCourseUuid));
    }

    private void applyCourseNode(Course draft, JsonNode node) {
        draft.setName(text(node, "name"));
        draft.setDescription(text(node, "description"));
        draft.setObjectives(text(node, "objectives"));
        draft.setPrerequisites(text(node, "prerequisites"));
        // Snapshots taken before the field existed keep the draft's current value.
        String prerequisiteType = text(node, "prerequisite_type");
        if (prerequisiteType != null) {
            draft.setPrerequisiteType(CoursePrerequisiteType.fromValue(prerequisiteType));
        }
        draft.setDifficultyUuid(uuid(node, "difficulty_uuid"));
        draft.setCourseCode(text(node, "course_code"));
        draft.setPassMark(decimal(node, "pass_mark"));
        draft.setDurationHours(integer(node, "duration_hours"));
        draft.setDurationMinutes(integer(node, "duration_minutes"));
        draft.setClassLimit(integer(node, "class_limit"));
        draft.setPrice(decimal(node, "price"));
        draft.setMinimumTrainingFee(decimal(node, "minimum_training_fee"));
        draft.setCreatorSharePercentage(decimal(node, "creator_share_percentage"));
        draft.setInstructorSharePercentage(decimal(node, "instructor_share_percentage"));
        draft.setRevenueShareNotes(text(node, "revenue_share_notes"));
        draft.setAgeLowerLimit(integer(node, "age_lower_limit"));
        draft.setAgeUpperLimit(integer(node, "age_upper_limit"));
        draft.setThumbnailUrl(text(node, "thumbnail_url"));
        draft.setBannerUrl(text(node, "banner_url"));
        draft.setIntroVideoUrl(text(node, "intro_video_url"));
        // Snapshots taken before the studio's details fields existed simply leave them empty.
        draft.setCourseType(apps.sarafrika.elimika.course.util.enums.CourseType.fromValue(text(node, "course_type")));
        draft.setTargetAudience(text(node, "target_audience"));
        draft.setInstructorRequirements(text(node, "instructor_requirements"));
        draft.setCertification(text(node, "certification"));
        draft.setGoverningBody(text(node, "governing_body"));
        draft.setVisibility(apps.sarafrika.elimika.course.util.enums.CourseVisibility.fromValue(text(node, "visibility")));
        draft.setLicensingTerms(text(node, "licensing_terms"));
    }

    private void restoreCategories(UUID draftCourseUuid, JsonNode categories) {
        for (JsonNode category : categories) {
            UUID categoryUuid = parseUuid(category.asString(null));
            if (categoryUuid == null) {
                continue;
            }
            CourseCategoryMapping mapping = new CourseCategoryMapping();
            mapping.setCourseUuid(draftCourseUuid);
            mapping.setCategoryUuid(categoryUuid);
            mappingRepository.save(mapping);
        }
    }

    private void restoreLessons(UUID draftCourseUuid, UUID liveCourseUuid, JsonNode lessons) {
        Set<UUID> liveLessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(liveCourseUuid).stream()
                .map(Lesson::getUuid)
                .collect(Collectors.toSet());

        for (JsonNode node : lessons) {
            Lesson lesson = new Lesson();
            lesson.setCourseUuid(draftCourseUuid);
            lesson.setLessonNumber(integer(node, "lesson_number"));
            lesson.setTitle(text(node, "title"));
            lesson.setDescription(text(node, "description"));
            lesson.setLearningObjectives(text(node, "learning_objectives"));
            lesson.setStatus(contentStatus(node, "status"));
            lesson.setActive(bool(node, "active"));
            lesson.setSourceLessonUuid(liveLink(node, liveLessons));
            // Snapshots before the lesson plan leave it empty; the links are resolved once outcomes are back.
            lesson.setOutcomeRationale(text(node, "outcome_rationale"));
            lesson.setAssessmentExempt(Boolean.TRUE.equals(bool(node, "assessment_exempt")));
            lesson.setExemptionReason(text(node, "exemption_reason"));
            Lesson saved = lessonRepository.save(lesson);

            restoreContent(saved.getUuid(), node.path("content"));
            restoreQuizzes(saved.getUuid(), node.path("quizzes"));
            restoreAssignments(saved.getUuid(), node.path("assignments"));
            restorePracticeActivities(saved.getUuid(), node.path("practice_activities"));
        }
    }

    /** Lays the snapshot's lesson plans back on the restored lessons, naming competencies by name and outcomes by code. */
    private void restoreLessonPlans(UUID draftCourseUuid, JsonNode lessons) {
        Map<String, UUID> competencies = competencyKeys(draftCourseUuid);
        Map<String, UUID> outcomes = learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(draftCourseUuid).stream()
                .filter(outcome -> outcome.getCode() != null)
                .collect(Collectors.toMap(outcome -> outcome.getCode().trim().toUpperCase(java.util.Locale.ROOT), CourseLearningOutcome::getUuid, (a, b) -> a));
        Map<Integer, JsonNode> byNumber = new HashMap<>();
        for (JsonNode node : lessons) {
            Integer number = integer(node, "lesson_number");
            if (number != null) {
                byNumber.putIfAbsent(number, node);
            }
        }
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draftCourseUuid)) {
            JsonNode node = byNumber.get(lesson.getLessonNumber());
            if (node == null) {
                continue;
            }
            List<UUID> planned = new ArrayList<>();
            node.path("planned_competency_names").forEach(name -> {
                UUID uuid = competencies.get(competencyKey(name.isNull() ? null : name.asString(null)));
                if (uuid != null && !planned.contains(uuid)) {
                    planned.add(uuid);
                }
            });
            List<UUID> extra = new ArrayList<>();
            node.path("planned_outcome_codes").forEach(code -> {
                String value = code.isNull() ? null : code.asString(null);
                UUID uuid = value == null ? null : outcomes.get(value.trim().toUpperCase(java.util.Locale.ROOT));
                if (uuid != null && !extra.contains(uuid)) {
                    extra.add(uuid);
                }
            });
            lesson.setPlannedCompetencyUuids(planned);
            lesson.setPlannedOutcomeUuids(extra);
            lessonRepository.save(lesson);
        }
    }

    private void restoreContent(UUID draftLessonUuid, JsonNode items) {
        for (JsonNode node : items) {
            LessonContent content = new LessonContent();
            content.setLessonUuid(draftLessonUuid);
            content.setContentTypeUuid(uuid(node, "content_type_uuid"));
            content.setTitle(text(node, "title"));
            content.setDescription(text(node, "description"));
            content.setContentText(text(node, "content_text"));
            content.setFileUrl(text(node, "file_url"));
            content.setFileSizeBytes(longOf(node, "file_size_bytes"));
            content.setMimeType(text(node, "mime_type"));
            content.setDisplayOrder(integer(node, "display_order"));
            content.setIsRequired(bool(node, "is_required"));
            content.setSourceContentUuid(uuid(node, "uuid"));
            lessonContentRepository.save(content);
        }
    }

    private void restoreQuizzes(UUID draftLessonUuid, JsonNode quizzes) {
        for (JsonNode node : quizzes) {
            Quiz quiz = new Quiz();
            quiz.setLessonUuid(draftLessonUuid);
            quiz.setTitle(text(node, "title"));
            quiz.setDescription(text(node, "description"));
            quiz.setInstructions(text(node, "instructions"));
            quiz.setTimeLimitMinutes(integer(node, "time_limit_minutes"));
            quiz.setAttemptsAllowed(integer(node, "attempts_allowed"));
            quiz.setPassingScore(decimal(node, "passing_score"));
            quiz.setRubricUuid(uuid(node, "rubric_uuid"));
            quiz.setStatus(contentStatus(node, "status"));
            quiz.setActive(bool(node, "active"));
            String scope = text(node, "scope");
            if (scope != null) {
                quiz.setScope(QuizScope.fromValue(scope));
            }
            quiz.setSourceQuizUuid(uuid(node, "uuid"));
            Quiz saved = quizRepository.save(quiz);

            for (JsonNode questionNode : node.path("questions")) {
                QuizQuestion question = new QuizQuestion();
                question.setQuizUuid(saved.getUuid());
                question.setQuestionText(text(questionNode, "question_text"));
                String type = text(questionNode, "question_type");
                if (type != null) {
                    question.setQuestionType(QuestionType.fromValue(type));
                }
                question.setPoints(decimal(questionNode, "points"));
                question.setDisplayOrder(integer(questionNode, "display_order"));
                question.setSourceQuestionUuid(uuid(questionNode, "uuid"));
                QuizQuestion savedQuestion = quizQuestionRepository.save(question);

                for (JsonNode optionNode : questionNode.path("options")) {
                    QuizQuestionOption option = new QuizQuestionOption();
                    option.setQuestionUuid(savedQuestion.getUuid());
                    option.setOptionText(text(optionNode, "option_text"));
                    option.setIsCorrect(bool(optionNode, "is_correct"));
                    Integer order = integer(optionNode, "display_order");
                    if (order != null) {
                        option.setDisplayOrder(order);
                    }
                    option.setSourceOptionUuid(uuid(optionNode, "uuid"));
                    quizQuestionOptionRepository.save(option);
                }
            }
        }
    }

    private void restoreAssignments(UUID draftLessonUuid, JsonNode assignments) {
        for (JsonNode node : assignments) {
            Assignment assignment = new Assignment();
            assignment.setLessonUuid(draftLessonUuid);
            assignment.setTitle(text(node, "title"));
            assignment.setDescription(text(node, "description"));
            assignment.setInstructions(text(node, "instructions"));
            String due = text(node, "due_date");
            if (due != null) {
                assignment.setDueDate(LocalDateTime.parse(due));
            }
            assignment.setRubricUuid(uuid(node, "rubric_uuid"));
            BigDecimal maxPoints = decimal(node, "max_points");
            if (maxPoints != null) {
                assignment.setMaxPoints(maxPoints);
            }
            String scope = text(node, "scope");
            if (scope != null) {
                assignment.setScope(AssignmentScope.fromValue(scope));
            }
            assignment.setSubmissionTypes(strings(node, "submission_types"));
            assignment.setIsPublished(bool(node, "is_published"));
            assignment.setSourceAssignmentUuid(uuid(node, "uuid"));
            Assignment saved = assignmentRepository.save(assignment);

            for (JsonNode attachmentNode : node.path("attachments")) {
                AssignmentAttachment attachment = new AssignmentAttachment();
                attachment.setAssignmentUuid(saved.getUuid());
                attachment.setOriginalFilename(text(attachmentNode, "original_filename"));
                attachment.setStoredFilename(text(attachmentNode, "stored_filename"));
                attachment.setFileUrl(text(attachmentNode, "file_url"));
                attachment.setFileSizeBytes(longOf(attachmentNode, "file_size_bytes"));
                attachment.setMimeType(text(attachmentNode, "mime_type"));
                assignmentAttachmentRepository.save(attachment);
            }
        }
    }

    private void restorePracticeActivities(UUID draftLessonUuid, JsonNode activities) {
        for (JsonNode node : activities) {
            LessonPracticeActivity activity = new LessonPracticeActivity();
            activity.setLessonUuid(draftLessonUuid);
            activity.setTitle(text(node, "title"));
            activity.setInstructions(text(node, "instructions"));
            String type = text(node, "activity_type");
            if (type != null) {
                activity.setActivityType(PracticeActivityType.fromValue(type));
            }
            String grouping = text(node, "grouping");
            if (grouping != null) {
                activity.setGrouping(PracticeActivityGrouping.fromValue(grouping));
            }
            activity.setEstimatedMinutes(integer(node, "estimated_minutes"));
            activity.setExpectedOutput(text(node, "expected_output"));
            activity.setMaterials(strings(node, "materials"));
            activity.setDisplayOrder(integer(node, "display_order"));
            activity.setStatus(contentStatus(node, "status"));
            activity.setActive(bool(node, "active"));
            practiceActivityRepository.save(activity);
        }
    }

    /** Restores older snapshots too: a missing item type falls back to the linked quiz or assignment, then manual. */
    private void restoreAssessments(UUID draftCourseUuid, UUID liveCourseUuid, JsonNode assessments) {
        ContentIdMap restoredContent = restoredContentIds(draftCourseUuid);
        Map<String, UUID> competencyKeys = competencyKeys(draftCourseUuid);
        for (JsonNode node : assessments) {
            CourseAssessment assessment = new CourseAssessment();
            assessment.setCourseUuid(draftCourseUuid);
            assessment.setTitle(text(node, "title"));
            assessment.setAssessmentType(text(node, "assessment_type"));
            assessment.setDescription(text(node, "description"));
            assessment.setWeightPercentage(decimal(node, "weight_percentage"));
            String aggregation = text(node, "aggregation_strategy");
            if (aggregation != null) {
                assessment.setAggregationStrategy(CourseAssessmentAggregationStrategy.fromValue(aggregation));
            }
            Boolean syncAttendance = bool(node, "sync_class_attendance");
            if (syncAttendance != null) {
                assessment.setSyncClassAttendance(syncAttendance);
            }
            Boolean required = bool(node, "is_required");
            if (required != null) {
                assessment.setIsRequired(required);
            }
            Boolean perLesson = bool(node, "per_lesson");
            if (perLesson != null) {
                assessment.setPerLesson(perLesson);
            }
            assessment.setRubricUuids(rubricUuids(node));
            assessment.setActive(bool(node, "active"));
            // v12 structure fields; an older row keeps the entity defaults.
            if (node.has("must_pass")) {
                assessment.setPassMarkPercentage(decimal(node, "pass_mark_percentage"));
                assessment.setMustPass(Boolean.TRUE.equals(bool(node, "must_pass")));
                assessment.setAllowReassessment(!Boolean.FALSE.equals(bool(node, "allow_reassessment")));
                MissingWorkRule missing = MissingWorkRule.fromValue(text(node, "missing_work"));
                assessment.setMissingWork(missing == null ? MissingWorkRule.INHERIT : missing);
                OptionalWorkRule optional = OptionalWorkRule.fromValue(text(node, "optional_work"));
                assessment.setOptionalWork(optional == null ? OptionalWorkRule.INHERIT : optional);
                assessment.setCanBeExempted(!Boolean.FALSE.equals(bool(node, "can_be_exempted")));
            }
            CourseAssessment saved = assessmentRepository.save(assessment);

            for (JsonNode itemNode : node.path("line_items")) {
                CourseAssessmentLineItem item = new CourseAssessmentLineItem();
                item.setCourseAssessmentUuid(saved.getUuid());
                item.setTitle(text(itemNode, "title"));
                item.setDescription(text(itemNode, "description"));
                item.setQuizUuid(restoredContent.quiz(uuid(itemNode, "quiz_uuid")));
                item.setAssignmentUuid(restoredContent.assignment(uuid(itemNode, "assignment_uuid")));
                Integer lessonNumber = integer(itemNode, "lesson_number");
                item.setLessonUuid(lessonNumber == null ? null : restoredContent.lessons().get(lessonKey(lessonNumber)));
                item.setItemType(restoredItemType(text(itemNode, "item_type"), item));
                item.setMaxScore(decimal(itemNode, "max_score"));
                item.setWeightPercentage(decimal(itemNode, "weight_percentage"));
                String dueAt = text(itemNode, "due_at");
                item.setDueAt(dueAt == null ? null : LocalDateTime.parse(dueAt));
                item.setPassMarkPercentage(decimal(itemNode, "pass_mark_percentage"));
                item.setMandatoryPass(Boolean.TRUE.equals(bool(itemNode, "mandatory_pass")));
                if (itemNode.has("formative")) {
                    item.setFormative(Boolean.TRUE.equals(bool(itemNode, "formative")));
                    item.setRequired(!Boolean.FALSE.equals(bool(itemNode, "required")));
                    item.setFinalAssessment(Boolean.TRUE.equals(bool(itemNode, "final_assessment")));
                    item.setAllowReassessment(!Boolean.FALSE.equals(bool(itemNode, "allow_reassessment")));
                    item.setAcademicOnly(Boolean.TRUE.equals(bool(itemNode, "academic_only")));
                    item.setAcademicOnlyReason(text(itemNode, "academic_only_reason"));
                    item.setCumulative(Boolean.TRUE.equals(bool(itemNode, "cumulative")));
                    item.setCumulativeReason(text(itemNode, "cumulative_reason"));
                    List<UUID> cumulativeOutcomes = new ArrayList<>();
                    for (JsonNode code : itemNode.path("cumulative_outcome_codes")) {
                        learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(draftCourseUuid).stream()
                                .filter(outcome -> Objects.equals(outcome.getCode(), text(code))).findFirst()
                                .ifPresent(outcome -> cumulativeOutcomes.add(outcome.getUuid()));
                    }
                    item.setCumulativeOutcomeUuids(cumulativeOutcomes);
                    TaskDeliveryContext delivery = TaskDeliveryContext.fromValue(text(itemNode, "delivery_context"));
                    item.setDeliveryContext(delivery == null ? TaskDeliveryContext.INDEPENDENT : delivery);
                    item.setExpectedMinutes(integer(itemNode, "expected_minutes"));
                    item.setInstructions(text(itemNode, "instructions"));
                    item.setSubmissionType(TaskSubmissionType.fromValue(text(itemNode, "submission_type")));
                    item.setResources(text(itemNode, "resources"));
                }
                item.setDisplayOrder(integer(itemNode, "display_order"));
                item.setRubricUuids(rubricUuids(itemNode));
                item.setActive(bool(itemNode, "active"));
                item = lineItemRepository.save(item);
                // A criterion deleted since the snapshot is dropped from the selection rather than failing the restore.
                int order = 0;
                for (JsonNode cn : itemNode.path("criteria")) {
                    UUID rubricUuid = uuid(cn, "rubric_uuid");
                    UUID criteriaUuid = uuid(cn, "criteria_uuid");
                    if (rubricUuid == null || criteriaUuid == null
                            || rubricCriteriaRepository.findByUuidAndRubricUuid(criteriaUuid, rubricUuid).isEmpty()) {
                        continue;
                    }
                    lineItemCriterionRepository.save(new CourseAssessmentLineItemCriterion(
                            item.getUuid(), rubricUuid, criteriaUuid, decimal(cn, "weight_percentage"), ++order,
                            integer(cn, "minimum_level_order")));
                }
                // Evidence names its competency by outcome position and name; one that no longer exists is dropped.
                int evidenceOrder = 0;
                for (JsonNode en : itemNode.path("evidence")) {
                    UUID competencyUuid = competencyKeys.get(competencyKey(text(en, "competency_name")));
                    UUID rubricUuid = uuid(en, "rubric_uuid");
                    UUID criteriaUuid = uuid(en, "criteria_uuid");
                    if (competencyUuid == null || (criteriaUuid != null && (rubricUuid == null
                            || rubricCriteriaRepository.findByUuidAndRubricUuid(criteriaUuid, rubricUuid).isEmpty()))) {
                        continue;
                    }
                    BigDecimal weight = decimal(en, "evidence_weight");
                    lineItemEvidenceRepository.save(new CourseAssessmentLineItemEvidence(item.getUuid(), competencyUuid,
                            criteriaUuid == null ? null : rubricUuid, criteriaUuid, weight == null ? BigDecimal.ONE : weight,
                            Boolean.TRUE.equals(bool(en, "counts_as_final")), ++evidenceOrder,
                            Boolean.TRUE.equals(bool(en, "required")), decimal(en, "minimum_percentage")));
                }
            }
        }
    }

    /** Maps the uuids a snapshot recorded for quizzes and assignments onto the restored draft rows. */
    private ContentIdMap restoredContentIds(UUID draftCourseUuid) {
        ContentIdMap restoredContent = new ContentIdMap();
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draftCourseUuid)) {
            restoredContent.lessons().put(lessonKey(lesson.getLessonNumber()), lesson.getUuid());
            for (Quiz quiz : quizRepository.findByLessonUuid(lesson.getUuid())) {
                if (quiz.getSourceQuizUuid() != null) {
                    restoredContent.quizzes().put(quiz.getSourceQuizUuid(), quiz.getUuid());
                }
            }
            for (Assignment assignment : assignmentRepository.findByLessonUuid(lesson.getUuid())) {
                if (assignment.getSourceAssignmentUuid() != null) {
                    restoredContent.assignments().put(assignment.getSourceAssignmentUuid(), assignment.getUuid());
                }
            }
        }
        return restoredContent;
    }

    /** Restored lessons are keyed by number, since a snapshot's lesson uuids may no longer exist. */
    private static UUID lessonKey(Integer lessonNumber) {
        return new UUID(0L, lessonNumber == null ? 0L : lessonNumber);
    }

    private static CourseAssessmentLineItemType restoredItemType(String recorded, CourseAssessmentLineItem item) {
        if (recorded != null) {
            return CourseAssessmentLineItemType.fromValue(recorded);
        }
        if (item.getQuizUuid() != null) {
            return CourseAssessmentLineItemType.QUIZ;
        }
        if (item.getAssignmentUuid() != null) {
            return CourseAssessmentLineItemType.ASSIGNMENT;
        }
        return CourseAssessmentLineItemType.MANUAL;
    }

    private void restoreRequirements(UUID draftCourseUuid, JsonNode requirements) {
        for (JsonNode node : requirements) {
            CourseRequirement requirement = new CourseRequirement();
            requirement.setCourseUuid(draftCourseUuid);
            requirement.setRequirementText(text(node, "requirement_text"));
            requirement.setIsMandatory(bool(node, "is_mandatory"));
            requirementRepository.save(requirement);
        }
    }

    /**
     * Replaces the draft's cloned prerequisites with the snapshot's. A prior course deleted since, or
     * the course itself, is skipped: the foreign key would refuse the first, the check the second.
     */
    private void restorePrerequisites(UUID draftCourseUuid, UUID liveCourseUuid, JsonNode prerequisites) {
        prerequisiteRepository.deleteAll(prerequisiteRepository.findByCourseUuidOrderByIdAsc(draftCourseUuid));
        prerequisiteRepository.flush();
        Set<UUID> seen = new HashSet<>();
        for (JsonNode node : prerequisites) {
            UUID prerequisiteUuid = uuid(node, "prerequisite_course_uuid");
            if (prerequisiteUuid == null || prerequisiteUuid.equals(liveCourseUuid) || !seen.add(prerequisiteUuid)
                    || courseRepository.findByUuid(prerequisiteUuid).isEmpty()) {
                continue;
            }
            prerequisiteRepository.save(new CoursePrerequisite(
                    draftCourseUuid, prerequisiteUuid, !Boolean.FALSE.equals(bool(node, "is_mandatory"))));
        }
    }

    /** The course's competencies keyed by name (unique within a course), the identity a snapshot records for evidence. */
    private Map<String, UUID> competencyKeys(UUID courseUuid) {
        Map<String, UUID> keys = new HashMap<>();
        for (CourseLearningOutcomeCompetency competency :
                learningOutcomeCompetencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid)) {
            keys.put(competencyKey(competency.getName()), competency.getUuid());
        }
        return keys;
    }

    private static String competencyKey(String name) {
        return name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Replaces the draft's cloned outcomes and competencies with the snapshot's. A rubric deleted since
     * is dropped from its competency rather than failing the restore; a v6 competency takes its skill's
     * name. Before v10 competencies sat under their outcome: those are read as course competencies
     * serving that outcome, and rows of the same name under several outcomes become one.
     */
    private void restoreLearningOutcomes(UUID draftCourseUuid, JsonNode tree) {
        JsonNode outcomes = tree.path("learning_outcomes");
        learningOutcomeCompetencyRepository.deleteAll(
                learningOutcomeCompetencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(draftCourseUuid));
        learningOutcomeRepository.deleteAll(
                learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(draftCourseUuid));
        learningOutcomeRepository.flush();
        // Competency specs: v10 at the root naming outcomes by code, older ones nested under each outcome.
        List<JsonNode> competencyNodes = new ArrayList<>();
        Map<JsonNode, List<String>> outcomeCodesOf = new java.util.IdentityHashMap<>();
        Set<UUID> snapshotSkills = new HashSet<>();
        CourseLearningOutcomeServiceImpl.Codes outcomeCodes = new CourseLearningOutcomeServiceImpl.Codes(
                CourseLearningOutcomeServiceImpl.OUTCOME_CODE, List.of());
        Map<String, CourseLearningOutcome> byCode = new LinkedHashMap<>();
        int displayOrder = 0;
        for (JsonNode node : outcomes) {
            String description = text(node, "description");
            if (description == null || description.isBlank()) {
                continue;
            }
            String code = text(node, "code");
            if (code == null || code.isBlank() || byCode.containsKey(code)) {
                code = outcomeCodes.take();
            }
            CourseLearningOutcome outcome = new CourseLearningOutcome(draftCourseUuid, code, description, ++displayOrder);
            outcome.setLearningDomain(LearningDomain.fromValue(text(node, "learning_domain")));
            outcome.setConditions(text(node, "conditions"));
            outcome.setPerformanceStandard(text(node, "performance_standard"));
            outcome = learningOutcomeRepository.save(outcome);
            byCode.put(code, outcome);
            for (JsonNode competencyNode : competencyNodes(node)) {
                competencyNodes.add(competencyNode);
                outcomeCodesOf.put(competencyNode, List.of(code));
            }
        }
        for (JsonNode competencyNode : tree.path("competencies")) {
            competencyNodes.add(competencyNode);
            List<String> codes = new ArrayList<>();
            competencyNode.path("outcome_codes").forEach(c -> codes.add(text(c)));
            outcomeCodesOf.put(competencyNode, codes);
        }
        for (JsonNode competencyNode : competencyNodes) {
            Optional.ofNullable(uuid(competencyNode, "skill_uuid")).ifPresent(snapshotSkills::add);
        }
        Map<UUID, String> skillNames = skillLookupService.findByUuids(snapshotSkills).stream()
                .collect(Collectors.toMap(SkillSummary::uuid, SkillSummary::name));
        CourseLearningOutcomeServiceImpl.Codes competencyCodes = new CourseLearningOutcomeServiceImpl.Codes(
                CourseLearningOutcomeServiceImpl.COMPETENCY_CODE, List.of());
        Map<String, CourseLearningOutcomeCompetency> byName = new LinkedHashMap<>();
        Set<String> usedCodes = new HashSet<>();
        int competencyOrder = 0;
        for (JsonNode competencyNode : competencyNodes) {
            UUID skillUuid = uuid(competencyNode, "skill_uuid");
            String name = text(competencyNode, "name");
            if ((name == null || name.isBlank()) && skillUuid != null) {
                name = skillNames.get(skillUuid);
            }
            if (name == null || name.isBlank()) {
                continue;
            }
            List<UUID> served = outcomeCodesOf.getOrDefault(competencyNode, List.of()).stream()
                    .map(byCode::get).filter(Objects::nonNull).map(CourseLearningOutcome::getUuid).toList();
            List<UUID> rubrics = rubricUuids(competencyNode).stream()
                    .filter(assessmentRubricRepository::existsByUuid)
                    .toList();
            CourseLearningOutcomeCompetency competency = byName.get(competencyKey(name));
            if (competency != null) {
                // The same competency under another outcome of an older snapshot: it serves both.
                for (UUID outcomeUuid : served) {
                    if (!competency.getOutcomeUuids().contains(outcomeUuid)) {
                        competency.getOutcomeUuids().add(outcomeUuid);
                    }
                }
                for (UUID rubricUuid : rubrics) {
                    if (!competency.getRubricUuids().contains(rubricUuid)) {
                        competency.getRubricUuids().add(rubricUuid);
                    }
                }
                learningOutcomeCompetencyRepository.save(competency);
                continue;
            }
            String code = text(competencyNode, "code");
            if (code == null || code.isBlank() || !usedCodes.add(code)) {
                code = competencyCodes.take();
                usedCodes.add(code);
            }
            competency = new CourseLearningOutcomeCompetency(draftCourseUuid, code, name.trim(), served, rubrics, ++competencyOrder);
            competency.setDescription(text(competencyNode, "description"));
            competency.setLevel(text(competencyNode, "level"));
            competency.setSkillUuid(skillUuid != null && skillNames.containsKey(skillUuid) ? skillUuid : null);
            // v9 rules; an older row keeps the entity defaults.
            if (competencyNode.has("attainment_threshold_percentage")) {
                competency.setAttainmentThresholdPercentage(decimal(competencyNode, "attainment_threshold_percentage"));
                competency.setMinimumQualifyingTasks(integer(competencyNode, "minimum_qualifying_tasks"));
                competency.setEvidenceAggregation(CompetencyEvidenceAggregation.fromValue(text(competencyNode, "evidence_aggregation")));
                competency.setRequiredForCompletion(bool(competencyNode, "required_for_completion"));
                competency.setFinalEvidenceRequired(bool(competencyNode, "final_evidence_required"));
                competency.setWalletEligible(bool(competencyNode, "wallet_eligible"));
            }
            competency = learningOutcomeCompetencyRepository.save(competency);
            byName.put(competencyKey(name), competency);
            // v11 criterion links; a criterion that no longer exists in its rubric is dropped.
            int linkOrder = 0;
            for (JsonNode linkNode : competencyNode.path("criteria_links")) {
                UUID rubricUuid = uuid(linkNode, "rubric_uuid");
                UUID criteriaUuid = uuid(linkNode, "criteria_uuid");
                if (rubricUuid == null || criteriaUuid == null
                        || rubricCriteriaRepository.findByUuidAndRubricUuid(criteriaUuid, rubricUuid).isEmpty()) {
                    continue;
                }
                BigDecimal weight = decimal(linkNode, "evidence_weight");
                criterionLinkRepository.save(new RubricCriterionCompetencyLink(criteriaUuid, competency.getUuid(),
                        weight == null ? BigDecimal.ONE : weight, Boolean.TRUE.equals(bool(linkNode, "required")),
                        decimal(linkNode, "minimum_percentage"), ++linkOrder));
            }
        }
    }

    /** An outcome's competency nodes; a v5 outcome carried one competency on the outcome node itself. */
    private static List<JsonNode> competencyNodes(JsonNode outcome) {
        if (outcome.has("competencies")) {
            List<JsonNode> nodes = new ArrayList<>();
            outcome.path("competencies").forEach(nodes::add);
            return nodes;
        }
        return outcome.has("skill_uuid") ? List.of(outcome) : List.of();
    }

    private void restoreTrainingRequirements(UUID draftCourseUuid, JsonNode requirements) {
        for (JsonNode node : requirements) {
            CourseTrainingRequirement requirement = new CourseTrainingRequirement();
            requirement.setCourseUuid(draftCourseUuid);
            requirement.setName(text(node, "name"));
            requirement.setQuantity(integer(node, "quantity"));
            requirement.setUnit(text(node, "unit"));
            trainingRequirementRepository.save(requirement);
        }
    }

    /**
     * The live row this snapshot row should be promoted onto, or null to add it.
     * <p>
     * A snapshot records the uuid the row had when it was live, so the uuid is the link. If that
     * row is still there, promotion updates it in place and learner progress against it survives;
     * if it has since been deleted, the restore re-adds it as new content.
     */
    private UUID liveLink(JsonNode node, Set<UUID> liveUuids) {
        UUID recorded = uuid(node, "uuid");
        return recorded != null && liveUuids.contains(recorded) ? recorded : null;
    }

    // ---------------------------------------------------------------- json readers

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static Integer integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asInt();
    }

    private static Long longOf(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asLong();
    }

    private static Boolean bool(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asBoolean();
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        String raw = text(node, field);
        return raw == null ? null : new BigDecimal(raw);
    }

    private static UUID uuid(JsonNode node, String field) {
        return parseUuid(text(node, field));
    }

    /** A holder's rubrics; snapshots taken before several rubrics were allowed carry a single {@code rubric_uuid}. */
    private static List<UUID> rubricUuids(JsonNode node) {
        if (!node.has("rubric_uuids")) {
            UUID legacy = uuid(node, "rubric_uuid");
            return legacy == null ? List.of() : List.of(legacy);
        }
        List<UUID> rubricUuids = new ArrayList<>();
        for (JsonNode element : node.path("rubric_uuids")) {
            UUID rubricUuid = parseUuid(text(element));
            if (rubricUuid != null && !rubricUuids.contains(rubricUuid)) {
                rubricUuids.add(rubricUuid);
            }
        }
        return rubricUuids;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static ContentStatus contentStatus(JsonNode node, String field) {
        String raw = text(node, field);
        return raw == null ? null : ContentStatus.fromValue(raw);
    }

    /** A snapshot array back to the {@code text[]} column it came from. */
    private static String[] strings(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isArray()) {
            return null;
        }
        List<String> values = new ArrayList<>();
        value.forEach(element -> values.add(element.isNull() ? null : element.asString()));
        return values.toArray(new String[0]);
    }

    // ---------------------------------------------------------------- snapshot

    private void writeSnapshot(UUID courseUuid, UUID pendingEditUuid) {
        int nextVersion = snapshotRepository.findTopByCourseUuidOrderByVersionNumberDesc(courseUuid)
                .map(s -> s.getVersionNumber() + 1)
                .orElse(1);

        CourseVersionSnapshot snapshot = new CourseVersionSnapshot();
        snapshot.setCourseUuid(courseUuid);
        snapshot.setVersionNumber(nextVersion);
        snapshot.setSnapshot(snapshotTree(courseUuid));
        snapshot.setPendingEditUuid(pendingEditUuid);
        snapshotRepository.save(snapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public JsonNode snapshotTree(UUID courseUuid) {
        Course course = findCourse(courseUuid);

        ObjectNode root = objectMapper.createObjectNode();
        root.put("schema_version", SNAPSHOT_SCHEMA_VERSION);
        root.set("course", courseNode(course));

        ArrayNode categories = root.putArray("category_uuids");
        mappingRepository.findByCourseUuid(courseUuid).forEach(m -> categories.add(m.getCategoryUuid().toString()));

        // Rubrics are shared library objects, so several holders across the course can point at
        // the same one. Collect the references as the tree is walked and embed each rubric once,
        // at the root, rather than repeating it under every quiz and assignment that uses it.
        Set<UUID> referencedRubrics = new LinkedHashSet<>();

        ArrayNode lessons = root.putArray("lessons");
        for (Lesson lesson : lessonRepository.findByCourseUuidOrderByLessonNumberAsc(courseUuid)) {
            lessons.add(lessonNode(lesson, referencedRubrics));
        }

        ArrayNode assessments = root.putArray("assessments");
        for (CourseAssessment assessment : assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(courseUuid)) {
            ObjectNode an = assessments.addObject();
            an.put("uuid", str(assessment.getUuid()));
            an.put("title", assessment.getTitle());
            an.put("assessment_type", assessment.getAssessmentType());
            an.put("description", assessment.getDescription());
            an.put("weight_percentage", dec(assessment.getWeightPercentage()));
            an.put("aggregation_strategy", assessment.getAggregationStrategy() == null
                    ? null : assessment.getAggregationStrategy().getValue());
            an.put("sync_class_attendance", assessment.getSyncClassAttendance());
            an.put("is_required", assessment.getIsRequired());
            an.put("per_lesson", assessment.getPerLesson());
            an.put("pass_mark_percentage", dec(assessment.getPassMarkPercentage()));
            an.put("must_pass", assessment.getMustPass());
            an.put("allow_reassessment", assessment.getAllowReassessment());
            an.put("missing_work", assessment.getMissingWork() == null ? null : assessment.getMissingWork().name());
            an.put("optional_work", assessment.getOptionalWork() == null ? null : assessment.getOptionalWork().name());
            an.put("can_be_exempted", assessment.getCanBeExempted());
            ArrayNode assessmentRubrics = an.putArray("rubric_uuids");
            assessment.getRubricUuids().forEach(rubricUuid -> {
                assessmentRubrics.add(rubricUuid.toString());
                note(referencedRubrics, rubricUuid);
            });
            an.put("active", assessment.getActive());
            ArrayNode items = an.putArray("line_items");
            for (CourseAssessmentLineItem item :
                    lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())) {
                ObjectNode inode = items.addObject();
                inode.put("uuid", str(item.getUuid()));
                inode.put("title", item.getTitle());
                inode.put("description", item.getDescription());
                inode.put("item_type", item.getItemType() == null ? null : item.getItemType().getValue());
                inode.put("quiz_uuid", str(item.getQuizUuid()));
                inode.put("assignment_uuid", str(item.getAssignmentUuid()));
                inode.put("lesson_number", item.getLessonUuid() == null ? null
                        : lessonRepository.findByUuid(item.getLessonUuid()).map(Lesson::getLessonNumber).orElse(null));
                inode.put("max_score", dec(item.getMaxScore()));
                inode.put("weight_percentage", dec(item.getWeightPercentage()));
                inode.put("due_at", item.getDueAt() == null ? null : item.getDueAt().toString());
                inode.put("pass_mark_percentage", dec(item.getPassMarkPercentage()));
                inode.put("mandatory_pass", item.getMandatoryPass());
                inode.put("formative", item.getFormative());
                inode.put("required", item.getRequired());
                inode.put("final_assessment", item.getFinalAssessment());
                inode.put("allow_reassessment", item.getAllowReassessment());
                inode.put("academic_only", item.getAcademicOnly());
                inode.put("academic_only_reason", item.getAcademicOnlyReason());
                inode.put("cumulative", item.getCumulative());
                inode.put("cumulative_reason", item.getCumulativeReason());
                ArrayNode cumulativeOutcomes = inode.putArray("cumulative_outcome_codes");
                if (item.getCumulativeOutcomeUuids() != null) {
                    for (UUID outcomeUuid : item.getCumulativeOutcomeUuids()) {
                        learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid).stream()
                                .filter(outcome -> outcome.getUuid().equals(outcomeUuid)).findFirst()
                                .ifPresent(outcome -> cumulativeOutcomes.add(outcome.getCode()));
                    }
                }
                inode.put("delivery_context", item.getDeliveryContext() == null ? null : item.getDeliveryContext().name());
                inode.put("expected_minutes", item.getExpectedMinutes());
                inode.put("instructions", item.getInstructions());
                inode.put("submission_type", item.getSubmissionType() == null ? null : item.getSubmissionType().name());
                inode.put("resources", item.getResources());
                inode.put("display_order", item.getDisplayOrder());
                ArrayNode itemRubrics = inode.putArray("rubric_uuids");
                item.getRubricUuids().forEach(rubricUuid -> {
                    itemRubrics.add(rubricUuid.toString());
                    note(referencedRubrics, rubricUuid);
                });
                ArrayNode itemCriteria = inode.putArray("criteria");
                for (CourseAssessmentLineItemCriterion row :
                        lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid())) {
                    ObjectNode cn = itemCriteria.addObject();
                    cn.put("rubric_uuid", str(row.getRubricUuid()));
                    cn.put("criteria_uuid", str(row.getCriteriaUuid()));
                    cn.put("weight_percentage", dec(row.getWeightPercentage()));
                    cn.put("minimum_level_order", row.getMinimumLevelOrder());
                    cn.put("display_order", row.getDisplayOrder());
                    note(referencedRubrics, row.getRubricUuid());
                }
                ArrayNode itemEvidence = inode.putArray("evidence");
                for (CourseAssessmentLineItemEvidence row :
                        lineItemEvidenceRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(item.getUuid())) {
                    ObjectNode en = itemEvidence.addObject();
                    en.put("competency_uuid", str(row.getCompetencyUuid()));
                    CourseLearningOutcomeCompetency competency = learningOutcomeCompetencyRepository
                            .findByUuidIn(List.of(row.getCompetencyUuid())).stream().findFirst().orElse(null);
                    en.put("competency_name", competency == null ? null : competency.getName());
                    en.put("competency_code", competency == null ? null : competency.getCode());
                    en.put("rubric_uuid", str(row.getRubricUuid()));
                    en.put("criteria_uuid", str(row.getCriteriaUuid()));
                    en.put("evidence_weight", dec(row.getEvidenceWeight()));
                    en.put("counts_as_final", row.getCountsAsFinal());
                    en.put("required", row.getRequired());
                    en.put("minimum_percentage", dec(row.getMinimumPercentage()));
                    en.put("display_order", row.getDisplayOrder());
                    if (row.getRubricUuid() != null) {
                        note(referencedRubrics, row.getRubricUuid());
                    }
                }
                inode.put("active", item.getActive());
            }
        }

        ArrayNode requirements = root.putArray("requirements");
        for (CourseRequirement req : requirementRepository.findByCourseUuid(courseUuid)) {
            ObjectNode rn = requirements.addObject();
            rn.put("uuid", str(req.getUuid()));
            rn.put("requirement_text", req.getRequirementText());
            rn.put("is_mandatory", req.getIsMandatory());
        }

        ArrayNode trainingRequirements = root.putArray("training_requirements");
        for (CourseTrainingRequirement req : trainingRequirementRepository.findByCourseUuid(courseUuid)) {
            ObjectNode rn = trainingRequirements.addObject();
            rn.put("uuid", str(req.getUuid()));
            rn.put("name", req.getName());
            rn.put("quantity", req.getQuantity());
            rn.put("unit", req.getUnit());
        }

        ArrayNode prerequisites = root.putArray("prerequisites");
        for (CoursePrerequisite prerequisite : prerequisiteRepository.findByCourseUuidOrderByIdAsc(courseUuid)) {
            ObjectNode pn = prerequisites.addObject();
            pn.put("prerequisite_course_uuid", str(prerequisite.getPrerequisiteCourseUuid()));
            pn.put("is_mandatory", prerequisite.getIsMandatory());
        }

        ArrayNode outcomes = root.putArray("learning_outcomes");
        Map<UUID, String> outcomeCodes = new HashMap<>();
        for (CourseLearningOutcome outcome : learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid)) {
            ObjectNode on = outcomes.addObject();
            on.put("uuid", str(outcome.getUuid()));
            on.put("code", outcome.getCode());
            on.put("description", outcome.getDescription());
            on.put("learning_domain", outcome.getLearningDomain() == null ? null : outcome.getLearningDomain().name());
            on.put("conditions", outcome.getConditions());
            on.put("performance_standard", outcome.getPerformanceStandard());
            on.put("display_order", outcome.getDisplayOrder());
            outcomeCodes.put(outcome.getUuid(), outcome.getCode());
        }
        ArrayNode competencies = root.putArray("competencies");
        for (CourseLearningOutcomeCompetency competency : learningOutcomeCompetencyRepository
                .findByCourseUuidOrderByDisplayOrderAscIdAsc(courseUuid)) {
            ObjectNode cn = competencies.addObject();
            cn.put("uuid", str(competency.getUuid()));
            cn.put("code", competency.getCode());
            cn.put("name", competency.getName());
            cn.put("description", competency.getDescription());
            cn.put("level", competency.getLevel());
            ArrayNode codes = cn.putArray("outcome_codes");
            competency.getOutcomeUuids().stream().map(outcomeCodes::get).filter(Objects::nonNull).forEach(codes::add);
            cn.put("skill_uuid", str(competency.getSkillUuid()));
            cn.put("attainment_threshold_percentage", dec(competency.getAttainmentThresholdPercentage()));
            cn.put("minimum_qualifying_tasks", competency.getMinimumQualifyingTasks());
            cn.put("evidence_aggregation", competency.getEvidenceAggregation() == null ? null : competency.getEvidenceAggregation().name());
            cn.put("required_for_completion", competency.getRequiredForCompletion());
            cn.put("final_evidence_required", competency.getFinalEvidenceRequired());
            cn.put("wallet_eligible", competency.getWalletEligible());
            ArrayNode competencyRubrics = cn.putArray("rubric_uuids");
            competency.getRubricUuids().forEach(rubricUuid -> {
                competencyRubrics.add(rubricUuid.toString());
                note(referencedRubrics, rubricUuid);
            });
            ArrayNode linkNodes = cn.putArray("criteria_links");
            for (RubricCriterionCompetencyLink link : criterionLinkRepository
                    .findByCompetencyUuidInOrderByDisplayOrderAscIdAsc(List.of(competency.getUuid()))) {
                RubricCriteria criterion = rubricCriteriaRepository.findByUuid(link.getCriteriaUuid()).orElse(null);
                if (criterion == null) {
                    continue;
                }
                ObjectNode ln = linkNodes.addObject();
                ln.put("rubric_uuid", str(criterion.getRubricUuid()));
                ln.put("criteria_uuid", str(criterion.getUuid()));
                ln.put("criteria_name", criterion.getComponentName());
                ln.put("evidence_weight", dec(link.getEvidenceWeight()));
                ln.put("required", link.getRequired());
                ln.put("minimum_percentage", dec(link.getMinimumPercentage()));
                note(referencedRubrics, criterion.getRubricUuid());
            }
            cn.put("display_order", competency.getDisplayOrder());
        }

        ArrayNode rubrics = root.putArray("rubrics");
        for (UUID rubricUuid : referencedRubrics) {
            ObjectNode rubric = rubricNode(rubricUuid);
            if (rubric != null) {
                rubrics.add(rubric);
            }
        }
        return root;
    }

    /**
     * One rubric, by value: the rubric row, its criteria, its scoring levels, and the matrix cells
     * that say what each criterion looks like at each level.
     * <p>
     * Returns null for a pointer that resolves to nothing. A dangling rubric_uuid is a data problem
     * worth seeing in the live tree, but writing a null into an immutable version record helps
     * nobody — the pointer is still there in the holder that carried it.
     */
    private ObjectNode rubricNode(UUID rubricUuid) {
        AssessmentRubric rubric = assessmentRubricRepository.findByUuid(rubricUuid).orElse(null);
        if (rubric == null) {
            return null;
        }

        ObjectNode node = objectMapper.createObjectNode();
        node.put("uuid", str(rubric.getUuid()));
        node.put("title", rubric.getTitle());
        node.put("description", rubric.getDescription());
        node.put("rubric_type", rubric.getRubricType());
        node.put("course_creator_uuid", str(rubric.getCourseCreatorUuid()));
        node.put("is_public", rubric.getIsPublic());
        node.put("status", rubric.getStatus() == null ? null : rubric.getStatus().getValue());
        node.put("is_active", rubric.getIsActive());
        node.put("total_weight", dec(rubric.getTotalWeight()));
        node.put("weight_unit", rubric.getWeightUnit());
        node.put("uses_custom_levels", rubric.getUsesCustomLevels());
        node.put("max_score", dec(rubric.getMaxScore()));
        node.put("min_passing_score", dec(rubric.getMinPassingScore()));
        node.put("family_uuid", str(rubric.getFamilyUuid()));
        node.put("version_number", rubric.getVersionNumber());
        node.put("superseded_by_uuid", str(rubric.getSupersededByUuid()));

        ArrayNode criteria = node.putArray("criteria");
        for (RubricCriteria c : rubricCriteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(rubricUuid)) {
            ObjectNode cn = criteria.addObject();
            cn.put("uuid", str(c.getUuid()));
            cn.put("component_name", c.getComponentName());
            cn.put("description", c.getDescription());
            cn.put("display_order", c.getDisplayOrder());
            cn.put("observable_evidence", c.getObservableEvidence());
            cn.put("weight_percentage", dec(c.getWeightPercentage()));
            cn.put("minimum_level_order", c.getMinimumLevelOrder());
        }

        ArrayNode levels = node.putArray("scoring_levels");
        for (RubricScoringLevel l : rubricScoringLevelRepository.findByRubricUuidOrderByLevelOrder(rubricUuid)) {
            ObjectNode ln = levels.addObject();
            ln.put("uuid", str(l.getUuid()));
            ln.put("name", l.getName());
            ln.put("description", l.getDescription());
            ln.put("points", dec(l.getPoints()));
            ln.put("level_order", l.getLevelOrder());
            ln.put("color_code", l.getColorCode());
            ln.put("is_passing", l.getIsPassing());
        }

        // Here the two uuids are the content: they are what pairs a criterion with a level.
        ArrayNode scoring = node.putArray("scoring");
        for (RubricScoring cell : rubricScoringRepository.findByRubricUuid(rubricUuid)) {
            ObjectNode sn = scoring.addObject();
            sn.put("uuid", str(cell.getUuid()));
            sn.put("criteria_uuid", str(cell.getCriteriaUuid()));
            sn.put("rubric_scoring_level_uuid", str(cell.getRubricScoringLevelUuid()));
            sn.put("description", cell.getDescription());
        }
        return node;
    }

    private static void note(Set<UUID> sink, UUID rubricUuid) {
        if (rubricUuid != null) {
            sink.add(rubricUuid);
        }
    }

    private ObjectNode courseNode(Course course) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("uuid", str(course.getUuid()));
        node.put("name", course.getName());
        node.put("description", course.getDescription());
        node.put("objectives", course.getObjectives());
        node.put("prerequisites", course.getPrerequisites());
        node.put("prerequisite_type", course.getPrerequisiteType() == null ? null : course.getPrerequisiteType().getValue());
        node.put("difficulty_uuid", str(course.getDifficultyUuid()));
        node.put("course_code", course.getCourseCode());
        node.put("pass_mark", dec(course.getPassMark()));
        node.put("duration_hours", course.getDurationHours());
        node.put("duration_minutes", course.getDurationMinutes());
        node.put("class_limit", course.getClassLimit());
        node.put("price", course.getPrice() == null ? null : course.getPrice().toPlainString());
        node.put("minimum_training_fee",
                course.getMinimumTrainingFee() == null ? null : course.getMinimumTrainingFee().toPlainString());
        node.put("creator_share_percentage",
                course.getCreatorSharePercentage() == null ? null : course.getCreatorSharePercentage().toPlainString());
        node.put("instructor_share_percentage",
                course.getInstructorSharePercentage() == null ? null : course.getInstructorSharePercentage().toPlainString());
        node.put("revenue_share_notes", course.getRevenueShareNotes());
        node.put("age_lower_limit", course.getAgeLowerLimit());
        node.put("age_upper_limit", course.getAgeUpperLimit());
        // Storage keys, not resolved URLs — a snapshot must survive a change of host.
        node.put("thumbnail_url", course.getThumbnailUrl());
        node.put("banner_url", course.getBannerUrl());
        node.put("intro_video_url", course.getIntroVideoUrl());
        node.put("course_type", course.getCourseType() == null ? null : course.getCourseType().getValue());
        node.put("target_audience", course.getTargetAudience());
        node.put("instructor_requirements", course.getInstructorRequirements());
        node.put("certification", course.getCertification());
        node.put("governing_body", course.getGoverningBody());
        node.put("visibility", course.getVisibility() == null ? null : course.getVisibility().getValue());
        node.put("licensing_terms", course.getLicensingTerms());
        return node;
    }

    private ObjectNode lessonNode(Lesson lesson, Set<UUID> referencedRubrics) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("uuid", str(lesson.getUuid()));
        node.put("lesson_number", lesson.getLessonNumber());
        node.put("title", lesson.getTitle());
        node.put("description", lesson.getDescription());
        node.put("learning_objectives", lesson.getLearningObjectives());
        node.put("status", lesson.getStatus() == null ? null : lesson.getStatus().getValue());
        node.put("active", lesson.getActive());
        // The lesson plan. Uuids for reference; restore resolves competencies by name and outcomes by code,
        // since a restored course's rows have new uuids.
        ArrayNode plannedCompetencies = node.putArray("planned_competency_uuids");
        ArrayNode plannedCompetencyNames = node.putArray("planned_competency_names");
        List<UUID> planned = lesson.getPlannedCompetencyUuids() == null ? List.of() : lesson.getPlannedCompetencyUuids();
        Map<UUID, String> competencyNames = planned.isEmpty() ? Map.of() : learningOutcomeCompetencyRepository.findByUuidIn(planned).stream()
                .collect(Collectors.toMap(CourseLearningOutcomeCompetency::getUuid, CourseLearningOutcomeCompetency::getName, (a, b) -> a));
        for (UUID uuid : planned) {
            plannedCompetencies.add(str(uuid));
            plannedCompetencyNames.add(competencyNames.get(uuid));
        }
        ArrayNode plannedOutcomes = node.putArray("planned_outcome_uuids");
        ArrayNode plannedOutcomeCodes = node.putArray("planned_outcome_codes");
        List<UUID> extra = lesson.getPlannedOutcomeUuids() == null ? List.of() : lesson.getPlannedOutcomeUuids();
        Map<UUID, String> outcomeCodes = extra.isEmpty() ? Map.of() : learningOutcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(lesson.getCourseUuid()).stream()
                .collect(Collectors.toMap(CourseLearningOutcome::getUuid, CourseLearningOutcome::getCode, (a, b) -> a));
        for (UUID uuid : extra) {
            plannedOutcomes.add(str(uuid));
            plannedOutcomeCodes.add(outcomeCodes.get(uuid));
        }
        node.put("outcome_rationale", lesson.getOutcomeRationale());
        node.put("assessment_exempt", Boolean.TRUE.equals(lesson.getAssessmentExempt()));
        node.put("exemption_reason", lesson.getExemptionReason());

        ArrayNode content = node.putArray("content");
        for (LessonContent c : lessonContentRepository.findByLessonUuidOrderByDisplayOrderAsc(lesson.getUuid())) {
            ObjectNode cn = content.addObject();
            cn.put("uuid", str(c.getUuid()));
            cn.put("content_type_uuid", str(c.getContentTypeUuid()));
            cn.put("title", c.getTitle());
            cn.put("description", c.getDescription());
            cn.put("content_text", c.getContentText());
            cn.put("file_url", c.getFileUrl());
            cn.put("file_size_bytes", c.getFileSizeBytes());
            cn.put("mime_type", c.getMimeType());
            cn.put("display_order", c.getDisplayOrder());
            cn.put("is_required", c.getIsRequired());
        }

        ArrayNode quizzes = node.putArray("quizzes");
        for (Quiz q : quizRepository.findByLessonUuid(lesson.getUuid())) {
            ObjectNode qn = quizzes.addObject();
            qn.put("uuid", str(q.getUuid()));
            qn.put("title", q.getTitle());
            qn.put("description", q.getDescription());
            qn.put("instructions", q.getInstructions());
            qn.put("time_limit_minutes", q.getTimeLimitMinutes());
            qn.put("attempts_allowed", q.getAttemptsAllowed());
            qn.put("passing_score", dec(q.getPassingScore()));
            qn.put("rubric_uuid", str(q.getRubricUuid()));
            note(referencedRubrics, q.getRubricUuid());
            qn.put("scope", q.getScope() == null ? null : q.getScope().getValue());
            qn.put("status", q.getStatus() == null ? null : q.getStatus().getValue());
            qn.put("active", q.getActive());

            ArrayNode questions = qn.putArray("questions");
            for (QuizQuestion question : quizQuestionRepository.findByQuizUuidOrderByDisplayOrderAsc(q.getUuid())) {
                ObjectNode qq = questions.addObject();
                qq.put("uuid", str(question.getUuid()));
                qq.put("question_text", question.getQuestionText());
                qq.put("question_type",
                        question.getQuestionType() == null ? null : question.getQuestionType().getValue());
                qq.put("points", dec(question.getPoints()));
                qq.put("display_order", question.getDisplayOrder());

                // The answer key. Without it a snapshot cannot say what the quiz counted as
                // correct, which is most of what versioning an assessment is for.
                ArrayNode options = qq.putArray("options");
                for (QuizQuestionOption option :
                        quizQuestionOptionRepository.findByQuestionUuidOrderByDisplayOrderAsc(question.getUuid())) {
                    ObjectNode on = options.addObject();
                    on.put("uuid", str(option.getUuid()));
                    on.put("option_text", option.getOptionText());
                    on.put("is_correct", option.getIsCorrect());
                    on.put("display_order", option.getDisplayOrder());
                }
            }
        }

        ArrayNode assignments = node.putArray("assignments");
        for (Assignment a : assignmentRepository.findByLessonUuid(lesson.getUuid())) {
            ObjectNode an = assignments.addObject();
            an.put("uuid", str(a.getUuid()));
            an.put("title", a.getTitle());
            an.put("description", a.getDescription());
            an.put("instructions", a.getInstructions());
            an.put("due_date", a.getDueDate() == null ? null : a.getDueDate().toString());
            an.put("rubric_uuid", str(a.getRubricUuid()));
            note(referencedRubrics, a.getRubricUuid());
            an.put("max_points", dec(a.getMaxPoints()));
            an.put("scope", a.getScope() == null ? null : a.getScope().getValue());
            putStrings(an, "submission_types", a.getSubmissionTypes());
            an.put("is_published", a.getIsPublished());

            ArrayNode attachments = an.putArray("attachments");
            for (AssignmentAttachment att : assignmentAttachmentRepository.findByAssignmentUuid(a.getUuid())) {
                ObjectNode atn = attachments.addObject();
                atn.put("uuid", str(att.getUuid()));
                atn.put("original_filename", att.getOriginalFilename());
                atn.put("stored_filename", att.getStoredFilename());
                // Storage key, not a resolved URL — the same rule the course media follows.
                atn.put("file_url", att.getFileUrl());
                atn.put("file_size_bytes", att.getFileSizeBytes());
                atn.put("mime_type", att.getMimeType());
            }
        }

        ArrayNode practice = node.putArray("practice_activities");
        for (LessonPracticeActivity p :
                practiceActivityRepository.findByLessonUuidOrderByDisplayOrderAsc(lesson.getUuid())) {
            ObjectNode pn = practice.addObject();
            pn.put("uuid", str(p.getUuid()));
            pn.put("title", p.getTitle());
            pn.put("instructions", p.getInstructions());
            pn.put("activity_type", p.getActivityType() == null ? null : p.getActivityType().getValue());
            pn.put("grouping", p.getGrouping() == null ? null : p.getGrouping().getValue());
            pn.put("estimated_minutes", p.getEstimatedMinutes());
            pn.put("expected_output", p.getExpectedOutput());
            putStrings(pn, "materials", p.getMaterials());
            pn.put("display_order", p.getDisplayOrder());
            pn.put("status", p.getStatus() == null ? null : p.getStatus().getValue());
            pn.put("active", p.getActive());
        }
        return node;
    }

    // ---------------------------------------------------------------- diff

    @Override
    @Transactional(readOnly = true)
    public CourseEditDiffDTO diff(UUID liveCourseUuid) {
        Course live = findCourse(liveCourseUuid);
        Course draft = courseRepository.findByParentCourseUuid(liveCourseUuid)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(DRAFT_NOT_FOUND, liveCourseUuid)));

        List<CourseEditDiffDTO.FieldChange> changes = new ArrayList<>();
        ObjectNode liveNode = courseNode(live);
        ObjectNode draftNode = courseNode(draft);
        draftNode.propertyNames().iterator().forEachRemaining(field -> {
            if ("uuid".equals(field)) {
                return;
            }
            String liveValue = text(liveNode.get(field));
            String draftValue = text(draftNode.get(field));
            if (!Objects.equals(liveValue, draftValue)) {
                changes.add(new CourseEditDiffDTO.FieldChange(field, liveValue, draftValue));
            }
        });

        List<Lesson> draftLessons = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draft.getUuid());
        Set<UUID> liveLessonUuids = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(liveCourseUuid).stream()
                .map(Lesson::getUuid)
                .collect(Collectors.toSet());

        int added = (int) draftLessons.stream().filter(l -> l.getSourceLessonUuid() == null).count();
        Set<UUID> keptSources = draftLessons.stream()
                .map(Lesson::getSourceLessonUuid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        int removed = (int) liveLessonUuids.stream().filter(u -> !keptSources.contains(u)).count();
        int modified = countModifiedLessons(draftLessons);

        return new CourseEditDiffDTO(liveCourseUuid, draft.getUuid(), changes, added, removed, modified,
                CourseSnapshotDiff.compare(snapshotTree(liveCourseUuid), snapshotTree(draft.getUuid())));
    }

    private int countModifiedLessons(List<Lesson> draftLessons) {
        int modified = 0;
        for (Lesson draftLesson : draftLessons) {
            if (draftLesson.getSourceLessonUuid() == null) {
                continue;
            }
            Optional<Lesson> live = lessonRepository.findByUuid(draftLessonSource(draftLesson));
            if (live.isPresent() && !sameLessonContent(live.get(), draftLesson)) {
                modified++;
            }
        }
        return modified;
    }

    private UUID draftLessonSource(Lesson lesson) {
        return lesson.getSourceLessonUuid();
    }

    private boolean sameLessonContent(Lesson live, Lesson draft) {
        return Objects.equals(live.getTitle(), draft.getTitle())
                && Objects.equals(live.getDescription(), draft.getDescription())
                && Objects.equals(live.getLearningObjectives(), draft.getLearningObjectives())
                && Objects.equals(live.getLessonNumber(), draft.getLessonNumber());
    }

    // ---------------------------------------------------------------- authoring routing

    @Override
    public UUID resolveEditableCourseUuid(UUID courseUuid) {
        Course course = findCourse(courseUuid);
        if (!CoursePendingEditServiceImpl.requiresReview(course)) {
            return courseUuid;
        }
        return openDraft(courseUuid).getUuid();
    }

    @Override
    public UUID resolveEditableLessonUuid(UUID courseUuid, UUID lessonUuid) {
        Course course = findCourse(courseUuid);
        Lesson lesson = lessonRepository.findByUuid(lessonUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found with UUID: " + lessonUuid));

        if (!CoursePendingEditServiceImpl.requiresReview(course)) {
            assertBelongsTo(lesson, courseUuid);
            return lessonUuid;
        }

        UUID draftCourseUuid = openDraft(courseUuid).getUuid();

        // The creator may name either the live lesson or the draft's copy of it.
        if (draftCourseUuid.equals(lesson.getCourseUuid())) {
            return lessonUuid;
        }
        assertBelongsTo(lesson, courseUuid);

        return lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draftCourseUuid).stream()
                .filter(l -> lessonUuid.equals(l.getSourceLessonUuid()))
                .findFirst()
                .map(Lesson::getUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lesson " + lessonUuid + " has no draft counterpart for course " + courseUuid));
    }

    private void assertBelongsTo(Lesson lesson, UUID courseUuid) {
        if (!courseUuid.equals(lesson.getCourseUuid())) {
            throw new ResourceNotFoundException(
                    "Lesson " + lesson.getUuid() + " does not belong to course " + courseUuid);
        }
    }

    @Override
    public UUID resolveEditableContentUuid(UUID courseUuid, UUID lessonUuid, UUID contentUuid) {
        UUID targetLessonUuid = resolveEditableLessonUuid(courseUuid, lessonUuid);

        LessonContent content = lessonContentRepository.findByUuid(contentUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson content not found with UUID: " + contentUuid));

        if (targetLessonUuid.equals(content.getLessonUuid())) {
            return contentUuid;
        }
        if (!lessonUuid.equals(content.getLessonUuid())) {
            throw new ResourceNotFoundException(
                    "Lesson content " + contentUuid + " does not belong to lesson " + lessonUuid);
        }

        return lessonContentRepository.findByLessonUuidOrderByDisplayOrderAsc(targetLessonUuid).stream()
                .filter(c -> contentUuid.equals(c.getSourceContentUuid()))
                .findFirst()
                .map(LessonContent::getUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lesson content " + contentUuid + " has no draft counterpart for course " + courseUuid));
    }

    @Override
    public UUID resolveEditableAssessmentUuid(UUID courseUuid, UUID assessmentUuid) {
        Course course = findCourse(courseUuid);
        CourseAssessment assessment = assessmentRepository.findByUuid(assessmentUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found with UUID: " + assessmentUuid));

        if (!CoursePendingEditServiceImpl.requiresReview(course)) {
            if (!courseUuid.equals(assessment.getCourseUuid())) {
                throw new ResourceNotFoundException(
                        "Assessment " + assessmentUuid + " does not belong to course " + courseUuid);
            }
            return assessmentUuid;
        }

        UUID draftCourseUuid = openDraft(courseUuid).getUuid();
        if (draftCourseUuid.equals(assessment.getCourseUuid())) {
            return assessmentUuid;
        }
        if (!courseUuid.equals(assessment.getCourseUuid())) {
            throw new ResourceNotFoundException(
                    "Assessment " + assessmentUuid + " does not belong to course " + courseUuid);
        }
        return assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(draftCourseUuid).stream()
                .filter(a -> assessmentUuid.equals(a.getSourceAssessmentUuid()))
                .findFirst()
                .map(CourseAssessment::getUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Assessment " + assessmentUuid + " has no draft counterpart for course " + courseUuid));
    }

    @Override
    public UUID resolveEditableRequirementUuid(UUID courseUuid, UUID requirementUuid) {
        Course course = findCourse(courseUuid);
        CourseRequirement requirement = requirementRepository.findByUuid(requirementUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found with UUID: " + requirementUuid));

        if (!CoursePendingEditServiceImpl.requiresReview(course)) {
            if (!courseUuid.equals(requirement.getCourseUuid())) {
                throw new ResourceNotFoundException(
                        "Requirement " + requirementUuid + " does not belong to course " + courseUuid);
            }
            return requirementUuid;
        }

        UUID draftCourseUuid = openDraft(courseUuid).getUuid();
        if (draftCourseUuid.equals(requirement.getCourseUuid())) {
            return requirementUuid;
        }
        if (!courseUuid.equals(requirement.getCourseUuid())) {
            throw new ResourceNotFoundException(
                    "Requirement " + requirementUuid + " does not belong to course " + courseUuid);
        }
        return requirementRepository.findByCourseUuid(draftCourseUuid).stream()
                .filter(r -> requirementUuid.equals(r.getSourceRequirementUuid()))
                .findFirst()
                .map(CourseRequirement::getUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Requirement " + requirementUuid + " has no draft counterpart for course " + courseUuid));
    }

    @Override
    public UUID resolveEditableTrainingRequirementUuid(UUID courseUuid, UUID requirementUuid) {
        Course course = findCourse(courseUuid);
        CourseTrainingRequirement requirement = trainingRequirementRepository.findByUuid(requirementUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Training requirement not found with UUID: " + requirementUuid));

        if (!CoursePendingEditServiceImpl.requiresReview(course)) {
            if (!courseUuid.equals(requirement.getCourseUuid())) {
                throw new ResourceNotFoundException(
                        "Training requirement " + requirementUuid + " does not belong to course " + courseUuid);
            }
            return requirementUuid;
        }

        UUID draftCourseUuid = openDraft(courseUuid).getUuid();
        if (draftCourseUuid.equals(requirement.getCourseUuid())) {
            return requirementUuid;
        }
        if (!courseUuid.equals(requirement.getCourseUuid())) {
            throw new ResourceNotFoundException(
                    "Training requirement " + requirementUuid + " does not belong to course " + courseUuid);
        }
        return trainingRequirementRepository.findByCourseUuid(draftCourseUuid).stream()
                .filter(r -> requirementUuid.equals(r.getSourceRequirementUuid()))
                .findFirst()
                .map(CourseTrainingRequirement::getUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Training requirement " + requirementUuid + " has no draft counterpart for course " + courseUuid));
    }

    // ---------------------------------------------------------------- field copies

    /**
     * Copies the authored content of a course. Deliberately excludes identity, ownership and
     * lifecycle ({@code status}, {@code active}, {@code adminApproved}, {@code parentCourseUuid}),
     * so promoting a draft can never change whether the live course is published or approved.
     */
    private void copyCourseFields(Course from, Course to) {
        to.setName(from.getName());
        to.setDifficultyUuid(from.getDifficultyUuid());
        to.setDescription(from.getDescription());
        to.setObjectives(from.getObjectives());
        to.setPrerequisites(from.getPrerequisites());
        to.setPrerequisiteType(from.getPrerequisiteType());
        to.setCourseCode(from.getCourseCode());
        to.setPassMark(from.getPassMark());
        to.setDurationHours(from.getDurationHours());
        to.setDurationMinutes(from.getDurationMinutes());
        to.setClassLimit(from.getClassLimit());
        to.setPrice(from.getPrice());
        to.setMinimumTrainingFee(from.getMinimumTrainingFee());
        to.setCreatorSharePercentage(from.getCreatorSharePercentage());
        to.setInstructorSharePercentage(from.getInstructorSharePercentage());
        to.setRevenueShareNotes(from.getRevenueShareNotes());
        to.setAgeLowerLimit(from.getAgeLowerLimit());
        to.setAgeUpperLimit(from.getAgeUpperLimit());
        to.setThumbnailUrl(from.getThumbnailUrl());
        to.setIntroVideoUrl(from.getIntroVideoUrl());
        to.setBannerUrl(from.getBannerUrl());
        to.setCourseType(from.getCourseType());
        to.setTargetAudience(from.getTargetAudience());
        to.setInstructorRequirements(from.getInstructorRequirements());
        to.setCertification(from.getCertification());
        to.setGoverningBody(from.getGoverningBody());
        to.setVisibility(from.getVisibility());
        to.setLicensingTerms(from.getLicensingTerms());
    }

    private void copyLessonFields(Lesson from, Lesson to) {
        to.setLessonNumber(from.getLessonNumber());
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setLearningObjectives(from.getLearningObjectives());
        to.setStatus(from.getStatus());
        to.setActive(from.getActive());
        // The plan names the source course's competencies and outcomes; remapLessonPlans re-points them.
        to.setPlannedCompetencyUuids(new ArrayList<>(from.getPlannedCompetencyUuids() == null ? List.of() : from.getPlannedCompetencyUuids()));
        to.setPlannedOutcomeUuids(new ArrayList<>(from.getPlannedOutcomeUuids() == null ? List.of() : from.getPlannedOutcomeUuids()));
        to.setOutcomeRationale(from.getOutcomeRationale());
        to.setAssessmentExempt(Boolean.TRUE.equals(from.getAssessmentExempt()));
        to.setExemptionReason(from.getExemptionReason());
    }

    private void copyContentFields(LessonContent from, LessonContent to) {
        to.setContentTypeUuid(from.getContentTypeUuid());
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setContentText(from.getContentText());
        to.setFileUrl(from.getFileUrl());
        to.setFileSizeBytes(from.getFileSizeBytes());
        to.setMimeType(from.getMimeType());
        to.setDisplayOrder(from.getDisplayOrder());
        to.setIsRequired(from.getIsRequired());
    }

    private void copyQuizFields(Quiz from, Quiz to) {
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setInstructions(from.getInstructions());
        to.setTimeLimitMinutes(from.getTimeLimitMinutes());
        to.setAttemptsAllowed(from.getAttemptsAllowed());
        to.setPassingScore(from.getPassingScore());
        to.setRubricUuid(from.getRubricUuid());
        to.setStatus(from.getStatus());
        to.setActive(from.getActive());
        to.setScope(from.getScope());
        to.setClassDefinitionUuid(from.getClassDefinitionUuid());
    }

    private void copyQuestionFields(QuizQuestion from, QuizQuestion to) {
        to.setQuestionText(from.getQuestionText());
        to.setQuestionType(from.getQuestionType());
        to.setPoints(from.getPoints());
        to.setDisplayOrder(from.getDisplayOrder());
    }

    private void copyOptionFields(QuizQuestionOption from, QuizQuestionOption to) {
        to.setOptionText(from.getOptionText());
        to.setIsCorrect(from.getIsCorrect());
        to.setDisplayOrder(from.getDisplayOrder());
    }

    private void copyAssignmentFields(Assignment from, Assignment to) {
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setInstructions(from.getInstructions());
        to.setDueDate(from.getDueDate());
        to.setMaxPoints(from.getMaxPoints());
        to.setRubricUuid(from.getRubricUuid());
        to.setSubmissionTypes(from.getSubmissionTypes());
        to.setIsPublished(from.getIsPublished());
        to.setScope(from.getScope());
        to.setClassDefinitionUuid(from.getClassDefinitionUuid());
    }

    private void copyAttachmentFields(AssignmentAttachment from, AssignmentAttachment to) {
        to.setOriginalFilename(from.getOriginalFilename());
        to.setStoredFilename(from.getStoredFilename());
        to.setFileUrl(from.getFileUrl());
        to.setFileSizeBytes(from.getFileSizeBytes());
        to.setMimeType(from.getMimeType());
    }

    private void copyAssessmentFields(CourseAssessment from, CourseAssessment to) {
        to.setAssessmentType(from.getAssessmentType());
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setWeightPercentage(from.getWeightPercentage());
        to.setAggregationStrategy(from.getAggregationStrategy());
        to.setRubricUuids(from.getRubricUuids());
        to.setSyncClassAttendance(from.getSyncClassAttendance());
        to.setIsRequired(from.getIsRequired());
        to.setPerLesson(from.getPerLesson());
        to.setActive(from.getActive() == null ? Boolean.TRUE : from.getActive());
        to.setPassMarkPercentage(from.getPassMarkPercentage());
        to.setMustPass(from.getMustPass());
        to.setAllowReassessment(from.getAllowReassessment());
        to.setMissingWork(from.getMissingWork());
        to.setOptionalWork(from.getOptionalWork());
        to.setCanBeExempted(from.getCanBeExempted());
    }

    /** Links are translated through {@code contentIds} so a copy never reuses the other side's quiz or assignment. */
    private void copyLineItemFields(CourseAssessmentLineItem from, CourseAssessmentLineItem to, ContentIdMap contentIds) {
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setItemType(from.getItemType());
        to.setAssignmentUuid(contentIds.assignment(from.getAssignmentUuid()));
        to.setQuizUuid(contentIds.quiz(from.getQuizUuid()));
        to.setLessonUuid(contentIds.lesson(from.getLessonUuid()));
        to.setRubricUuids(from.getRubricUuids());
        to.setScheduledInstanceUuid(from.getScheduledInstanceUuid());
        to.setMaxScore(from.getMaxScore());
        to.setWeightPercentage(from.getWeightPercentage());
        to.setDisplayOrder(from.getDisplayOrder());
        to.setActive(from.getActive() == null ? Boolean.TRUE : from.getActive());
        to.setDueAt(from.getDueAt());
        to.setPassMarkPercentage(from.getPassMarkPercentage());
        to.setMandatoryPass(from.getMandatoryPass());
        to.setFormative(from.getFormative());
        to.setRequired(from.getRequired());
        to.setFinalAssessment(from.getFinalAssessment());
        to.setAllowReassessment(from.getAllowReassessment());
        to.setAcademicOnly(from.getAcademicOnly());
        to.setAcademicOnlyReason(from.getAcademicOnlyReason());
        to.setCumulative(from.getCumulative());
        to.setCumulativeReason(from.getCumulativeReason());
        // Cumulative outcomes are not carried: the copy's outcomes have their own ids, and no map of them exists here yet.
        to.setDeliveryContext(from.getDeliveryContext());
        to.setExpectedMinutes(from.getExpectedMinutes());
        to.setInstructions(from.getInstructions());
        to.setSubmissionType(from.getSubmissionType());
        to.setResources(from.getResources());
    }

    private void copyLineItemCriteria(UUID sourceLineItemUuid, UUID targetLineItemUuid) {
        for (CourseAssessmentLineItemCriterion row :
                lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(sourceLineItemUuid)) {
            lineItemCriterionRepository.save(row.copyTo(targetLineItemUuid));
        }
    }

    private void copyRequirementFields(CourseRequirement from, CourseRequirement to) {
        to.setRequirementType(from.getRequirementType());
        to.setRequirementText(from.getRequirementText());
        to.setIsMandatory(from.getIsMandatory());
    }

    private void copyTrainingRequirementFields(CourseTrainingRequirement from, CourseTrainingRequirement to) {
        to.setRequirementType(from.getRequirementType());
        to.setName(from.getName());
        to.setDescription(from.getDescription());
        to.setQuantity(from.getQuantity());
        to.setUnit(from.getUnit());
        to.setProvidedBy(from.getProvidedBy());
        to.setIsMandatory(from.getIsMandatory());
    }

    private void copyPracticeActivityFields(LessonPracticeActivity from, LessonPracticeActivity to) {
        to.setTitle(from.getTitle());
        to.setInstructions(from.getInstructions());
        to.setActivityType(from.getActivityType());
        to.setGrouping(from.getGrouping());
        to.setEstimatedMinutes(from.getEstimatedMinutes());
        to.setMaterials(from.getMaterials());
        to.setExpectedOutput(from.getExpectedOutput());
        to.setDisplayOrder(from.getDisplayOrder());
        to.setStatus(from.getStatus());
        to.setActive(from.getActive());
    }

    // ---------------------------------------------------------------- helpers

    private Course findCourse(UUID uuid) {
        return courseRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(COURSE_NOT_FOUND, uuid)));
    }

    /**
     * A {@code text[]} column as a JSON array. Always writes the key, so a reader can tell an
     * empty list from a column that was never serialised; a null array is written as null.
     */
    private static void putStrings(ObjectNode node, String field, String[] values) {
        if (values == null) {
            node.putNull(field);
            return;
        }
        ArrayNode array = node.putArray(field);
        for (String value : values) {
            array.add(value);
        }
    }

    /** BigDecimal as a plain string, so a scale of 2 never arrives as 1.0E+2. */
    private static String dec(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }

    private static String str(UUID uuid) {
        return uuid == null ? null : uuid.toString();
    }

    private static String text(JsonNode node) {
        return node == null || node.isNull() ? null : node.asString();
    }

    /** Old-to-new uuids of lesson-tree rows copied between a course and its draft; unknown links map to null. */
    private record ContentIdMap(Map<UUID, UUID> lessons, Map<UUID, UUID> quizzes, Map<UUID, UUID> assignments) {

        private ContentIdMap() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>());
        }

        UUID lesson(UUID uuid) {
            return uuid == null ? null : lessons.get(uuid);
        }

        UUID quiz(UUID uuid) {
            return uuid == null ? null : quizzes.get(uuid);
        }

        UUID assignment(UUID uuid) {
            return uuid == null ? null : assignments.get(uuid);
        }
    }
}
