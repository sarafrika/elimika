package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseTaskDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskRequest;
import apps.sarafrika.elimika.course.internal.CourseTaskService;
import apps.sarafrika.elimika.course.model.Assignment;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.repository.AssignmentRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.service.impl.CourseGradeBookServiceImpl;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.util.enums.TaskSubmissionType;
import apps.sarafrika.elimika.shared.spi.ClassDefinitionLookupService;
import apps.sarafrika.elimika.testsupport.SharedPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The builder's tasks: created under a lesson and a component, with a backing assignment when the work is submitted. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class,
        apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPreview.class,
        apps.sarafrika.elimika.course.internal.RubricVersions.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class, apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        CourseTaskService.class, CourseTaskIntegrationTest.TestConfig.class})
@DisplayName("Assessment tasks: a line item under a lesson with what the learner does")
class CourseTaskIntegrationTest {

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

    @Autowired private CourseTaskService tasks;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CourseAssessmentRepository assessmentRepository;
    @Autowired private CourseAssessmentLineItemRepository lineItemRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private JdbcTemplate jdbc;

    private UUID courseCreatorUuid;

    @BeforeEach
    void seedOwners() {
        UUID creatorUser = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) VALUES (?, 'Test', 'Creator', ?, ?, 'test')",
                creatorUser, "c" + Long.toHexString(System.nanoTime()) + "@example.com", String.valueOf(100_000_000 + (int) (Math.random() * 899_999_999)));
        courseCreatorUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, admin_verified, created_by) VALUES (?, ?, 'Test Creator', true, 'test')",
                courseCreatorUuid, creatorUser);
    }

    @Test
    @DisplayName("a submitted task gets a backing assignment; an observed one does not; the list codes them in lesson order")
    void createListAndCode() {
        Course course = persistCourse();
        Lesson first = lesson(course, 1, "Note values");
        Lesson second = lesson(course, 2, "Pulse and rhythm");
        CourseAssessment practicals = component(course, "Lesson practicals", "60.00", false);
        CourseAssessment attendance = component(course, "Attendance", "40.00", true);

        CourseTaskDTO performance = tasks.create(course.getUuid(), request("Rhythm performance", second.getUuid(), practicals.getUuid(),
                TaskSubmissionType.VIDEO, "<p>Play the piece.</p>", LocalDateTime.of(2027, 1, 20, 23, 59), 30));
        CourseTaskDTO observed = tasks.create(course.getUuid(), request("Clap and count", first.getUuid(), practicals.getUuid(),
                TaskSubmissionType.OBSERVATION, null, null, 10));

        assertThat(performance.kind()).isEqualTo("rubric");
        assertThat(performance.itemType()).isEqualTo(CourseAssessmentLineItemType.ASSIGNMENT);
        assertThat(performance.assignmentUuid()).isNotNull();
        Assignment backing = assignmentRepository.findByUuid(performance.assignmentUuid()).orElseThrow();
        assertThat(backing.getLessonUuid()).isEqualTo(second.getUuid());
        assertThat(backing.getTitle()).isEqualTo("Rhythm performance");
        assertThat(backing.getInstructions()).isEqualTo("<p>Play the piece.</p>");
        assertThat(backing.getSubmissionTypes()).containsExactly("VIDEO");
        assertThat(backing.getIsPublished()).isFalse();
        assertThat(performance.instrument()).isEqualTo("No rubric chosen");
        assertThat(performance.deliveryContext()).isEqualTo(TaskDeliveryContext.INDEPENDENT);

        assertThat(observed.itemType()).isEqualTo(CourseAssessmentLineItemType.PERFORMANCE);
        assertThat(observed.assignmentUuid()).isNull();

        List<CourseTaskDTO> listed = tasks.list(course.getUuid());
        assertThat(listed).extracting(CourseTaskDTO::code).containsExactly("AT-01", "AT-02");
        assertThat(listed.getFirst().title()).isEqualTo("Clap and count");       // lesson 1 first
        assertThat(listed.getFirst().lessonNumber()).isEqualTo(1);
        assertThat(listed.getFirst().componentTitle()).isEqualTo("Lesson practicals");
        assertThat(listed.get(1).courseContributionPercentage()).isEqualByComparingTo("30.00");   // 60% × half the points
        assertThat(listed.get(1).issues()).isNotEmpty();                                        // no evidence yet

        assertThatThrownBy(() -> tasks.create(course.getUuid(), request("Roll call", first.getUuid(), attendance.getUuid(), TaskSubmissionType.FILE, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("scored from attendance");

        // A lesson may hold several tasks under one component.
        CourseTaskDTO extra = tasks.create(course.getUuid(), request("Clap and count check", first.getUuid(), practicals.getUuid(),
                TaskSubmissionType.OBSERVATION, null, null, 5));
        assertThat(extra.lessonNumber()).isEqualTo(1);
        assertThat(tasks.list(course.getUuid())).extracting(CourseTaskDTO::code).containsExactly("AT-01", "AT-02", "AT-03");

        // Under a weighted component a new task takes the free weight, then an equal share once the 100% is used up.
        CourseAssessment quizzes = component(course, "Lesson quizzes", "0.00", false);
        quizzes.setAggregationStrategy(CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE);
        assessmentRepository.saveAndFlush(quizzes);
        CourseTaskDTO q1 = tasks.create(course.getUuid(), request("Quiz one", first.getUuid(), quizzes.getUuid(), TaskSubmissionType.QUIZ, null, null, null));
        assertThat(q1.weightPercentage()).isEqualByComparingTo("100.00");
        CourseTaskDTO q2 = tasks.create(course.getUuid(), request("Quiz two", second.getUuid(), quizzes.getUuid(), TaskSubmissionType.QUIZ, null, null, null));
        assertThat(q2.weightPercentage()).isEqualByComparingTo("50.00");
        assertThat(q2.kind()).isEqualTo("quiz");
        assertThat(q2.instrument()).isEqualTo("No quiz chosen");
    }

    @Test
    @DisplayName("an update keeps what it omits, follows the backing assignment, and can move the task to another component")
    void updateMoveAndDelete() {
        Course course = persistCourse();
        Lesson lesson = lesson(course, 1, "Sight reading");
        CourseAssessment practicals = component(course, "Lesson practicals", "70.00", false);
        CourseAssessment finals = component(course, "End practical", "30.00", false);
        CourseTaskDTO created = tasks.create(course.getUuid(), request("Sight reading", lesson.getUuid(), practicals.getUuid(),
                TaskSubmissionType.AUDIO, "<p>Record it.</p>", null, 15));

        CourseTaskDTO updated = tasks.update(course.getUuid(), created.lineItemUuid(), new CourseTaskRequest("Unfamiliar piece", null, finals.getUuid(),
                null, "<p>Record the unfamiliar piece.</p>", "Sheet music", LocalDateTime.of(2027, 2, 1, 12, 0), null, TaskDeliveryContext.CLASS,
                null, null, new BigDecimal("60.00"), true, null, null, true, null, null, null, null, null, null, null));
        assertThat(updated.title()).isEqualTo("Unfamiliar piece");
        assertThat(updated.componentUuid()).isEqualTo(finals.getUuid());
        assertThat(updated.expectedMinutes()).isEqualTo(15);                 // kept
        assertThat(updated.submissionType()).isEqualTo(TaskSubmissionType.AUDIO);
        assertThat(updated.resources()).isEqualTo("Sheet music");
        assertThat(updated.mandatoryPass()).isTrue();
        assertThat(updated.finalAssessment()).isTrue();
        assertThat(updated.deliveryContext()).isEqualTo(TaskDeliveryContext.CLASS);
        Assignment backing = assignmentRepository.findByUuid(updated.assignmentUuid()).orElseThrow();
        assertThat(backing.getTitle()).isEqualTo("Unfamiliar piece");
        assertThat(backing.getInstructions()).isEqualTo("<p>Record the unfamiliar piece.</p>");
        assertThat(backing.getDueDate()).isEqualTo(LocalDateTime.of(2027, 2, 1, 12, 0));
        CourseAssessmentLineItem item = lineItemRepository.findByUuid(created.lineItemUuid()).orElseThrow();
        assertThat(item.getCourseAssessmentUuid()).isEqualTo(finals.getUuid());

        tasks.delete(course.getUuid(), created.lineItemUuid());
        assertThat(tasks.list(course.getUuid())).isEmpty();
        assertThat(assignmentRepository.findByUuid(updated.assignmentUuid())).isEmpty();
    }

    private static CourseTaskRequest request(String title, UUID lesson, UUID component, TaskSubmissionType submission, String instructions,
                                             LocalDateTime due, Integer minutes) {
        return new CourseTaskRequest(title, lesson, component, submission, instructions, null, due, minutes, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null);
    }

    private Lesson lesson(Course course, int number, String title) {
        Lesson lesson = new Lesson();
        lesson.setCourseUuid(course.getUuid());
        lesson.setLessonNumber(number);
        lesson.setTitle(title);
        lesson.setStatus(ContentStatus.PUBLISHED);
        lesson.setActive(true);
        return lessonRepository.saveAndFlush(lesson);
    }

    private CourseAssessment component(Course course, String title, String weight, boolean attendance) {
        CourseAssessment component = new CourseAssessment();
        component.setCourseUuid(course.getUuid());
        component.setAssessmentType(attendance ? "attendance" : "practical");
        component.setTitle(title);
        component.setWeightPercentage(new BigDecimal(weight));
        component.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
        component.setRubricUuids(List.of());
        component.setPerLesson(false);
        component.setIsRequired(true);
        component.setActive(true);
        component.setSyncClassAttendance(attendance);
        return assessmentRepository.saveAndFlush(component);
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
}
