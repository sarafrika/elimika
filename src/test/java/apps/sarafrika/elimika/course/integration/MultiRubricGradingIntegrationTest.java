package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationRowDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationSetDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseEnrollment;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.model.RubricScoringLevel;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemScoreRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseEnrollmentRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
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
 * A component with several rubrics marks each piece of work against all of them. The line item is
 * graded once every rubric is completed, scoring the points across them over the sum of their maximums.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Marking a piece of work against several rubrics")
class MultiRubricGradingIntegrationTest {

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
    @DisplayName("the item is graded only once every rubric is completed, scoring Σ points / Σ maximums")
    void gradedOnceAllRubricsAreCompleted() {
        Setup s = setup();

        CourseAssessmentLineItemRubricEvaluationDTO technique = grade(s, s.technique(), 5, 3, 3);
        assertThat(technique.score()).isEqualByComparingTo("11");
        assertThat(technique.maxScore()).isEqualByComparingTo("15");
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()))
                .as("one of two rubrics marked: not graded yet").isEmpty();
        CourseAssessmentLineItemRubricEvaluationSetDTO halfway = evaluations(s);
        assertThat(halfway.status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
        assertThat(halfway.score()).isNull();

        grade(s, s.presentation(), 4, 2);

        CourseAssessmentLineItemRubricEvaluationSetDTO done = evaluations(s);
        assertThat(done.status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        assertThat(done.score()).isEqualByComparingTo("17");
        assertThat(done.maxScore()).isEqualByComparingTo("23");
        assertThat(done.percentage()).isEqualByComparingTo("73.91");
        assertThat(done.evaluations()).extracting(CourseAssessmentLineItemRubricEvaluationDTO::rubricUuid)
                .containsExactly(s.technique().uuid(), s.presentation().uuid());
        assertThat(gradeBookService.getEnrollmentGradeBook(s.course().getUuid(), s.enrollment().getUuid()).finalGrade())
                .isEqualByComparingTo("73.91");
    }

    @Test
    @DisplayName("all rubrics can be saved together; a draft rubric keeps the item ungraded")
    void savesSeveralRubricsInOneCall() {
        Setup s = setup();

        CourseAssessmentLineItemRubricEvaluationSetDTO partial = gradeBookService.upsertLineItemRubricEvaluations(
                s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(), s.enrollment().getUuid(),
                set(evaluation(s.technique(), CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, 5, 5, 5),
                        evaluation(s.presentation(), CourseAssessmentLineItemRubricEvaluationStatus.PENDING, 4)));
        assertThat(partial.status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
        assertThat(partial.score()).isNull();

        CourseAssessmentLineItemRubricEvaluationSetDTO complete = gradeBookService.upsertLineItemRubricEvaluations(
                s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(), s.enrollment().getUuid(),
                set(evaluation(s.presentation(), CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, 4, 4)));
        assertThat(complete.status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        assertThat(complete.score()).isEqualByComparingTo("23");
        assertThat(complete.maxScore()).isEqualByComparingTo("23");
    }

    @Test
    @DisplayName("with several rubrics an evaluation must name one of the item's rubrics, once")
    void evaluationMustNameAnAttachedRubric() {
        Setup s = setup();
        Rubric stray = persistRubric("Stray", 1, List.of(2, 1));

        assertThatThrownBy(() -> grade(s, null, s.technique(), 5, 5, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("several rubrics");
        assertThatThrownBy(() -> grade(s, stray.uuid(), stray, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not attached");
        assertThatThrownBy(() -> gradeBookService.upsertLineItemRubricEvaluations(
                s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(), s.enrollment().getUuid(),
                set(evaluation(s.technique(), CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, 5, 5, 5),
                        evaluation(s.technique(), CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED, 1, 1, 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("only once");
    }

    @Test
    @DisplayName("a line item's own rubrics replace the component's")
    void lineItemRubricsOverrideTheComponent() {
        Setup s = setup();
        CourseAssessmentLineItem item = s.item();
        item.setRubricUuids(List.of(s.presentation().uuid()));
        lineItemRepository.saveAndFlush(item);

        grade(s, s.presentation(), 2, 2);

        CourseAssessmentLineItemRubricEvaluationSetDTO done = evaluations(s);
        assertThat(done.status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED);
        assertThat(done.score()).isEqualByComparingTo("4");
        assertThat(done.maxScore()).isEqualByComparingTo("8");
        assertThat(done.evaluations()).hasSize(1);
    }

    @Test
    @DisplayName("attaching another rubric after grading reopens the item on its next save")
    void addedRubricReopensGradedItem() {
        Setup s = setup();
        CourseAssessment assessment = s.assessment();
        assessment.setRubricUuids(List.of(s.technique().uuid()));
        courseAssessmentRepository.saveAndFlush(assessment);
        grade(s, null, s.technique(), 5, 5, 5);
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()))
                .isPresent();

        assessment.setRubricUuids(List.of(s.technique().uuid(), s.presentation().uuid()));
        courseAssessmentRepository.saveAndFlush(assessment);
        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                s.enrollment().getUuid(), evaluation(s.presentation(), CourseAssessmentLineItemRubricEvaluationStatus.PENDING, 4));

        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()))
                .as("one rubric still open: the stale score no longer counts").isEmpty();
        assertThat(evaluations(s).status()).isEqualTo(CourseAssessmentLineItemRubricEvaluationStatus.PENDING);
    }

    @Test
    @DisplayName("a rubric attached to a component counts as in use")
    void attachedRubricIsInUse() {
        Setup s = setup();
        Rubric unused = persistRubric("Unused", 1, List.of(1));

        assertThat(rubricRepository.isUsedByCourseAssessments(s.presentation().uuid())).isTrue();
        assertThat(rubricRepository.isUsedByCourseAssessments(unused.uuid())).isFalse();
        assertThat(rubricRepository.findCourseUuidsUsingRubric(s.presentation().uuid())).contains(s.course().getUuid());
    }

    private CourseAssessmentLineItemRubricEvaluationSetDTO evaluations(Setup s) {
        return gradeBookService.getLineItemRubricEvaluations(
                s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(), s.enrollment().getUuid());
    }

    private CourseAssessmentLineItemRubricEvaluationDTO grade(Setup s, Rubric rubric, int... points) {
        return grade(s, rubric.uuid(), rubric, points);
    }

    private CourseAssessmentLineItemRubricEvaluationDTO grade(Setup s, UUID rubricUuid, Rubric rubric, int... points) {
        return gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(),
                s.item().getUuid(), s.enrollment().getUuid(), new CourseAssessmentLineItemRubricEvaluationDTO(
                        null, null, null, rubricUuid, CourseAssessmentLineItemRubricEvaluationStatus.COMPLETED,
                        null, null, null, null, rubric.rubric().getTitle() + " marked", null, null,
                        selections(rubric, points)));
    }

    private static CourseAssessmentLineItemRubricEvaluationDTO evaluation(
            Rubric rubric, CourseAssessmentLineItemRubricEvaluationStatus status, int... points) {
        return new CourseAssessmentLineItemRubricEvaluationDTO(null, null, null, rubric.uuid(), status,
                null, null, null, null, null, null, null, selections(rubric, points));
    }

    private static CourseAssessmentLineItemRubricEvaluationSetDTO set(CourseAssessmentLineItemRubricEvaluationDTO... evaluations) {
        return new CourseAssessmentLineItemRubricEvaluationSetDTO(null, null, null, null, null, null, List.of(evaluations));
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
