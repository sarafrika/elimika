package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
import apps.sarafrika.elimika.course.internal.CourseEvaluationService;
import apps.sarafrika.elimika.course.dto.CourseEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseEvidencePlanDTO;
import apps.sarafrika.elimika.course.dto.CriterionCompetencyLinksRequest;
import apps.sarafrika.elimika.course.repository.RubricCriterionCompetencyLinkRepository;
import apps.sarafrika.elimika.course.internal.CourseResultService;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.util.enums.CompetencyAttainmentStatus;
import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationDTO;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemFactory;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationRowDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationSetDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringLevelRepository;
import apps.sarafrika.elimika.course.service.impl.CourseGradeBookServiceImpl;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemRubricEvaluationStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.EnrollmentStatus;
import apps.sarafrika.elimika.shared.spi.ClassDefinitionLookupService;
import apps.sarafrika.elimika.testsupport.SharedPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.util.ArrayList;
import apps.sarafrika.elimika.course.dto.MasterRubricRequest;
import apps.sarafrika.elimika.course.model.Quiz;
import apps.sarafrika.elimika.course.model.QuizQuestion;
import apps.sarafrika.elimika.course.util.enums.QuestionType;
import apps.sarafrika.elimika.course.dto.CompetencyCriterionRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A task maps the evidence it produces (a rubric criterion's rating, or its own mark) onto the course's
 * competencies. A competency's rules then decide attainment: its aggregation turns the graded evidence
 * into one score, its minimum qualifying tasks and final-evidence rule say whether that score may be
 * judged yet, its threshold decides, and a required competency that is not attained fails the course.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class, apps.sarafrika.elimika.course.internal.CourseEvaluationService.class, apps.sarafrika.elimika.course.internal.RubricVersions.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class, apps.sarafrika.elimika.course.internal.CourseCounterparts.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class, CourseEvaluationIntegrationTest.DraftMocks.class})
@DisplayName("Evaluation: criterion links, evidence plans and required sources")
class CourseEvaluationIntegrationTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    static class DraftMocks {
        @Bean
        apps.sarafrika.elimika.course.service.CourseDraftService courseDraftService() {
            apps.sarafrika.elimika.course.service.CourseDraftService mock = Mockito.mock(apps.sarafrika.elimika.course.service.CourseDraftService.class);
            Mockito.when(mock.resolveEditableCourseUuid(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
            return mock;
        }
        @Bean
        apps.sarafrika.elimika.course.service.CoursePendingEditService coursePendingEditService() {
            return Mockito.mock(apps.sarafrika.elimika.course.service.CoursePendingEditService.class);
        }
    }


    @Autowired private CourseGradeBookServiceImpl gradeBookService;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CourseAssessmentRepository courseAssessmentRepository;
    @Autowired private CourseAssessmentLineItemRepository lineItemRepository;
    @Autowired private CourseAssessmentLineItemScoreRepository lineItemScoreRepository;
    @Autowired private CourseEnrollmentRepository courseEnrollmentRepository;
    @Autowired private AssessmentRubricRepository rubricRepository;
    @Autowired private RubricCriteriaRepository criteriaRepository;
    @Autowired private RubricScoringLevelRepository scoringLevelRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CompetencyAttainmentService attainmentService;
    @Autowired private CourseEvaluationService evaluation;
    @Autowired private RubricCriterionCompetencyLinkRepository linkRepository;
    @Autowired private CourseResultService courseResultService;
    @Autowired private CourseLearningOutcomeRepository outcomeRepository;
    @Autowired private CourseLearningOutcomeCompetencyRepository competencyRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private apps.sarafrika.elimika.course.repository.QuizRepository quizRepository;
    @Autowired private apps.sarafrika.elimika.course.repository.QuizQuestionRepository quizQuestionRepository;

    private UUID courseCreatorUuid;
    private UUID studentUuid;

    /** A rubric with its criteria and levels; max = highest level × criteria. */
    private record Rubric(AssessmentRubric rubric, List<RubricCriteria> criteria, List<RubricScoringLevel> levels) {

        UUID uuid() {
            return rubric.getUuid();
        }

        RubricScoringLevel level(int points) {
            return levels.stream()
                    .filter(l -> l.getPoints().compareTo(BigDecimal.valueOf(points)) == 0)
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("no level worth " + points));
        }
    }

