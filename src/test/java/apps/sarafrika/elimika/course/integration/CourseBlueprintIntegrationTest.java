package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseTaskDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskRequest;
import apps.sarafrika.elimika.course.dto.CourseBlueprintDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyMatrixDTO;
import apps.sarafrika.elimika.course.internal.CourseBlueprintService;
import apps.sarafrika.elimika.course.internal.CourseTaskService;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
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

/** The review step's blueprint and competency matrix, and their CSV exports. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class,
        apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPreview.class,
        apps.sarafrika.elimika.course.internal.RubricVersions.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class, apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        CourseTaskService.class, CourseBlueprintService.class, CourseBlueprintIntegrationTest.TestConfig.class})
@DisplayName("Blueprint and matrix: the course's assessment as a plan of tasks and as competency coverage")
class CourseBlueprintIntegrationTest {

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
    @Autowired private CourseBlueprintService blueprints;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CourseAssessmentRepository assessmentRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private CourseLearningOutcomeRepository outcomeRepository;
    @Autowired private CourseLearningOutcomeCompetencyRepository competencyRepository;
    @Autowired private CourseAssessmentLineItemEvidenceRepository evidenceRepository;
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
    @DisplayName("one row per task and per attendance component, the matrix's cells, and CSV with every column")
    void blueprintMatrixAndCsv() {
        Course course = persistCourse();
        Lesson first = lesson(course, 1, "Note values");
        Lesson second = lesson(course, 2, "Pulse and rhythm");
        CourseAssessment practicals = component(course, "Lesson practicals", "60.00", false);
        component(course, "Attendance", "40.00", true);
        CourseLearningOutcome outcome = new CourseLearningOutcome();
        outcome.setCourseUuid(course.getUuid());
        outcome.setCode("CLO-01");
        outcome.setDescription("Keep a steady pulse");
        outcome.setDisplayOrder(1);
        outcome = outcomeRepository.saveAndFlush(outcome);
        CourseLearningOutcomeCompetency pulse = new CourseLearningOutcomeCompetency();
        pulse.setCourseUuid(course.getUuid());
        pulse.setCode("CMP-01");
        pulse.setName("Pulse control");
        pulse.setDisplayOrder(1);
        pulse.setOutcomeUuids(List.of(outcome.getUuid()));
        pulse = competencyRepository.saveAndFlush(pulse);
        CourseLearningOutcomeCompetency reading = new CourseLearningOutcomeCompetency();
        reading.setCourseUuid(course.getUuid());
        reading.setCode("CMP-02");
        reading.setName("=Sight reading");
        reading.setDisplayOrder(2);
        reading.setOutcomeUuids(List.of(outcome.getUuid()));
        competencyRepository.saveAndFlush(reading);

        CourseTaskDTO clap = tasks.create(course.getUuid(), request("Clap and count", first.getUuid(), practicals.getUuid(),
                TaskSubmissionType.OBSERVATION, null, null, 10));
        CourseTaskDTO play = tasks.create(course.getUuid(), request("Rhythm performance", second.getUuid(), practicals.getUuid(),
                TaskSubmissionType.VIDEO, null, LocalDateTime.of(2027, 1, 20, 23, 59), 30));
        CourseAssessmentLineItemEvidence link = new CourseAssessmentLineItemEvidence();
        link.setLineItemUuid(play.lineItemUuid());
        link.setCompetencyUuid(pulse.getUuid());
        link.setEvidenceWeight(new BigDecimal("2"));
        link.setRequired(true);
        link.setMinimumPercentage(new BigDecimal("65.00"));
        link.setDisplayOrder(1);
        evidenceRepository.saveAndFlush(link);

        CourseBlueprintDTO blueprint = blueprints.blueprint(course.getUuid());
        assertThat(blueprint.versionLabel()).isEqualTo("Published");
        assertThat(blueprint.tasks()).isEqualTo(2);
        assertThat(blueprint.evidenceLinks()).isEqualTo(1);
        assertThat(blueprint.weightAllocated()).isEqualByComparingTo("100");
        assertThat(blueprint.columns()).hasSize(19);
        assertThat(blueprint.groups()).extracting(CourseBlueprintDTO.Group::name).containsExactly("Summary", "Weights", "Coverage", "Evidence", "Everything");
        assertThat(blueprint.rows()).hasSize(3);
        CourseBlueprintDTO.Row attendance = blueprint.rows().getFirst();
        assertThat(attendance.lineItemUuid()).isNull();
        assertThat(attendance.cells()).containsEntry("task", "Attendance").containsEntry("effective", "40%").containsEntry("instrument", "Attendance policy");
        CourseBlueprintDTO.Row performance = blueprint.rows().get(2);
        assertThat(performance.lineItemUuid()).isEqualTo(play.lineItemUuid());
        assertThat(performance.cells())
                .containsEntry("task", "AT-02 · Rhythm performance")
                .containsEntry("lesson", "Lesson 2: Pulse and rhythm")
                .containsEntry("method", "Rubric")
                .containsEntry("classification", "Summative")
                .containsEntry("submission", "Video recording")
                .containsEntry("session", "Independent")
                .containsEntry("due", "20 Jan 2027, 23:59")
                .containsEntry("component", "Lesson practicals")
                .containsEntry("component_weight", "60%")
                .containsEntry("task_weight", "50%")
                .containsEntry("effective", "30%")
                .containsEntry("requirement", "Required")
                .containsEntry("outcomes", "CLO-01")
                .containsEntry("competencies", "Pulse control")
                .containsEntry("sources", "Task score → Pulse control ×2 (required, min 65%)")
                .containsEntry("reassessment", "Allowed")
                .containsEntry("policy", "Published");
        assertThat(blueprint.rows().get(1).cells()).containsEntry("competencies", "—").containsEntry("sources", "—");

        CourseCompetencyMatrixDTO matrix = blueprints.matrix(course.getUuid());
        assertThat(matrix.lessons()).hasSize(2);
        assertThat(matrix.tasks()).extracting(CourseCompetencyMatrixDTO.Task::code).containsExactly("AT-01", "AT-02");
        CourseCompetencyMatrixDTO.Competency pulseRow = matrix.competencies().stream().filter(c -> "CMP-01".equals(c.code())).findFirst().orElseThrow();
        assertThat(pulseRow.cells()).singleElement().satisfies(cell -> {
            assertThat(cell.lineItemUuid()).isEqualTo(play.lineItemUuid());
            assertThat(cell.sources()).containsExactly("Task score");
            assertThat(cell.required()).isTrue();
            assertThat(cell.evidence()).singleElement().satisfies(row -> {
                assertThat(row.source()).isEqualTo("Task score");
                assertThat(row.evidenceWeight()).isEqualByComparingTo("2");
                assertThat(row.minimumPercentage()).isEqualByComparingTo("65.00");
                assertThat(row.required()).isTrue();
            });
        });
        assertThat(matrix.tasks().get(1).instrument()).isEqualTo("No rubric chosen");
        assertThat(pulseRow.outcomeCodes()).containsExactly("CLO-01");
        assertThat(matrix.competencies().stream().filter(c -> "CMP-02".equals(c.code())).findFirst().orElseThrow().cells()).isEmpty();

        String csv = blueprints.blueprintCsv(course.getUuid());
        assertThat(csv).startsWith("\ufeff\"Task\",\"Lesson\",\"Method\"");
        assertThat(csv.split("\r\n")).hasSize(4);
        assertThat(csv).contains("\"AT-02 · Rhythm performance\",\"Lesson 2: Pulse and rhythm\"");

        String matrixCsv = blueprints.matrixCsv(course.getUuid());
        String[] lines = matrixCsv.split("\r\n");
        assertThat(lines[0]).isEqualTo("\ufeff\"Outcome IDs\",\"Competency\",\"Lesson\",\"Task\",\"Source\",\"Relative evidence weight\",\"Required source\","
                + "\"Source min %\",\"Minimum basis\",\"Competency threshold %\",\"Min tasks\",\"Final evidence\",\"Completion gate\",\"Coverage\"");
        assertThat(lines).contains("\"CLO-01\",\"Pulse control\",\"Lesson 2\",\"AT-02\",\"Task score\",\"2\",\"Yes\",\"65\",\"Set on source\",\"70\",\"1\",\"No\",\"Yes\",\"Ready\"");
        // A cell that a spreadsheet would read as a formula is written as text.
        assertThat(lines).anyMatch(line -> line.startsWith("\"CLO-01\",\"'=Sight reading\",\"\",\"\",\"\",\"\",\"No\""));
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
