package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationDTO;
import apps.sarafrika.elimika.course.factory.CourseAssessmentLineItemFactory;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationRowDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemRubricEvaluationSetDTO;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.model.Assignment;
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
 * A task may pick the criteria it is marked on from its rubrics and weight them. Only those criteria are
 * required when grading, and each contributes its share of the top level's points, so the task's
 * percentage is the weighted average of the ratings. A task without a selection keeps the whole-rubric rule.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Marking a task on its own selection of rubric criteria")
class TaskCriteriaGradingIntegrationTest {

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
    @Autowired private LessonRepository lessonRepository;
    @Autowired private AssignmentRepository assignmentRepository;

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
    @DisplayName("only the selected criteria are graded, each weighted; the task scores the weighted average")
    void weightedSelection() {
        Setup s = setup();
        select(s, List.of(
                row(s.technique(), 0, "50"),
                row(s.technique(), 2, "30"),
                row(s.presentation(), 1, "20")));

        // Technique: c1 at 5/5 (50%) and c3 at 3/5 (30%) → 3.40 of 4.00. Presentation: c2 at 2/4 (20%) → 0.40 of 0.80.
        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                s.enrollment().getUuid(), evaluation(s.technique(), List.of(pick(s.technique(), 0, 5), pick(s.technique(), 2, 3))));
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid())).isEmpty();

        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                s.enrollment().getUuid(), evaluation(s.presentation(), List.of(pick(s.presentation(), 1, 2))));
        var score = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(s.item().getUuid(), s.enrollment().getUuid()).orElseThrow();
        assertThat(score.getScore()).isEqualByComparingTo("3.80");
        assertThat(score.getMaxScore()).isEqualByComparingTo("4.80");
        assertThat(score.getPercentage()).isEqualByComparingTo("79.17");

        var set = gradeBookService.getLineItemRubricEvaluations(s.course().getUuid(), s.assessment().getUuid(),
                s.item().getUuid(), s.enrollment().getUuid());
        assertThat(set.evaluations()).hasSize(2);
        assertThat(set.evaluations().get(0).criteriaSelections()).hasSize(2);
        assertThat(gradeBookService.getLineItems(s.course().getUuid(), s.assessment().getUuid()).getFirst().criteria())
                .extracting(c -> c.criteriaName() + "=" + c.weightPercentage().stripTrailingZeros().toPlainString())
                .containsExactly("Technique criterion 1=50", "Technique criterion 3=30", "Presentation criterion 2=20");
    }

    @Test
    @DisplayName("a selection must weigh 100%, name each criterion once, from one of the task's rubrics; grading must match it")
    void selectionRules() {
        Setup s = setup();
        assertThatThrownBy(() -> select(s, List.of(row(s.technique(), 0, "60"), row(s.presentation(), 0, "30"))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("100%");
        assertThatThrownBy(() -> select(s, List.of(row(s.technique(), 0, "50"), row(s.technique(), 0, "50"))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("once");
        Rubric other = persistRubric("Other", 1, List.of(2));
        assertThatThrownBy(() -> select(s, List.of(row(other, 0, "100"))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of this task's rubrics");
        assertThatThrownBy(() -> select(s, List.of(new CourseAssessmentLineItemCriterionDTO(
                s.technique().uuid(), null, s.presentation().criteria().get(0).getUuid(), null, new BigDecimal("100"), null, null))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("does not belong");

        select(s, List.of(row(s.technique(), 0, "70"), row(s.technique(), 1, "30")));
        // A rating for an unselected criterion, or a missing selected one, is refused.
        assertThatThrownBy(() -> gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(),
                s.item().getUuid(), s.enrollment().getUuid(), evaluation(s.technique(), List.of(pick(s.technique(), 0, 5), pick(s.technique(), 2, 3)))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(),
                s.item().getUuid(), s.enrollment().getUuid(), evaluation(s.technique(), List.of(pick(s.technique(), 0, 5)))))
                .isInstanceOf(IllegalArgumentException.class);
        // Clearing the selection restores the whole-rubric rule.
        select(s, List.of());
        gradeBookService.upsertLineItemRubricEvaluation(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                s.enrollment().getUuid(), evaluation(s.technique(), List.of(pick(s.technique(), 0, 5), pick(s.technique(), 1, 3), pick(s.technique(), 2, 1))));
    }

    @Test
    @DisplayName("an update that takes a lesson cell another task holds is refused by the rule, not by the database")
    void lessonCellRefusedOnUpdate() {
        Setup s = setup();
        Lesson lesson = new Lesson();
        lesson.setCourseUuid(s.course().getUuid());
        lesson.setLessonNumber(6);
        lesson.setTitle("The eight-bar piece");
        lesson.setStatus(ContentStatus.PUBLISHED);
        lesson.setActive(true);
        lesson = lessonRepository.saveAndFlush(lesson);

        // Only a per-lesson component keeps one cell per lesson; any other component may hold several tasks of a lesson.
        CourseAssessment perLesson = courseAssessmentRepository.findByUuid(s.assessment().getUuid()).orElseThrow();
        perLesson.setPerLesson(true);
        courseAssessmentRepository.saveAndFlush(perLesson);

        CourseAssessmentLineItem holder = new CourseAssessmentLineItem();
        holder.setCourseAssessmentUuid(s.assessment().getUuid());
        holder.setTitle("Sight-reading");
        holder.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        holder.setLessonUuid(lesson.getUuid());
        holder.setMaxScore(new BigDecimal("23.00"));
        holder.setDisplayOrder(2);
        holder.setActive(true);
        lineItemRepository.saveAndFlush(holder);

        CourseAssessmentLineItem wanted = new CourseAssessmentLineItem();
        wanted.setCourseAssessmentUuid(s.item().getCourseAssessmentUuid());
        wanted.setTitle(s.item().getTitle());
        wanted.setItemType(s.item().getItemType());
        wanted.setMaxScore(s.item().getMaxScore());
        wanted.setDisplayOrder(s.item().getDisplayOrder());
        wanted.setActive(true);
        wanted.setLessonUuid(lesson.getUuid());
        assertThatThrownBy(() -> gradeBookService.updateLineItem(s.course().getUuid(), s.assessment().getUuid(), s.item().getUuid(),
                CourseAssessmentLineItemFactory.toDTO(wanted, List.of())))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("cell for lesson 6");
        assertThat(lineItemRepository.findByUuid(s.item().getUuid()).orElseThrow().getLessonUuid()).isNull();
    }

    @Test
    @DisplayName("a task's own rubric pointer follows the first rubric its gradebook line item marks against")
    void lineItemRubricMirrorsOntoTheTask() {
        Setup s = setup();
        Lesson lesson = new Lesson();
        lesson.setCourseUuid(s.course().getUuid());
        lesson.setLessonNumber(2);
        lesson.setTitle("Whole and half notes");
        lesson.setStatus(ContentStatus.PUBLISHED);
        lesson.setActive(true);
        lesson = lessonRepository.saveAndFlush(lesson);
        Assignment assignment = new Assignment();
        assignment.setLessonUuid(lesson.getUuid());
        assignment.setTitle("Whole and half note piece");
        assignment.setMaxPoints(new BigDecimal("100.00"));
        assignment.setIsPublished(true);
        assignment = assignmentRepository.saveAndFlush(assignment);
        assertThat(assignment.getRubricUuid()).isNull();

        CourseAssessmentLineItem item = new CourseAssessmentLineItem();
        item.setCourseAssessmentUuid(s.assessment().getUuid());
        item.setTitle(assignment.getTitle());
        item.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        item.setAssignmentUuid(assignment.getUuid());
        item.setLessonUuid(lesson.getUuid());
        item.setRubricUuids(new ArrayList<>(List.of(s.presentation().uuid(), s.technique().uuid())));
        item.setMaxScore(new BigDecimal("100.00"));
        item.setDisplayOrder(3);
        item.setActive(true);
        gradeBookService.createLineItem(s.course().getUuid(), s.assessment().getUuid(), CourseAssessmentLineItemFactory.toDTO(item));
        assertThat(assignmentRepository.findByUuid(assignment.getUuid()).orElseThrow().getRubricUuid()).isEqualTo(s.presentation().uuid());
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
