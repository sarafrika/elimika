package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseLessonPlanDTO;
import apps.sarafrika.elimika.course.internal.CourseCounterparts;
import apps.sarafrika.elimika.course.internal.CourseLessonPlanService;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import apps.sarafrika.elimika.course.model.Lesson;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeCompetencyRepository;
import apps.sarafrika.elimika.course.repository.CourseLearningOutcomeRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.repository.LessonRepository;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.course.service.impl.CourseDraftServiceImpl;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentLineItemType;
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
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Lesson plans: planned competencies and outcomes per lesson, beside what the lesson's tasks assess, through drafts and versions. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({CourseDraftServiceImpl.class, CourseLessonPlanService.class, CourseCounterparts.class, CourseLessonPlanIntegrationTest.TestConfig.class})
@DisplayName("Lesson plans")
class CourseLessonPlanIntegrationTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @EnableJpaAuditing
    static class TestConfig {
        @Bean ObjectMapper objectMapper() { return new JsonMapper(); }
        @Bean @Primary AuditorAware<String> auditorAware() { return () -> Optional.of("integration-test"); }
        @Bean apps.sarafrika.elimika.skills.spi.SkillLookupService skillLookupService() {
            return Mockito.mock(apps.sarafrika.elimika.skills.spi.SkillLookupService.class);
        }
        @Bean CoursePendingEditService pendingEdits() { return Mockito.mock(CoursePendingEditService.class); }
    }

    @Autowired private CourseLessonPlanService plans;
    @Autowired private CourseDraftServiceImpl drafts;
    @Autowired private CourseCounterparts counterparts;
    @Autowired private CourseRepository courseRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private CourseLearningOutcomeRepository outcomeRepository;
    @Autowired private CourseLearningOutcomeCompetencyRepository competencyRepository;
    @Autowired private CourseAssessmentRepository assessmentRepository;
    @Autowired private CourseAssessmentLineItemRepository lineItemRepository;
    @Autowired private CourseAssessmentLineItemEvidenceRepository evidenceRepository;
    @Autowired private JdbcTemplate jdbc;

    private UUID courseCreatorUuid;

    private record Fixture(Course course, Lesson one, Lesson two, CourseLearningOutcome rhythm, CourseLearningOutcome reading,
                           CourseLearningOutcome posture, CourseLearningOutcomeCompetency pulse, CourseLearningOutcomeCompetency sight) {
    }

    @BeforeEach
    void seed() {
        UUID user = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) VALUES (?, 'Grace', 'Mwangi', ?, ?, 'test')",
                user, "g" + Long.toHexString(System.nanoTime()) + "@example.com", String.valueOf(100_000_000 + (int) (Math.random() * 899_999_999)));
        courseCreatorUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, admin_verified, created_by) VALUES (?, ?, 'Grace Mwangi', true, 'test')",
                courseCreatorUuid, user);
    }

    @Test
    @DisplayName("a lesson plans competencies and extra outcomes; coverage compares them with what its tasks assess; exempt needs a reason")
    void planAndCoverage() {
        Fixture f = fixture(false);
        CourseLessonPlanDTO read = plans.update(f.course().getUuid(), f.one().getUuid(), new CourseLessonPlanDTO.Request(
                List.of(f.pulse().getUuid(), f.sight().getUuid()), List.of(f.rhythm().getUuid(), f.posture().getUuid()),
                "Posture is taught here but assessed in lesson 2", false, null));
        assertThat(read.competencies()).extracting(CourseLessonPlanDTO.CompetencyOption::code).containsExactly("CMP-01", "CMP-02");
        assertThat(read.outcomes()).extracting(CourseLessonPlanDTO.Outcome::code).containsExactly("CLO-01", "CLO-02", "CLO-03");
        CourseLessonPlanDTO.Lesson one = read.lessons().getFirst();
        assertThat(one.plannedCompetencies()).extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Pulse control", "Sight-reading");
        assertThat(one.competencyOutcomes()).extracting(CourseLessonPlanDTO.Outcome::code).containsExactly("CLO-01", "CLO-02");
        // Rhythm is served by Pulse control already, so only Posture counts as beyond the competencies.
        assertThat(one.extraOutcomes()).extracting(CourseLessonPlanDTO.Outcome::code).containsExactly("CLO-03");
        assertThat(one.outcomeRationale()).isEqualTo("Posture is taught here but assessed in lesson 2");
        assertThat(one.notAssessedYet()).hasSize(2);
        assertThat(read.lessonsWithoutTasks()).isEqualTo(2);

        task(f.course(), f.one(), f.pulse());
        task(f.course(), f.one(), f.posture() == null ? null : competency(f.course(), "CMP-03", "Posture", f.posture()));
        CourseLessonPlanDTO.Lesson after = plans.read(f.course().getUuid()).lessons().getFirst();
        assertThat(after.plannedCompetencies()).filteredOn(CourseLessonPlanDTO.Competency::assessed)
                .extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Pulse control");
        assertThat(after.notAssessedYet()).extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Sight-reading");
        assertThat(after.assessedNotPlanned()).extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Posture");
        assertThat(after.taskCount()).isEqualTo(2);

        assertThatThrownBy(() -> plans.update(f.course().getUuid(), f.two().getUuid(),
                new CourseLessonPlanDTO.Request(List.of(), List.of(), null, true, "  ")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("why the lesson is not assessed");
        CourseLessonPlanDTO exempt = plans.update(f.course().getUuid(), f.two().getUuid(),
                new CourseLessonPlanDTO.Request(List.of(), List.of(), null, true, "Revision lesson"));
        assertThat(exempt.lessons().get(1).assessmentExempt()).isTrue();
        assertThat(exempt.lessonsWithoutTasks()).isZero();

        CourseLessonPlanDTO linked = plans.link(f.course().getUuid(), new CourseLessonPlanDTO.LinkRequest(
                List.of(f.one().getUuid(), f.two().getUuid()), List.of(f.sight().getUuid())));
        assertThat(linked.lessons().get(0).plannedCompetencies()).hasSize(2);
        assertThat(linked.lessons().get(1).plannedCompetencies()).extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Sight-reading");

        assertThatThrownBy(() -> plans.update(f.course().getUuid(), f.one().getUuid(),
                new CourseLessonPlanDTO.Request(List.of(UUID.randomUUID()), List.of(), null, false, null)))
                .hasMessageContaining("is not one of this course's competencies");
    }

    @Test
    @DisplayName("on a live course a plan made with the live uuids lands on the draft, goes live on approval, and survives a restore")
    void liveCourseRoundTrip() {
        Fixture f = fixture(true);
        UUID live = f.course().getUuid();
        plans.update(live, f.one().getUuid(), new CourseLessonPlanDTO.Request(
                List.of(f.pulse().getUuid()), List.of(f.posture().getUuid()), "Posture warm-up", false, null));

        Course draft = courseRepository.findByParentCourseUuid(live).orElseThrow();
        Lesson draftLesson = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(draft.getUuid()).getFirst();
        CourseLearningOutcomeCompetency draftPulse = counterparts.competency(live, draft.getUuid(), f.pulse().getUuid());
        assertThat(draftPulse.getUuid()).isNotEqualTo(f.pulse().getUuid());
        assertThat(draftPulse.getCode()).isEqualTo("CMP-01");
        assertThat(draftLesson.getPlannedCompetencyUuids()).containsExactly(draftPulse.getUuid());
        assertThat(lessonRepository.findByUuid(f.one().getUuid()).orElseThrow().getPlannedCompetencyUuids()).isEmpty();

        drafts.promote(live, null);
        CourseLearningOutcomeCompetency livePulse = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(live).stream()
                .filter(c -> "CMP-01".equals(c.getCode())).findFirst().orElseThrow();
        Lesson liveLesson = lessonRepository.findByUuid(f.one().getUuid()).orElseThrow();
        assertThat(liveLesson.getPlannedCompetencyUuids()).containsExactly(livePulse.getUuid());
        assertThat(liveLesson.getOutcomeRationale()).isEqualTo("Posture warm-up");
        CourseLessonPlanDTO.Lesson read = plans.read(live).lessons().getFirst();
        assertThat(read.plannedCompetencies()).extracting(CourseLessonPlanDTO.Competency::name).containsExactly("Pulse control");
        assertThat(read.extraOutcomes()).extracting(CourseLessonPlanDTO.Outcome::code).containsExactly("CLO-03");

        String versioned = jdbc.queryForObject("SELECT snapshot -> 'lessons' -> 0 -> 'planned_competency_names' ->> 0 "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live);
        assertThat(versioned).isEqualTo("Pulse control");

        // Clear the live plan, then restore version 1: the plan comes back on the restored draft.
        liveLesson.setPlannedCompetencyUuids(new java.util.ArrayList<>());
        lessonRepository.saveAndFlush(liveLesson);
        Course restored = drafts.restore(live, 1);
        Lesson restoredLesson = lessonRepository.findByCourseUuidOrderByLessonNumberAsc(restored.getUuid()).getFirst();
        UUID restoredPulse = competencyRepository.findByCourseUuidOrderByDisplayOrderAscIdAsc(restored.getUuid()).stream()
                .filter(c -> "Pulse control".equals(c.getName())).findFirst().orElseThrow().getUuid();
        assertThat(restoredLesson.getPlannedCompetencyUuids()).containsExactly(restoredPulse);
        assertThat(restoredLesson.getPlannedOutcomeUuids()).hasSize(1);
        assertThat(restoredLesson.getOutcomeRationale()).isEqualTo("Posture warm-up");
    }

    // ------------------------------------------------------------------ fixtures

    private Fixture fixture(boolean live) {
        Course course = new Course();
        course.setName("Sight-Reading Piano");
        course.setCourseCreatorUuid(courseCreatorUuid);
        course.setDescription("Read and play eight bars at sight.");
        course.setPrice(new BigDecimal("1500.00"));
        course.setMinimumTrainingFee(new BigDecimal("500.00"));
        course.setCreatorSharePercentage(new BigDecimal("60.00"));
        course.setInstructorSharePercentage(new BigDecimal("40.00"));
        course.setDurationHours(2);
        course.setDurationMinutes(0);
        course.setStatus(live ? ContentStatus.PUBLISHED : ContentStatus.DRAFT);
        course.setActive(live);
        course.setAdminApproved(live);
        course = courseRepository.saveAndFlush(course);
        Lesson one = lesson(course, 1, "Note values");
        Lesson two = lesson(course, 2, "Rhythm");
        CourseLearningOutcome rhythm = outcomeRepository.save(new CourseLearningOutcome(course.getUuid(), "CLO-01", "Keep a steady pulse", 1));
        CourseLearningOutcome reading = outcomeRepository.save(new CourseLearningOutcome(course.getUuid(), "CLO-02", "Read eight bars at sight", 2));
        CourseLearningOutcome posture = outcomeRepository.save(new CourseLearningOutcome(course.getUuid(), "CLO-03", "Sit with good posture", 3));
        CourseLearningOutcomeCompetency pulse = competencyRepository.save(new CourseLearningOutcomeCompetency(course.getUuid(), "CMP-01", "Pulse control",
                List.of(rhythm.getUuid()), List.of(), 1));
        CourseLearningOutcomeCompetency sight = competencyRepository.save(new CourseLearningOutcomeCompetency(course.getUuid(), "CMP-02", "Sight-reading",
                List.of(reading.getUuid()), List.of(), 2));
        competencyRepository.flush();
        return new Fixture(course, one, two, rhythm, reading, posture, pulse, sight);
    }

    private CourseLearningOutcomeCompetency competency(Course course, String code, String name, CourseLearningOutcome outcome) {
        return competencyRepository.saveAndFlush(new CourseLearningOutcomeCompetency(course.getUuid(), code, name, List.of(outcome.getUuid()), List.of(), 3));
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

    private void task(Course course, Lesson lesson, CourseLearningOutcomeCompetency competency) {
        CourseAssessment assessment = assessmentRepository.findByCourseUuidOrderByCreatedDateAsc(course.getUuid()).stream().findFirst().orElseGet(() -> {
            CourseAssessment a = new CourseAssessment();
            a.setCourseUuid(course.getUuid());
            a.setTitle("Practicals");
            a.setAssessmentType("PRACTICAL");
            a.setWeightPercentage(new BigDecimal("100.00"));
            a.setAggregationStrategy(apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE);
            a.setSyncClassAttendance(false);
            a.setIsRequired(true);
            a.setActive(true);
            return assessmentRepository.saveAndFlush(a);
        });
        CourseAssessmentLineItem item = new CourseAssessmentLineItem();
        item.setCourseAssessmentUuid(assessment.getUuid());
        item.setTitle("Task for " + competency.getName());
        item.setItemType(CourseAssessmentLineItemType.PERFORMANCE);
        item.setMaxScore(new BigDecimal("10.00"));
        item.setDisplayOrder(1);
        item.setActive(true);
        item.setLessonUuid(lesson.getUuid());
        item = lineItemRepository.saveAndFlush(item);
        evidenceRepository.saveAndFlush(new CourseAssessmentLineItemEvidence(item.getUuid(), competency.getUuid(), null, null, BigDecimal.ONE, false, 1));
    }
}