    private record Setup(Course course, CourseAssessment assessment, CourseAssessmentLineItem item,
                         CourseEnrollment enrollment, Rubric technique, Rubric presentation) {
    }

    @BeforeEach
    void seedOwners() {
        UUID creatorUser = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) "
                        + "VALUES (?, 'Test', 'Creator', ?, ?, 'test')",
                creatorUser, "c" + Long.toHexString(System.nanoTime()) + "@example.com", randomUserNo());
        courseCreatorUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, admin_verified, created_by) "
                + "VALUES (?, ?, 'Test Creator', true, 'test')", courseCreatorUuid, creatorUser);

        UUID studentUser = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) "
                        + "VALUES (?, 'Test', 'Student', ?, ?, 'test')",
                studentUser, "s" + Long.toHexString(System.nanoTime()) + "@example.com", randomUserNo());
        studentUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO students (uuid, user_uuid, full_name, created_by) "
                + "VALUES (?, ?, 'Test Student', 'test')", studentUuid, studentUser);
    }

    @Test
    @DisplayName("a criterion links the competencies it shows; the links read back on the course's evaluation and follow the course's competencies")
    void criterionLinksRoundTrip() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "75.00", 1, false);
        CourseLearningOutcomeCompetency reading = competency(outcome, "Note reading", "50.00", 1, false);
        pulse.setRubricUuids(List.of(s.technique().uuid()));
        competencyRepository.saveAndFlush(pulse);
        UUID beat = s.technique().criteria().get(0).getUuid();

        CourseEvaluationDTO read = evaluation.replaceLinks(s.course().getUuid(), beat, new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(pulse.getUuid(), new BigDecimal("2"), true, new BigDecimal("80")),
                new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null))));
        // Technique is linked by a competency; Presentation lists too because the task marks against it.
        assertThat(read.rubrics()).extracting(CourseEvaluationDTO.Rubric::title).containsExactly("Technique", "Presentation");
        assertThat(read.rubrics().getFirst()).satisfies(rubric -> {
            assertThat(rubric.title()).isEqualTo("Technique");
            assertThat(rubric.competencyUuids()).containsExactly(pulse.getUuid());
            assertThat(rubric.levels()).hasSize(s.technique().levels().size());
            assertThat(rubric.criteria()).hasSize(3);
            assertThat(rubric.number()).isEqualTo(1);
            assertThat(rubric.criteria().get(0).code()).isEqualTo("EC-01");
            assertThat(rubric.criteria().get(0).links()).hasSize(2);
            assertThat(rubric.criteria().get(0).links().get(0).competencyName()).isEqualTo("Pulse control");
            assertThat(rubric.criteria().get(0).links().get(0).evidenceWeight()).isEqualByComparingTo("2.00");
            assertThat(rubric.criteria().get(0).links().get(0).required()).isTrue();
            assertThat(rubric.criteria().get(0).links().get(0).minimumPercentage()).isEqualByComparingTo("80.00");
            assertThat(rubric.criteria().get(0).links().get(1).evidenceWeight()).isEqualByComparingTo("1.00");
            assertThat(rubric.criteria().get(0).links().get(1).required()).isFalse();
            // The task marks on every criterion while it has no selection.
            assertThat(rubric.tasks()).singleElement().satisfies(task -> assertThat(task.criteriaUuids()).isEmpty());
            assertThat(rubric.criteria().get(1).taskUuids()).containsExactly(s.item().getUuid());
        });

        // Replacing with fewer links drops the rest; a competency named twice or a stranger is refused.
        evaluation.replaceLinks(s.course().getUuid(), beat, new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null))));
        assertThat(linkRepository.findByCriteriaUuidInOrderByDisplayOrderAscIdAsc(List.of(beat))).hasSize(1);
        assertThatThrownBy(() -> evaluation.replaceLinks(s.course().getUuid(), beat, new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null),
                new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null)))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("once");
        assertThatThrownBy(() -> evaluation.replaceLinks(s.course().getUuid(), beat, new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(UUID.randomUUID(), null, null, null)))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of this course");
        // A criterion of a rubric no competency links cannot carry links for this course.
        assertThatThrownBy(() -> evaluation.replaceLinks(s.course().getUuid(), s.presentation().criteria().get(0).getUuid(),
                new CriterionCompetencyLinksRequest(List.of(new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null)))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("link the rubric");
    }

    @Test
    @DisplayName("a master rubric made from the step gets the default scale, links its competencies and numbers after the others; quizzes list too")
    void masterRubricsAndQuizzes() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "75.00", 1, false);
        pulse.setRubricUuids(List.of(s.technique().uuid()));
        competencyRepository.saveAndFlush(pulse);

        CourseEvaluationDTO read = evaluation.createMasterRubric(s.course().getUuid(),
                new MasterRubricRequest("Sight-reading performance", null, List.of(pulse.getUuid()), null));
        assertThat(read.rubrics()).hasSize(3);
        // Competency-linked rubrics come first (Technique, then the new one), then Presentation, which only a task uses.
        CourseEvaluationDTO.Rubric made = read.rubrics().get(1);
        assertThat(made.number()).isEqualTo(2);
        assertThat(read.rubrics().get(2).title()).isEqualTo("Presentation");
        assertThat(made.title()).isEqualTo("Sight-reading performance");
        assertThat(made.competencyUuids()).containsExactly(pulse.getUuid());
        assertThat(made.levels()).extracting(CourseEvaluationDTO.Level::name)
                .containsExactly("Not demonstrated", "Emerging", "Developing", "Proficient", "Advanced");
        assertThat(made.levels().get(2).passing()).isTrue();
        assertThat(made.criteria()).isEmpty();
        AssessmentRubric stored = rubricRepository.findByUuid(made.uuid()).orElseThrow();
        assertThat(stored.getCourseCreatorUuid()).isEqualTo(s.course().getCourseCreatorUuid());
        assertThat(stored.getFamilyUuid()).isEqualTo(made.uuid());
        // Codes run across the course: the first rubric's three criteria, then any of the next.
        assertThat(read.criteria()).extracting(CourseEvaluationDTO.Criterion::code).containsExactly("EC-01", "EC-02", "EC-03", "EC-04", "EC-05");

        assertThatThrownBy(() -> evaluation.createMasterRubric(s.course().getUuid(),
                new MasterRubricRequest("Stray", null, List.of(UUID.randomUUID()), null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("one of this course's competencies");

        // The task marks against Technique, so it cannot be taken out; the new one can.
        assertThatThrownBy(() -> evaluation.removeMasterRubric(s.course().getUuid(), s.technique().uuid()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("used by 1 task");
        assertThat(evaluation.removeMasterRubric(s.course().getUuid(), made.uuid()).rubrics()).hasSize(2);
        assertThat(competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(s.course().getUuid()).stream()
                .filter(c -> c.getUuid().equals(pulse.getUuid())).findFirst().orElseThrow().getRubricUuids()).containsExactly(s.technique().uuid());

        // Quizzes: an instrument that needs no rubric, listed with its lesson, questions and the tasks that use it.
        Lesson lesson = new Lesson();
        lesson.setCourseUuid(s.course().getUuid());
        lesson.setLessonNumber(1);
        lesson.setTitle("Note values");
        lesson.setStatus(ContentStatus.PUBLISHED);
        lesson.setActive(true);
        lesson = lessonRepository.saveAndFlush(lesson);
        Quiz quiz = new Quiz();
        quiz.setLessonUuid(lesson.getUuid());
        quiz.setTitle("Note values quiz");
        quiz.setStatus(ContentStatus.PUBLISHED);
        quiz.setActive(true);
        quiz = quizRepository.saveAndFlush(quiz);
        QuizQuestion question = new QuizQuestion();
        question.setQuizUuid(quiz.getUuid());
        question.setQuestionText("How many beats in a whole note?");
        question.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        question.setPoints(new BigDecimal("2.00"));
        question.setDisplayOrder(1);
        quizQuestionRepository.saveAndFlush(question);
        CourseAssessmentLineItem quizTask = secondItem(s, "Quiz task");
        quizTask.setQuizUuid(quiz.getUuid());
        quizTask.setItemType(CourseAssessmentLineItemType.QUIZ);
        lineItemRepository.saveAndFlush(quizTask);
        CourseEvaluationDTO withQuiz = evaluation.read(s.course().getUuid());
        assertThat(withQuiz.quizzes()).singleElement().satisfies(q -> {
            assertThat(q.number()).isEqualTo(1);
            assertThat(q.title()).isEqualTo("Note values quiz");
            assertThat(q.lessonNumber()).isEqualTo(1);
            assertThat(q.questions()).isEqualTo(1);
            assertThat(q.totalPoints()).isEqualByComparingTo("2.00");
            assertThat(q.tasks()).singleElement().satisfies(t -> assertThat(t.title()).isEqualTo("Quiz task"));
        });
    }

    @Test
    @DisplayName("a criterion added from a competency lands in its rubric with its descriptors and is linked as evidence")
    void criterionFromCompetency() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "75.00", 1, false);
        // No rubric yet: build one from the step, then the criterion goes into it without naming it.
        assertThatThrownBy(() -> evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(),
                new CompetencyCriterionRequest(null, "Beat consistency", null, null, null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no rubric yet");
        CourseEvaluationDTO built = evaluation.createMasterRubric(s.course().getUuid(),
                new MasterRubricRequest("Pulse control rubric", null, List.of(pulse.getUuid()), null));
        CourseEvaluationDTO.Rubric rubric = built.rubrics().stream().filter(r -> r.title().equals("Pulse control rubric")).findFirst().orElseThrow();
        UUID developing = rubric.levels().get(2).uuid();

        CourseEvaluationDTO read = evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(), new CompetencyCriterionRequest(
                null, "Beat consistency", "Keeps a steady beat through the piece", new BigDecimal("60"), 3,
                List.of(new CompetencyCriterionRequest.Descriptor(developing, "Keeps the beat with occasional drift")),
                new BigDecimal("2"), true, new BigDecimal("80")));
        CourseEvaluationDTO.Rubric after = read.rubrics().stream().filter(r -> r.uuid().equals(rubric.uuid())).findFirst().orElseThrow();
        assertThat(after.criteria()).singleElement().satisfies(c -> {
            assertThat(c.name()).isEqualTo("Beat consistency");
            assertThat(c.observableEvidence()).isEqualTo("Keeps a steady beat through the piece");
            assertThat(c.weightPercentage()).isEqualByComparingTo("60.00");
            assertThat(c.minimumLevelOrder()).isEqualTo(3);
            assertThat(c.descriptors()).singleElement().satisfies(d -> assertThat(d.description()).isEqualTo("Keeps the beat with occasional drift"));
            assertThat(c.links()).singleElement().satisfies(l -> {
                assertThat(l.competencyName()).isEqualTo("Pulse control");
                assertThat(l.evidenceWeight()).isEqualByComparingTo("2.00");
                assertThat(l.required()).isTrue();
                assertThat(l.minimumPercentage()).isEqualByComparingTo("80.00");
            });
        });
        // A second criterion follows in order; a minimum outside the scale and a stranger rubric are refused.
        evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(),
                new CompetencyCriterionRequest(rubric.uuid(), "Tempo stability", null, new BigDecimal("40"), null, null, null, null, null));
        assertThat(evaluation.read(s.course().getUuid()).rubrics().stream().filter(r -> r.uuid().equals(rubric.uuid())).findFirst().orElseThrow()
                .criteria()).extracting(CourseEvaluationDTO.Criterion::displayOrder).containsExactly(1, 2);
        assertThatThrownBy(() -> evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(),
                new CompetencyCriterionRequest(rubric.uuid(), "Too high", null, null, 9, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of the rubric's levels");
        assertThatThrownBy(() -> evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(),
                new CompetencyCriterionRequest(s.presentation().uuid(), "Stray", null, null, null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one");
        // Once learners have been marked against Technique, no criterion can be added to it.
        grade(s, s.item(), 5, 3, 5, 4, 2);
        pulse.setRubricUuids(List.of(rubric.uuid(), s.technique().uuid()));
        competencyRepository.saveAndFlush(pulse);
        assertThatThrownBy(() -> evaluation.addCompetencyCriterion(s.course().getUuid(), pulse.getUuid(),
                new CompetencyCriterionRequest(s.technique().uuid(), "Late", null, null, null, null, null, null, null)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("in use");
    }

    @Test
    @DisplayName("choosing a task's criteria plans its evidence: links become rows, kept rows stay, rows of dropped criteria go")
    void planDerivesEvidenceFromLinks() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "75.00", 1, false);
        CourseLearningOutcomeCompetency reading = competency(outcome, "Note reading", "50.00", 1, false);
        pulse.setRubricUuids(List.of(s.technique().uuid()));
        competencyRepository.saveAndFlush(pulse);
        RubricCriteria beat = s.technique().criteria().get(0);
        RubricCriteria tempo = s.technique().criteria().get(1);
        beat.setWeightPercentage(new BigDecimal("60.00"));
        beat.setMinimumLevelOrder(2);
        criteriaRepository.saveAndFlush(beat);
        tempo.setWeightPercentage(new BigDecimal("20.00"));
        criteriaRepository.saveAndFlush(tempo);
        evaluation.replaceLinks(s.course().getUuid(), beat.getUuid(), new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(pulse.getUuid(), new BigDecimal("2"), true, null))));
        evaluation.replaceLinks(s.course().getUuid(), tempo.getUuid(), new CriterionCompetencyLinksRequest(List.of(
                new CriterionCompetencyLinksRequest.Link(reading.getUuid(), null, null, null))));
        UUID third = s.technique().criteria().get(2).getUuid();

        // Weights left out share 100% in proportion to the master weights; the third criterion has no link.
        CourseEvidencePlanDTO.Result plan = evaluation.plan(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                new CourseEvidencePlanDTO.Request(List.of(
                        new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, beat.getUuid(), null, null, null, null),
                        new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, tempo.getUuid(), null, null, null, null),
                        new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, third, null, null, null, null))));
        assertThat(plan.criteria()).extracting(CourseAssessmentLineItemCriterionDTO::weightPercentage)
                .map(BigDecimal::toPlainString).containsExactly("74.07", "24.69", "1.24");
        assertThat(plan.criteria().get(0).minimumLevelOrder()).isEqualTo(2);
        assertThat(plan.rubricUuids()).containsExactly(s.technique().uuid());
        assertThat(plan.kept()).isEmpty();
        assertThat(plan.added()).hasSize(2);
        assertThat(plan.added().get(0).competencyUuid()).isEqualTo(pulse.getUuid());
        assertThat(plan.added().get(0).required()).isTrue();
        assertThat(plan.added().get(0).evidenceWeight()).isEqualByComparingTo("2.00");
        assertThat(plan.unlinkedCriteria()).containsExactly("Technique criterion 3");
        assertThat(plan.competencies()).extracting(CourseEvidencePlanDTO.Named::name).containsExactly("Pulse control", "Note reading");
        assertThat(plan.outcomes()).extracting(CourseEvidencePlanDTO.Named::code).containsExactly("CLO-01");

        // Saved as the plan says, then re-planned with the second criterion dropped: its row goes, the first row is kept.
        save(s, s.item(), plan.criteria(), plan.evidence());
        CourseEvidencePlanDTO.Result again = evaluation.plan(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                new CourseEvidencePlanDTO.Request(List.of(
                        new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, beat.getUuid(), null, new BigDecimal("100"), null, null))));
        assertThat(again.kept()).singleElement().satisfies(row -> assertThat(row.competencyUuid()).isEqualTo(pulse.getUuid()));
        assertThat(again.removed()).singleElement().satisfies(row -> assertThat(row.competencyUuid()).isEqualTo(reading.getUuid()));
        assertThat(again.added()).isEmpty();
        assertThat(again.evidence()).hasSize(1);
        assertThatThrownBy(() -> evaluation.plan(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                new CourseEvidencePlanDTO.Request(List.of())))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("at least one");
    }

    @Test
    @DisplayName("a required source must reach its own minimum, and a task qualifies only when its evidence reaches the threshold")
    void requiredSourcesAndQualifyingTasks() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "60.00", 1, false);
        // Criterion 0 is required at 90%; criterion 1 is ordinary.
        save(s, s.item(), List.of(
                new CourseAssessmentLineItemEvidenceDTO(pulse.getUuid(), null, null, s.technique().criteria().get(0).getUuid(), null,
                        new BigDecimal("1"), false, true, new BigDecimal("90"), null),
                new CourseAssessmentLineItemEvidenceDTO(pulse.getUuid(), null, null, s.technique().criteria().get(1).getUuid(), null,
                        new BigDecimal("1"), false, false, null, null)));
        grade(s, s.item(), 3, 5, 1, 4, 2);          // criterion 0: 60%, criterion 1: 100% → average 80%, but the required source is below 90
        CourseCompetencyAttainmentDTO decided = one(s, pulse);
        assertThat(decided.scorePercentage()).isEqualByComparingTo("80.00");
        assertThat(decided.qualifyingTasks()).isEqualTo(1);
        assertThat(decided.requiredSourcesMet()).isFalse();
        assertThat(decided.status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);
        assertThat(decided.evidence().get(0).required()).isTrue();
        assertThat(decided.evidence().get(0).minimumPercentage()).isEqualByComparingTo("90.00");

        grade(s, s.item(), 5, 5, 1, 4, 2);          // the required source reaches 100%
        assertThat(one(s, pulse).requiredSourcesMet()).isTrue();
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.ATTAINED);
    }

    // ----------------------------------------------------------- evidence helpers

    private CourseLearningOutcome outcome(Setup s, String description) {
        return outcome(s.course(), description);
    }

    private CourseLearningOutcome outcome(Course course, String description) {
        int next = outcomeRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(course.getUuid()).size() + 1;
        return outcomeRepository.saveAndFlush(new CourseLearningOutcome(course.getUuid(),
                String.format("CLO-%02d", next), description, next));
    }

    private CourseLearningOutcomeCompetency competency(CourseLearningOutcome outcome, String name, String threshold,
                                                       int minimumTasks, boolean finalRequired) {
        int next = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(outcome.getCourseUuid()).size() + 1;
        CourseLearningOutcomeCompetency competency = new CourseLearningOutcomeCompetency(outcome.getCourseUuid(),
                String.format("CMP-%02d", next), name, List.of(outcome.getUuid()), List.of(), next);
        competency.setAttainmentThresholdPercentage(new BigDecimal(threshold));
        competency.setMinimumQualifyingTasks(minimumTasks);
        competency.setFinalEvidenceRequired(finalRequired);
        return competencyRepository.saveAndFlush(competency);
    }

    private CourseAssessmentLineItem secondItem(Setup s, String title) {
        CourseAssessmentLineItem item = new CourseAssessmentLineItem();
        item.setCourseAssessmentUuid(s.assessment().getUuid());
        item.setTitle(title);
        item.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        item.setMaxScore(new BigDecimal("23.00"));
        item.setDisplayOrder(2);
        item.setActive(true);
        return lineItemRepository.saveAndFlush(item);
    }

    private static CourseAssessmentLineItemEvidenceDTO evidence(CourseLearningOutcomeCompetency competency, Rubric rubric,
                                                                int criterionIndex, String weight, boolean finalEvidence) {
        return new CourseAssessmentLineItemEvidenceDTO(competency.getUuid(), null, null, rubric.criteria().get(criterionIndex).getUuid(),
                null, new BigDecimal(weight), finalEvidence, null, null, null);
    }

    private void save(Setup s, CourseAssessmentLineItem item, List<CourseAssessmentLineItemEvidenceDTO> evidence) {
        save(s, item, List.of(), evidence);
    }

    private void save(Setup s, CourseAssessmentLineItem item, List<CourseAssessmentLineItemCriterionDTO> criteria,
                      List<CourseAssessmentLineItemEvidenceDTO> evidence) {
        gradeBookService.updateLineItem(s.course().getUuid(), s.assessment().getUuid(), item.getUuid(),
                CourseAssessmentLineItemFactory.toDTO(item, criteria, evidence));
    }

    /** Grades both rubrics of the task: three Technique ratings then two Presentation ratings, in points. */
    private void grade(Setup s, CourseAssessmentLineItem item, int t0, int t1, int t2, int p0, int p1) {
        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), item.getUuid(),
                s.enrollment().getUuid(), evaluation(s.technique(), selections(s.technique(), t0, t1, t2)));
        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), item.getUuid(),
                s.enrollment().getUuid(), evaluation(s.presentation(), selections(s.presentation(), p0, p1)));
    }

    private CourseCompetencyAttainmentDTO one(Setup s, CourseLearningOutcomeCompetency competency) {
        return attainmentService.attainment(s.course().getUuid(), s.enrollment().getUuid()).stream()
                .filter(row -> row.competencyUuid().equals(competency.getUuid()))
                .findFirst().orElseThrow();
    }

    // ----------------------------------------------------------------- helpers

    private void select(Setup s, List<CourseAssessmentLineItemCriterionDTO> criteria) {
        gradeBookService.updateLineItem(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                CourseAssessmentLineItemFactory.toDTO(s.item(), criteria));
    }

    private static CourseAssessmentLineItemCriterionDTO row(Rubric rubric, int criterionIndex, String weight) {
        return new CourseAssessmentLineItemCriterionDTO(rubric.uuid(), null, rubric.criteria().get(criterionIndex).getUuid(),
                null, new BigDecimal(weight), null, null);
    }

    private static CourseAssessmentLineItemRubricEvaluationRowDTO pick(Rubric rubric, int criterionIndex, int points) {
        return new CourseAssessmentLineItemRubricEvaluationRowDTO(
                null, rubric.criteria().get(criterionIndex).getUuid(), null, rubric.level(points).getUuid(), null, null, null);
    }

    private static CourseAssessmentLineItemRubricEvaluationDTO evaluation(Rubric rubric,
                                                                          List<CourseAssessmentLineItemRubricEvaluationRowDTO> rows) {
        return new CourseAssessmentLineItemRubricEvaluationDTO(null, null, null, rubric.uuid(),
                CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, null, null, null, null, "marked", null, null, rows);
    }

    private static List<CourseAssessmentLineItemRubricEvaluationRowDTO> selections(Rubric rubric, int... points) {
        List<CourseAssessmentLineItemRubricEvaluationRowDTO> rows = new ArrayList<>();
        for (int i = 0; i < points.length; i++) {
            rows.add(new CourseAssessmentLineItemRubricEvaluationRowDTO(
                    null, rubric.criteria().get(i).getUuid(), null, rubric.level(points[i]).getUuid(), null, null, null));
        }
        return rows;
    }

    /** Technique: 3 criteria × top level 5 = 15. Presentation: 2 criteria × top level 4 = 8. */
    private Setup setup() {
        Course course = persistCourse();
        Rubric technique = persistRubric("Technique", 3, List.of(5, 3, 1));
        Rubric presentation = persistRubric("Presentation", 2, List.of(4, 2));

        CourseAssessment assessment = new CourseAssessment();
        assessment.setCourseUuid(course.getUuid());
        assessment.setAssessmentType("performance");
        assessment.setTitle("Practical assignment");
        assessment.setWeightPercentage(new BigDecimal("100.00"));
        assessment.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
        assessment.setRubricUuids(List.of(technique.uuid(), presentation.uuid()));
        assessment.setPerLesson(false);
        assessment.setIsRequired(true);
        assessment.setActive(true);
        assessment.setSyncClassAttendance(false);
        assessment = courseAssessmentRepository.saveAndFlush(assessment);

        CourseAssessmentLineItem item = new CourseAssessmentLineItem();
        item.setCourseAssessmentUuid(assessment.getUuid());
        item.setTitle("Recital");
        item.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        item.setMaxScore(new BigDecimal("23.00"));
        item.setDisplayOrder(1);
        item.setActive(true);
        item = lineItemRepository.saveAndFlush(item);

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudentUuid(studentUuid);
        enrollment.setCourseUuid(course.getUuid());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment = courseEnrollmentRepository.saveAndFlush(enrollment);
        return new Setup(course, assessment, item, enrollment, technique, presentation);
    }

    private Rubric persistRubric(String title, int criteriaCount, List<Integer> levelPoints) {
        AssessmentRubric rubric = new AssessmentRubric();
        rubric.setTitle(title);
        rubric.setRubricType("performance");
        rubric.setCourseCreatorUuid(courseCreatorUuid);
        rubric.setStatus(ContentStatus.PUBLISHED);
        rubric.setIsActive(true);
        rubric.setIsPublic(false);
        rubric.setUsesCustomLevels(true);
        rubric.setTotalWeight(new BigDecimal("100.00"));
        rubric.setWeightUnit("percentage");
        rubric = rubricRepository.saveAndFlush(rubric);

        List<RubricCriteria> criteria = new ArrayList<>();
        for (int i = 1; i <= criteriaCount; i++) {
            RubricCriteria c = new RubricCriteria();
            c.setRubricUuid(rubric.getUuid());
            c.setComponentName(title + " criterion " + i);
            c.setDisplayOrder(i);
            criteria.add(criteriaRepository.saveAndFlush(c));
        }
        List<RubricScoringLevel> levels = new ArrayList<>();
        for (int i = 0; i < levelPoints.size(); i++) {
            RubricScoringLevel l = new RubricScoringLevel();
            l.setRubricUuid(rubric.getUuid());
            l.setName("Level " + levelPoints.get(i));
            l.setPoints(BigDecimal.valueOf(levelPoints.get(i)));
            l.setLevelOrder(i + 1);
            l.setIsPassing(i == 0);
            levels.add(scoringLevelRepository.saveAndFlush(l));
        }
        return new Rubric(rubric, criteria, levels);
    }

    private Course persistCourse() {
        Course course = new Course();
        course.setName("Introduction to Piano");
        course.setCourseCreatorUuid(courseCreatorUuid);
        course.setDescription("Course");
        course.setPrice(new BigDecimal("1500.00"));
        course.setMinimumTrainingFee(new BigDecimal("500.00"));
        course.setCreatorSharePercentage(new BigDecimal("60.00"));
        course.setInstructorSharePercentage(new BigDecimal("40.00"));
        course.setDurationHours(2);
        course.setDurationMinutes(0);
        course.setStatus(ContentStatus.PUBLISHED);
        course.setActive(true);
        course.setAdminApproved(true);
        return courseRepository.saveAndFlush(course);
    }

    private static String randomUserNo() {
        return String.valueOf(100_000_000 + (int) (Math.random() * 899_999_999));
    }
}
