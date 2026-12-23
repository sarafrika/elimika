package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
import apps.sarafrika.elimika.course.internal.CourseAssessmentPreview;
import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentSimulationDTO;
import java.util.Map;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemScoreDTO;
import apps.sarafrika.elimika.course.model.CourseAssessmentPolicy;
import apps.sarafrika.elimika.course.repository.CourseAssessmentPolicyRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentScoreRepository;
import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import apps.sarafrika.elimika.course.util.enums.MandatoryTaskFailure;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.model.CourseAssessmentScore;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemScore;
import apps.sarafrika.elimika.course.util.enums.SelectedAttempt;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Preview and validate: the configuration read as one piece with its problems, and a hypothetical
 * learner run through it with the gradebook's rules.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPreview.class, apps.sarafrika.elimika.course.internal.RubricVersions.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Assessment structure: task classification, work rules, equal shares, must-pass components, criterion gates, retakes")
class CourseStructureIntegrationTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @EnableJpaAuditing
    static class TestConfig {
        @Bean
        @Primary
        AuditorAware<String> auditorAware() {
            return () -> Optional.of("integration-test");
        }

        @Bean
        ClassDefinitionLookupService classDefinitionLookupService() {
            return Mockito.mock(ClassDefinitionLookupService.class);
        }

        @Bean
        apps.sarafrika.elimika.shared.spi.enrollment.EnrollmentLookupService enrollmentLookupService() {
            return Mockito.mock(apps.sarafrika.elimika.shared.spi.enrollment.EnrollmentLookupService.class);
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
    @Autowired private CourseAssessmentPolicyRepository policyRepository;
    @Autowired private CourseAssessmentPreview preview;
    @Autowired private CourseAssessmentScoreRepository courseAssessmentScoreRepository;
    @Autowired private CourseResultService courseResultService;
    @Autowired private CourseLearningOutcomeRepository outcomeRepository;
    @Autowired private CourseLearningOutcomeCompetencyRepository competencyRepository;
    @Autowired private LessonRepository lessonRepository;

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
    @DisplayName("a formative task is left out of the component; optional and missing required tasks follow the work rules")
    void classificationAndWorkRules() {
        Plain p = plain();
        CourseAssessmentLineItem warmUp = task(p, "Warm-up", "50.00", item -> item.setFormative(true));
        CourseAssessmentLineItem extra = task(p, "Extra piece", "100.00", item -> item.setRequired(false));
        score(p, p.task(), "80");

        // The formative task and the optional task with no score play no part; the result can be decided.
        assertThat(componentPercentage(p)).isEqualByComparingTo("80.00");
        assertThat(result(p)).isEqualTo(CourseResultStatus.PASSED);

        // Optional work scored zero by the policy: the optional task counts as 0 of 100.
        policy(p, policy -> policy.setOptionalTaskWithoutScore(OptionalWorkRule.SCORE_ZERO));
        score(p, p.task(), "80");
        assertThat(componentPercentage(p)).isEqualByComparingTo("40.00");

        // A required task with no score holds the result, unless its component scores missing work as zero.
        CourseAssessmentLineItem quiz = task(p, "Quiz", "100.00", item -> {});
        score(p, p.task(), "80");
        assertThat(result(p)).isEqualTo(CourseResultStatus.IN_PROGRESS);
        p.component().setMissingWork(MissingWorkRule.SCORE_ZERO);
        courseAssessmentRepository.saveAndFlush(p.component());
        score(p, p.task(), "80");
        assertThat(componentPercentage(p)).isEqualByComparingTo("26.67");      // 80 of 300
        assertThat(result(p)).isEqualTo(CourseResultStatus.PASSED);
        assertThat(warmUp.getUuid()).isNotEqualTo(extra.getUuid()).isNotEqualTo(quiz.getUuid());
    }

    @Test
    @DisplayName("an equal-shares component averages the task percentages; a must-pass component below its mark fails the course")
    void equalSharesAndComponentPassMark() {
        Plain p = plain();
        p.component().setAggregationStrategy(CourseAssessmentAggregationStrategy.EQUAL);
        courseAssessmentRepository.saveAndFlush(p.component());
        CourseAssessmentLineItem etude = task(p, "Etude", "50.00", item -> {});
        score(p, p.task(), "80");
        score(p, etude, "30");                                                  // 60%
        assertThat(componentPercentage(p)).isEqualByComparingTo("70.00");
        assertThat(result(p)).isEqualTo(CourseResultStatus.PASSED);

        p.component().setMustPass(true);
        p.component().setPassMarkPercentage(new BigDecimal("85.00"));
        courseAssessmentRepository.saveAndFlush(p.component());
        score(p, etude, "30");
        assertThat(result(p)).isEqualTo(CourseResultStatus.FAILED);
        score(p, etude, "50");                                                  // 100% → mean 90
        assertThat(componentPercentage(p)).isEqualByComparingTo("90.00");
        assertThat(result(p)).isEqualTo(CourseResultStatus.PASSED);
    }

    @Test
    @DisplayName("a task or component that forbids retakes refuses a second grade")
    void reassessmentCanBeForbidden() {
        Plain p = plain();
        p.task().setAllowReassessment(false);
        lineItemRepository.saveAndFlush(p.task());
        score(p, p.task(), "60");
        assertThatThrownBy(() -> score(p, p.task(), "70"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("cannot be retaken");

        CourseAssessmentLineItem etude = task(p, "Etude", "50.00", item -> {});
        p.component().setAllowReassessment(false);
        courseAssessmentRepository.saveAndFlush(p.component());
        score(p, etude, "30");
        assertThatThrownBy(() -> score(p, etude, "40"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("cannot be retaken");
    }

    @Test
    @DisplayName("a rating below a criterion minimum fails the task's gate: the course is held, or the task scores zero, by policy")
    void criterionMinimumGate() {
        Setup s = setup();
        // Criterion 0 must reach the 5-point level (level order 1 in this rubric); criterion 1 has no minimum.
        select(s, List.of(
                new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, s.technique().criteria().get(0).getUuid(), null, new BigDecimal("40"), 1, null),
                new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, s.technique().criteria().get(1).getUuid(), null, new BigDecimal("30"), null, null),
                new CourseAssessmentLineItemCriterionDTO(s.technique().uuid(), null, s.technique().criteria().get(2).getUuid(), null, new BigDecimal("30"), null, null)));
        grade(s, s.item(), 3, 5, 5, 4, 4);          // criterion 0 rated 3 of 5: below the minimum
        CourseAssessmentLineItemScore score = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()).orElseThrow();
        assertThat(score.getCriteriaGateFailed()).isTrue();
        assertThat(score.getPercentage()).isGreaterThan(BigDecimal.ZERO);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.FAILED);

        // Zeroing the task instead: the component scores nothing, but the course is not held.
        CourseAssessmentPolicy policy = policyRepository.findByCourseUuid(s.course().getUuid()).orElseGet(CourseAssessmentPolicy::new);
        policy.setCourseUuid(s.course().getUuid());
        policy.setMandatoryCriterionFailure(MandatoryTaskFailure.ZERO_TASK);
        policyRepository.saveAndFlush(policy);
        grade(s, s.item(), 3, 5, 5, 4, 4);
        assertThat(courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuid(s.enrollment().getUuid(), s.assessment().getUuid())
                .map(CourseAssessmentScore::getPercentage).orElseThrow()).isEqualByComparingTo("0.00");
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.PASSED);

        // Meeting the minimum clears the gate.
        grade(s, s.item(), 5, 5, 5, 4, 4);
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()).orElseThrow()
                .getCriteriaGateFailed()).isFalse();
    }

    // ------------------------------------------------------------ structure helpers

    private CourseAssessmentLineItem task(Plain p, String title, String maxScore, java.util.function.Consumer<CourseAssessmentLineItem> edit) {
        CourseAssessmentLineItem item = new CourseAssessmentLineItem();
        item.setCourseAssessmentUuid(p.component().getUuid());
        item.setTitle(title);
        item.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        item.setMaxScore(new BigDecimal(maxScore));
        item.setDisplayOrder(lineItemRepository.findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(p.component().getUuid()).size() + 1);
        item.setActive(true);
        edit.accept(item);
        return lineItemRepository.saveAndFlush(item);
    }

    private BigDecimal componentPercentage(Plain p) {
        return courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuid(p.enrollment().getUuid(), p.component().getUuid())
                .map(CourseAssessmentScore::getPercentage).orElse(null);
    }

    private CourseResultStatus result(Plain p) {
        return courseResultService.decide(courseEnrollmentRepository.findByUuid(p.enrollment().getUuid()).orElseThrow(),
                List.of(p.component(), p.attendance()));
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

    // ----------------------------------------------------------- preview helpers

    private void save(Course course, CourseAssessment component, CourseAssessmentLineItem item,
                      List<CourseAssessmentLineItemEvidenceDTO> evidence) {
        gradeBookService.updateLineItem(course.getUuid(), component.getUuid(), item.getUuid(),
                CourseAssessmentLineItemFactory.toDTO(item, List.of(), evidence));
    }

    // ------------------------------------------------------------ policy helpers

    /** A course with one raw-scored required task and an attendance component with one session. */
    private record Plain(Course course, CourseAssessment component, CourseAssessmentLineItem task,
                         CourseAssessment attendance, CourseAssessmentLineItem session, CourseEnrollment enrollment) {
    }

    private Plain plain() {
        Course course = persistCourse();
        course.setPassMark(null);
        course = courseRepository.saveAndFlush(course);

        CourseAssessment component = new CourseAssessment();
        component.setCourseUuid(course.getUuid());
        component.setAssessmentType("practical");
        component.setTitle("Practicals");
        component.setWeightPercentage(new BigDecimal("90.00"));
        component.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
        component.setRubricUuids(List.of());
        component.setPerLesson(false);
        component.setIsRequired(true);
        component.setActive(true);
        component.setSyncClassAttendance(false);
        component = courseAssessmentRepository.saveAndFlush(component);

        CourseAssessmentLineItem task = new CourseAssessmentLineItem();
        task.setCourseAssessmentUuid(component.getUuid());
        task.setTitle("Recital");
        task.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        task.setMaxScore(new BigDecimal("100.00"));
        task.setDisplayOrder(1);
        task.setActive(true);
        task = lineItemRepository.saveAndFlush(task);

        CourseAssessment attendance = new CourseAssessment();
        attendance.setCourseUuid(course.getUuid());
        attendance.setAssessmentType("attendance");
        attendance.setTitle("Attendance");
        attendance.setWeightPercentage(new BigDecimal("10.00"));
        attendance.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
        attendance.setRubricUuids(List.of());
        attendance.setPerLesson(false);
        attendance.setIsRequired(false);
        attendance.setActive(true);
        attendance.setSyncClassAttendance(true);
        attendance = courseAssessmentRepository.saveAndFlush(attendance);

        CourseAssessmentLineItem session = new CourseAssessmentLineItem();
        session.setCourseAssessmentUuid(attendance.getUuid());
        session.setTitle("Sessions");
        session.setItemType(CourseAssessmentLineItemType.MANUAL);
        session.setMaxScore(new BigDecimal("2.00"));
        session.setDisplayOrder(1);
        session.setActive(true);
        session = lineItemRepository.saveAndFlush(session);

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudentUuid(studentUuid);
        enrollment.setCourseUuid(course.getUuid());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment = courseEnrollmentRepository.saveAndFlush(enrollment);
        return new Plain(course, component, task, attendance, session, enrollment);
    }

    private void policy(Plain p, java.util.function.Consumer<CourseAssessmentPolicy> edit) {
        CourseAssessmentPolicy policy = policyRepository.findByCourseUuid(p.course().getUuid()).orElseGet(CourseAssessmentPolicy::new);
        policy.setCourseUuid(p.course().getUuid());
        edit.accept(policy);
        policyRepository.saveAndFlush(policy);
    }

    private void score(Plain p, CourseAssessmentLineItem item, String score) {
        score(p, item, score, item.getMaxScore().toPlainString());
    }

    private void score(Plain p, CourseAssessmentLineItem item, String score, String max) {
        CourseAssessment component = courseAssessmentRepository.findByUuid(item.getCourseAssessmentUuid()).orElseThrow();
        gradeBookService.upsertLineItemScore(p.course().getUuid(), component.getUuid(), item.getUuid(), p.enrollment().getUuid(),
                new CourseAssessmentLineItemScoreDTO(null, item.getUuid(), p.enrollment().getUuid(), new BigDecimal(score),
                        new BigDecimal(max), null, null, null, null, null, null, null, null, null, null));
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
