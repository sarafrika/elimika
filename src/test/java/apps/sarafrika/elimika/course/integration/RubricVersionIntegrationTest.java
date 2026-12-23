package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
import apps.sarafrika.elimika.course.internal.CourseRubricUpgrade;
import apps.sarafrika.elimika.course.internal.RubricVersions;
import apps.sarafrika.elimika.course.dto.CourseRubricUpgradeDTO;
import apps.sarafrika.elimika.course.model.RubricScoring;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemCriterionRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemEvidenceRepository;
import apps.sarafrika.elimika.course.repository.RubricScoringRepository;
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
 * A rubric is frozen once work has been graded against it or a published course marks against it;
 * changes go into a new version, and a course moves to that version explicitly, carrying its task
 * criteria selections and competency evidence across by criterion position and name.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.RubricVersions.class, apps.sarafrika.elimika.course.internal.CourseRubricUpgrade.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Rubric versions: freezing, continuing and upgrading")
class RubricVersionIntegrationTest {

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
    @Autowired private RubricVersions rubricVersions;
    @Autowired private CourseRubricUpgrade courseRubricUpgrade;
    @Autowired private RubricScoringRepository scoringRepository;
    @Autowired private CourseAssessmentLineItemCriterionRepository lineItemCriterionRepository;
    @Autowired private CourseAssessmentLineItemEvidenceRepository lineItemEvidenceRepository;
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
    @DisplayName("a rubric is frozen once work is graded against it; a new version continues it")
    void frozenOnceGradedAndContinuedByVersion() {
        Setup s = setup();
        UUID technique = s.technique().uuid();
        // The course that lists the rubric is still a draft, so nothing freezes it yet.
        s.course().setStatus(ContentStatus.DRAFT);
        s.course().setActive(false);
        courseRepository.saveAndFlush(s.course());
        assertThat(rubricVersions.isLocked(technique)).isFalse();
        rubricVersions.requireEditable(technique);
        RubricScoring cell = new RubricScoring();
        cell.setCriteriaUuid(s.technique().criteria().get(0).getUuid());
        cell.setRubricScoringLevelUuid(s.technique().level(5).getUuid());
        cell.setDescription("Flawless");
        scoringRepository.saveAndFlush(cell);

        grade(s, s.item(), 5, 3, 1, 4, 2);
        assertThat(rubricVersions.isLocked(technique)).isTrue();
        assertThatThrownBy(() -> rubricVersions.requireEditable(technique))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("create a new version");

        AssessmentRubric next = rubricVersions.newVersion(technique);
        AssessmentRubric previous = rubricRepository.findByUuid(technique).orElseThrow();
        assertThat(next.getFamilyUuid()).isEqualTo(technique);
        assertThat(next.getVersionNumber()).isEqualTo(2);
        assertThat(next.getSupersededByUuid()).isNull();
        assertThat(previous.getSupersededByUuid()).isEqualTo(next.getUuid());
        assertThat(rubricVersions.latestOf(previous).getUuid()).isEqualTo(next.getUuid());
        assertThat(criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(next.getUuid())).hasSize(3)
                .extracting(RubricCriteria::getComponentName).containsExactly("Technique criterion 1", "Technique criterion 2", "Technique criterion 3");
        assertThat(scoringLevelRepository.findByRubricUuidOrderByLevelOrder(next.getUuid())).hasSize(3);
        assertThat(scoringRepository.findByRubricUuid(next.getUuid())).singleElement()
                .satisfies(copy -> assertThat(copy.getDescription()).isEqualTo("Flawless"));
        // The new version is editable; the old one stays frozen and cannot be continued twice.
        assertThat(rubricVersions.isLocked(next.getUuid())).isFalse();
        rubricVersions.requireEditable(next.getUuid());
        assertThatThrownBy(() -> rubricVersions.newVersion(technique))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("already has a newer version");
    }

    @Test
    @DisplayName("upgrading a course re-points its master rubric, components and task mappings to the latest version")
    void courseUpgradeRepointsEverything() {
        Setup s = setup();
        Rubric technique = s.technique();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "70.00", 1, false);
        pulse.setRubricUuids(new ArrayList<>(List.of(technique.uuid(), s.presentation().uuid())));
        competencyRepository.saveAndFlush(pulse);
        save(s, s.item(), List.of(row(technique, 0, "40"), row(technique, 1, "40"), row(technique, 2, "20")),
                List.of(evidence(pulse, technique, 0, "1", false), evidence(pulse, technique, 2, "1", true)));

        AssessmentRubric next = rubricVersions.newVersion(technique.uuid());
        // The new version drops its third criterion: rows that named it are dropped on upgrade.
        List<RubricCriteria> nextCriteria = criteriaRepository.findByRubricUuidOrderByDisplayOrderAsc(next.getUuid());
        criteriaRepository.delete(nextCriteria.get(2));
        criteriaRepository.flush();

        CourseRubricUpgradeDTO result = courseRubricUpgrade.upgrade(s.course().getUuid(), technique.uuid());
        assertThat(result.toRubricUuid()).isEqualTo(next.getUuid());
        assertThat(result.fromVersion()).isEqualTo(1);
        assertThat(result.toVersion()).isEqualTo(2);
        assertThat(result.competencies()).isEqualTo(1);
        assertThat(result.components()).isEqualTo(1);
        assertThat(result.lineItems()).isZero();
        assertThat(result.criteriaRows()).isEqualTo(2);
        assertThat(result.evidenceRows()).isEqualTo(1);
        assertThat(result.droppedRows()).isEqualTo(2);

        assertThat(competencyRepository.findByUuidIn(List.of(pulse.getUuid())).getFirst().getRubricUuids())
                .containsExactly(next.getUuid(), s.presentation().uuid());
        assertThat(courseAssessmentRepository.findByUuid(s.assessment().getUuid()).orElseThrow().getRubricUuids())
                .containsExactly(next.getUuid(), s.presentation().uuid());
        assertThat(lineItemCriterionRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(s.item().getUuid()))
                .allSatisfy(crit -> assertThat(crit.getRubricUuid()).isEqualTo(next.getUuid()))
                .extracting(c -> c.getCriteriaUuid()).containsExactly(nextCriteria.get(0).getUuid(), nextCriteria.get(1).getUuid());
        assertThat(lineItemEvidenceRepository.findByLineItemUuidOrderByDisplayOrderAscIdAsc(s.item().getUuid()))
                .singleElement().satisfies(ev -> {
                    assertThat(ev.getRubricUuid()).isEqualTo(next.getUuid());
                    assertThat(ev.getCriteriaUuid()).isEqualTo(nextCriteria.get(0).getUuid());
                });
        assertThatThrownBy(() -> courseRubricUpgrade.upgrade(s.course().getUuid(), next.getUuid()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("already the latest");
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
