package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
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
 * A task maps the evidence it produces (a rubric criterion's rating, or its own mark) onto the course's
 * competencies. A competency's rules then decide attainment: its aggregation turns the graded evidence
 * into one score, its minimum qualifying tasks and final-evidence rule say whether that score may be
 * judged yet, its threshold decides, and a required competency that is not attained fails the course.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Deciding competency attainment from mapped task evidence")
class CompetencyAttainmentIntegrationTest {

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
    @DisplayName("evidence from several tasks is aggregated by the competency's rule and judged against its threshold")
    void aggregationAndThreshold() throws InterruptedException {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "60.00", 2, false);
        CourseLearningOutcomeCompetency reading = competency(outcome, "Note reading", "50.00", 1, true);
        CourseAssessmentLineItem sightReading = secondItem(s, "Sight-reading");
        save(s, s.item(), List.of(evidence(pulse, s.technique(), 0, "2", false), evidence(reading, s.technique(), 1, "1", false)));
        save(s, sightReading, List.of(evidence(pulse, s.technique(), 0, "1", true)));

        // Mapped but nothing graded: the competency cannot be judged yet.
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.INSUFFICIENT_EVIDENCE);
        assertThat(one(s, pulse).scorePercentage()).isNull();
        assertThat(one(s, pulse).evidence()).hasSize(2);

        grade(s, s.item(), 5, 3, 1, 4, 2);          // criterion 0 at the top level: 100%; criterion 1: 60%
        CourseCompetencyAttainmentDTO afterOne = one(s, pulse);
        assertThat(afterOne.qualifyingTasks()).isEqualTo(1);
        assertThat(afterOne.scorePercentage()).isEqualByComparingTo("100.00");
        assertThat(afterOne.status()).isEqualTo(CompetencyAttainmentStatus.INSUFFICIENT_EVIDENCE);   // needs 2 tasks

        Thread.sleep(5);
        grade(s, sightReading, 3, 3, 3, 4, 4);      // criterion 0: 60%, graded later, final evidence
        CourseCompetencyAttainmentDTO weighted = one(s, pulse);
        assertThat(weighted.qualifyingTasks()).isEqualTo(2);                    // both tasks reach 60% on their own
        assertThat(weighted.gradedTasks()).isEqualTo(2);
        assertThat(weighted.finalEvidencePresent()).isTrue();
        assertThat(weighted.scorePercentage()).isEqualByComparingTo("86.67");   // (100×2 + 60×1) / 3
        assertThat(weighted.status()).isEqualTo(CompetencyAttainmentStatus.ATTAINED);

        pulse.setEvidenceAggregation(CompetencyEvidenceAggregation.MEAN);
        competencyRepository.saveAndFlush(pulse);
        assertThat(one(s, pulse).scorePercentage()).isEqualByComparingTo("80.00");

        pulse.setEvidenceAggregation(CompetencyEvidenceAggregation.LATEST);
        competencyRepository.saveAndFlush(pulse);
        assertThat(one(s, pulse).scorePercentage()).isEqualByComparingTo("60.00");
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.ATTAINED);

        // A task below the threshold on its own evidence does not qualify, whatever the average: with every
        // mapped piece graded the shortfall is final.
        pulse.setEvidenceAggregation(CompetencyEvidenceAggregation.WEIGHTED);
        pulse.setAttainmentThresholdPercentage(new BigDecimal("85.00"));
        competencyRepository.saveAndFlush(pulse);
        assertThat(one(s, pulse).scorePercentage()).isEqualByComparingTo("86.67");
        assertThat(one(s, pulse).qualifyingTasks()).isEqualTo(1);
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);

        // Note reading scored 60% against a 50% threshold, but its only evidence is not final evidence, and
        // everything mapped is graded: the shortfall is final.
        assertThat(one(s, reading).scorePercentage()).isEqualByComparingTo("60.00");
        assertThat(one(s, reading).status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);
        reading.setFinalEvidenceRequired(false);
        competencyRepository.saveAndFlush(reading);
        assertThat(one(s, reading).status()).isEqualTo(CompetencyAttainmentStatus.ATTAINED);

        // A competency nothing maps onto.
        CourseLearningOutcomeCompetency unmapped = competency(outcome, "Posture", "70.00", 1, false);
        assertThat(one(s, unmapped).status()).isEqualTo(CompetencyAttainmentStatus.NO_EVIDENCE_MAPPED);
    }

    @Test
    @DisplayName("an evidence row names a competency of the course and a criterion the task is marked on, or the task's own mark")
    void evidenceRules() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "60.00", 1, false);

        Course other = persistCourse();
        CourseLearningOutcomeCompetency foreign = competency(outcome(other, "Elsewhere"), "Pulse control", "60.00", 1, false);
        assertThatThrownBy(() -> save(s, s.item(), List.of(evidence(foreign, s.technique(), 0, "1", false))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of this course's outcome competencies");

        Rubric elsewhere = persistRubric("Other", 1, List.of(2));
        assertThatThrownBy(() -> save(s, s.item(), List.of(evidence(pulse, elsewhere, 0, "1", false))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of this task's rubric criteria");

        assertThatThrownBy(() -> save(s, s.item(), List.of(evidence(pulse, s.technique(), 0, "1", false), evidence(pulse, s.technique(), 0, "2", false))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("once per competency");

        // With a criteria selection, evidence must come from a selected criterion.
        save(s, s.item(), List.of(row(s.technique(), 0, "50"), row(s.technique(), 1, "50")), List.of());
        assertThatThrownBy(() -> save(s, s.item(), List.of(row(s.technique(), 0, "50"), row(s.technique(), 1, "50")),
                List.of(evidence(pulse, s.technique(), 2, "1", false))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not one of the criteria this task is marked on");

        // The task's own mark as evidence: the whole-rubric percentage of the task.
        save(s, s.item(), List.of(), List.of(new CourseAssessmentLineItemEvidenceDTO(pulse.getUuid(), null, null, null, null, null, null, null, null, null)));
        grade(s, s.item(), 5, 3, 1, 4, 2);          // 9/15 and 6/8 → 15/23 = 65.22%
        CourseCompetencyAttainmentDTO decided = one(s, pulse);
        assertThat(decided.evidence()).singleElement().satisfies(piece -> {
            assertThat(piece.criteriaUuid()).isNull();
            assertThat(piece.evidenceWeight()).isEqualByComparingTo("1.00");
        });
        assertThat(decided.scorePercentage()).isEqualByComparingTo("65.22");
        assertThat(decided.status()).isEqualTo(CompetencyAttainmentStatus.ATTAINED);
    }

    @Test
    @DisplayName("a required competency the evidence judged not attained fails the course; one it cannot judge yet does not")
    void requiredCompetencyGatesTheResult() {
        Setup s = setup();
        CourseLearningOutcome outcome = outcome(s, "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "90.00", 1, false);
        save(s, s.item(), List.of(evidence(pulse, s.technique(), 0, "1", false)));
        grade(s, s.item(), 3, 3, 3, 4, 4);          // criterion 0 at 60%

        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.FAILED);

        pulse.setAttainmentThresholdPercentage(new BigDecimal("50.00"));
        competencyRepository.saveAndFlush(pulse);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.PASSED);

        // Needing two tasks with only one mapped is final once that one is graded: the competency cannot be attained.
        pulse.setAttainmentThresholdPercentage(new BigDecimal("90.00"));
        pulse.setMinimumQualifyingTasks(2);
        competencyRepository.saveAndFlush(pulse);
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.FAILED);

        // A second mapped task still to be graded keeps the decision open, so the course is not failed for it.
        CourseAssessmentLineItem sightReading = secondItem(s, "Sight-reading");
        save(s, sightReading, List.of(evidence(pulse, s.technique(), 0, "1", false)));
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.INSUFFICIENT_EVIDENCE);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isNotEqualTo(CourseResultStatus.FAILED);
        lineItemRepository.delete(sightReading);
        lineItemRepository.flush();

        pulse.setMinimumQualifyingTasks(1);
        pulse.setRequiredForCompletion(false);
        competencyRepository.saveAndFlush(pulse);
        assertThat(one(s, pulse).status()).isEqualTo(CompetencyAttainmentStatus.NOT_ATTAINED);
        assertThat(courseResultService.decide(s.enrollment(), List.of(s.assessment()))).isEqualTo(CourseResultStatus.PASSED);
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
