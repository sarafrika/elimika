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
import apps.sarafrika.elimika.course.util.enums.SimulationScenario;
import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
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
@DisplayName("Previewing, validating and simulating a course assessment")
class CourseAssessmentPreviewIntegrationTest {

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
    @DisplayName("a lesson without tasks warns unless it is deliberately not assessed; a planned competency no task in the lesson assesses is a note")
    void lessonPlanInThePreview() {
        Plain p = plain();
        Lesson bare = new Lesson();
        bare.setCourseUuid(p.course().getUuid());
        bare.setLessonNumber(9);
        bare.setTitle("Revision");
        bare.setStatus(apps.sarafrika.elimika.course.util.enums.ContentStatus.PUBLISHED);
        bare.setActive(true);
        bare = lessonRepository.saveAndFlush(bare);
        CourseLearningOutcome outcome = outcome(p.course(), "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "70.00", 1, false);
        bare.setPlannedCompetencyUuids(new java.util.ArrayList<>(List.of(pulse.getUuid())));
        lessonRepository.saveAndFlush(bare);

        CourseAssessmentPreviewDTO before = preview.preview(p.course().getUuid());
        assertThat(before.issues()).filteredOn(i -> "LESSON_NO_TASK".equals(i.code())).extracting(CourseAssessmentPreviewDTO.Issue::message)
                .anyMatch(m -> m.contains("Revision"));
        assertThat(before.issues()).filteredOn(i -> "LESSON_PLAN_NOT_ASSESSED".equals(i.code())).singleElement()
                .satisfies(i -> {
                    assertThat(i.severity()).isEqualTo("note");
                    assertThat(i.message()).contains("Lesson 9 plans \"Pulse control\"");
                    assertThat(i.step()).isEqualTo("lessons");
                });

        bare.setAssessmentExempt(true);
        bare.setExemptionReason("Revision only");
        lessonRepository.saveAndFlush(bare);
        CourseAssessmentPreviewDTO after = preview.preview(p.course().getUuid());
        assertThat(after.issues()).filteredOn(i -> "LESSON_NO_TASK".equals(i.code())).extracting(CourseAssessmentPreviewDTO.Issue::message)
                .noneMatch(m -> m.contains("Revision"));
        assertThat(after.issues()).extracting(CourseAssessmentPreviewDTO.Issue::code).doesNotContain("LESSON_PLAN_NOT_ASSESSED");
    }

    @Test
    @DisplayName("the preview lists the structure and flags unbalanced weights, missing task weights and undecidable competencies")
    void previewFindsProblems() {
        Plain p = plain();
        CourseAssessmentPreviewDTO sound = preview.preview(p.course().getUuid());
        assertThat(sound.componentWeightTotal()).isEqualByComparingTo("100.00");
        assertThat(sound.components()).hasSize(2);
        assertThat(sound.issues()).extracting(CourseAssessmentPreviewDTO.Issue::code)
                .contains("POLICY_DEFAULT", "NO_PASS_MARK", "NO_OUTCOMES").doesNotContain("COMPONENT_WEIGHTS_UNBALANCED");
        assertThat(sound.ready()).isTrue();

        p.component().setWeightPercentage(new BigDecimal("80.00"));
        p.component().setAggregationStrategy(CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE);
        courseAssessmentRepository.saveAndFlush(p.component());
        p.task().setMandatoryPass(true);
        lineItemRepository.saveAndFlush(p.task());
        CourseLearningOutcome outcome = outcome(p.course(), "Play with a steady pulse");
        competency(outcome, "Pulse control", "70.00", 2, true);

        CourseAssessmentPreviewDTO broken = preview.preview(p.course().getUuid());
        assertThat(broken.ready()).isFalse();
        assertThat(broken.issues()).extracting(CourseAssessmentPreviewDTO.Issue::code)
                .contains("COMPONENT_WEIGHTS_UNBALANCED", "TASK_WEIGHT_MISSING", "MUST_PASS_NO_MARK", "COMPETENCY_UNMAPPED");
        assertThat(broken.competencies()).singleElement().satisfies(c -> {
            assertThat(c.tasks()).isEmpty();
            assertThat(c.coverageOk()).isFalse();
        });
    }

    @Test
    @DisplayName("the simulation applies the grade, the gates and the competency rules to an imagined learner")
    void simulationAppliesRules() {
        Plain p = plain();
        CourseAssessmentSimulationDTO.Result pass = preview.simulate(p.course().getUuid(), custom("80", null));
        assertThat(pass.finalGrade()).isEqualByComparingTo("80.00");
        assertThat(pass.result()).isEqualTo(CourseResultStatus.PASSED);
        assertThat(pass.outcome()).isEqualTo("pass");
        assertThat(pass.headline()).isEqualTo("Every requirement is met");

        policy(p, policy -> policy.setMinimumAttendancePercentage(new BigDecimal("75.00")));
        CourseAssessmentSimulationDTO.Result lowAttendance = preview.simulate(p.course().getUuid(), custom("80", "50"));
        assertThat(lowAttendance.result()).isEqualTo(CourseResultStatus.FAILED);
        assertThat(lowAttendance.outcome()).isEqualTo("mandatory_fail");
        assertThat(lowAttendance.reasons()).anySatisfy(reason -> {
            assertThat(reason.code()).isEqualTo("ATTENDANCE_BELOW");
            assertThat(reason.text()).contains("Attendance 50%");
            assertThat(reason.fix()).isNotBlank();
        });

        p.task().setMandatoryPass(true);
        p.task().setPassMarkPercentage(new BigDecimal("85.00"));
        lineItemRepository.saveAndFlush(p.task());
        CourseAssessmentSimulationDTO.Result blocked = preview.simulate(p.course().getUuid(), custom("80", "100"));
        assertThat(blocked.result()).isEqualTo(CourseResultStatus.FAILED);
        assertThat(blocked.outcome()).isEqualTo("mandatory_fail");
        assertThat(blocked.components()).anySatisfy(c -> assertThat(c.tasks()).anySatisfy(t -> {
            assertThat(t.belowPassMark()).isTrue();
            assertThat(t.requirement()).isEqualTo("not_met");
        }));

        policy(p, policy -> policy.setMandatoryTaskFailure(MandatoryTaskFailure.ZERO_TASK));
        CourseAssessmentSimulationDTO.Result zeroed = preview.simulate(p.course().getUuid(), custom("80", "100"));
        assertThat(zeroed.finalGrade()).isEqualByComparingTo("10.00");      // practicals 0 × 90% + attendance 100 × 10%
        assertThat(zeroed.result()).isEqualTo(CourseResultStatus.PASSED);    // no course pass mark
        p.course().setPassMark(new BigDecimal("40.00"));
        courseRepository.saveAndFlush(p.course());
        CourseAssessmentSimulationDTO.Result failed = preview.simulate(p.course().getUuid(), custom("80", "100"));
        assertThat(failed.result()).isEqualTo(CourseResultStatus.FAILED);
        assertThat(failed.outcome()).isEqualTo("fail");
        assertThat(failed.academicDecision()).isEqualTo("Fail");

        // A required competency fed by the task: the task's percentage stands for its evidence.
        p.task().setMandatoryPass(false);
        lineItemRepository.saveAndFlush(p.task());
        CourseLearningOutcome outcome = outcome(p.course(), "Play with a steady pulse");
        CourseLearningOutcomeCompetency pulse = competency(outcome, "Pulse control", "90.00", 1, false);
        save(p.course(), p.component(), p.task(), List.of(new CourseAssessmentLineItemEvidenceDTO(pulse.getUuid(), null, null, null, null, null, null, null, null, null)));
        CourseAssessmentSimulationDTO.Result competencyShort = preview.simulate(p.course().getUuid(), custom("80", "100"));
        assertThat(competencyShort.result()).isEqualTo(CourseResultStatus.FAILED);
        assertThat(competencyShort.outcome()).isEqualTo("completion_held");
        assertThat(competencyShort.reasons()).anySatisfy(reason -> assertThat(reason.text()).contains("Pulse control"));
        assertThat(competencyShort.competenciesAttained()).isZero();
        assertThat(preview.simulate(p.course().getUuid(), custom("95", "100")).result()).isEqualTo(CourseResultStatus.PASSED);

        // Precision: the policy's decimal places round the course score.
        policy(p, policy -> policy.setDecimalPlaces(0));
        assertThat(preview.simulate(p.course().getUuid(), custom("95", "33")).finalGrade()).isEqualByComparingTo("89.00");   // 95 × 90% + 33 × 10% = 88.8
    }

    @Test
    @DisplayName("a named scenario stages a situation and the same rules decide it")
    void namedScenarios() {
        Plain p = plain();
        p.course().setPassMark(new BigDecimal("50.00"));
        courseRepository.saveAndFlush(p.course());
        UUID course = p.course().getUuid();

        CourseAssessmentSimulationDTO.Result perfect = preview.simulate(course, scenario(SimulationScenario.PERFECT));
        assertThat(perfect.scenario()).isEqualTo(SimulationScenario.PERFECT);
        assertThat(perfect.outcome()).isEqualTo("pass");
        assertThat(perfect.finalGrade()).isEqualByComparingTo("100.00");

        CourseAssessmentSimulationDTO.Result low = preview.simulate(course, scenario(SimulationScenario.LOW_RATINGS));
        assertThat(low.outcome()).isEqualTo("fail");
        assertThat(low.finalGrade()).isEqualByComparingTo("46.00");     // 40 × 90% + 100 × 10%

        // No must-pass task, so the required task is the one left unsubmitted; the result is held.
        CourseAssessmentSimulationDTO.Result missing = preview.simulate(course, scenario(SimulationScenario.MISSING_TASK));
        assertThat(missing.outcome()).isEqualTo("incomplete");
        assertThat(missing.result()).isEqualTo(CourseResultStatus.IN_PROGRESS);
        assertThat(missing.finalGrade()).isNull();
        assertThat(missing.scenarioNote()).contains("Recital");
        assertThat(missing.reasons()).anySatisfy(reason -> assertThat(reason.code()).isEqualTo("MISSING_REQUIRED"));
        assertThat(missing.components()).anySatisfy(c -> assertThat(c.requirement()).isEqualTo("held"));
        policy(p, policy -> policy.setMissingRequiredTask(MissingWorkRule.SCORE_ZERO));
        CourseAssessmentSimulationDTO.Result zeroed = preview.simulate(course, scenario(SimulationScenario.MISSING_TASK));
        assertThat(zeroed.outcome()).isEqualTo("fail");
        assertThat(zeroed.finalGrade()).isEqualByComparingTo("10.00");
        assertThat(zeroed.components()).anySatisfy(c -> assertThat(c.tasks()).anySatisfy(t -> {
            assertThat(t.missing()).isTrue();
            assertThat(t.countedPercentage()).isEqualByComparingTo("0.00");
        }));

        // A retake is capped by the policy; when retakes are not allowed the failed first attempt stands.
        policy(p, policy -> {
            policy.setMaxAttempts(2);
            policy.setReassessmentCapPercentage(new BigDecimal("70.00"));
        });
        CourseAssessmentSimulationDTO.Result retaken = preview.simulate(course, scenario(SimulationScenario.REASSESSMENT));
        assertThat(retaken.scenarioNote()).contains("capped at 70%");
        assertThat(retaken.components()).anySatisfy(c -> assertThat(c.tasks()).anySatisfy(t -> {
            assertThat(t.attempt()).isEqualTo(2);
            assertThat(t.capped()).isTrue();
            assertThat(t.percentage()).isEqualByComparingTo("70.00");
        }));
        assertThat(retaken.finalGrade()).isEqualByComparingTo("73.00");
        assertThat(retaken.outcome()).isEqualTo("pass");
        policy(p, policy -> policy.setMaxAttempts(1));
        CourseAssessmentSimulationDTO.Result refused = preview.simulate(course, scenario(SimulationScenario.REASSESSMENT));
        assertThat(refused.scenarioNote()).contains("not allowed");
        assertThat(refused.outcome()).isEqualTo("fail");

        // Excused from every session: left out, or the result is held.
        CourseAssessmentSimulationDTO.Result excused = preview.simulate(course, scenario(SimulationScenario.EXCUSED_ALL));
        assertThat(excused.outcome()).isEqualTo("pass");
        assertThat(excused.finalGrade()).isEqualByComparingTo("100.00");
        assertThat(excused.components()).anySatisfy(c -> {
            assertThat(c.attendance()).isTrue();
            assertThat(c.requirement()).isEqualTo("left_out");
        });
        policy(p, policy -> policy.setAllExcused(AllExcusedRule.HOLD_INCOMPLETE));
        CourseAssessmentSimulationDTO.Result heldExcused = preview.simulate(course, scenario(SimulationScenario.EXCUSED_ALL));
        assertThat(heldExcused.outcome()).isEqualTo("incomplete");
        assertThat(heldExcused.reasons()).anySatisfy(reason -> assertThat(reason.code()).isEqualTo("ALL_EXCUSED_HELD"));

        // A rating below a criterion minimum: no task sets one here, so the simulation says what it staged.
        CourseAssessmentSimulationDTO.Result gate = preview.simulate(course, scenario(SimulationScenario.MANDATORY_CRITERION));
        assertThat(gate.scenarioNote()).contains("No task sets a criterion minimum");
        assertThat(gate.outcome()).isEqualTo("mandatory_fail");
        assertThat(gate.headline()).contains("is a pass, but a mandatory requirement is not met");
        policy(p, policy -> policy.setMandatoryCriterionFailure(MandatoryTaskFailure.ZERO_TASK));
        CourseAssessmentSimulationDTO.Result gateZero = preview.simulate(course, scenario(SimulationScenario.MANDATORY_CRITERION));
        assertThat(gateZero.outcome()).isEqualTo("fail");
        assertThat(gateZero.finalGrade()).isEqualByComparingTo("10.00");

        // Late work: the policy's points come off the task.
        policy(p, policy -> policy.setLatePenaltyPoints(new BigDecimal("15.00")));
        CourseAssessmentSimulationDTO.Result late = preview.simulate(course, new CourseAssessmentSimulationDTO.Request(null, new BigDecimal("80"),
                Map.of(), new BigDecimal("100"), null, null, List.of(p.task().getUuid()), null, null));
        assertThat(late.components()).anySatisfy(c -> assertThat(c.tasks()).anySatisfy(t -> {
            assertThat(t.late()).isTrue();
            assertThat(t.percentage()).isEqualByComparingTo("65.00");
        }));
        assertThat(late.finalGrade()).isEqualByComparingTo("68.50");
    }

    private static CourseAssessmentSimulationDTO.Request custom(String percentage, String attendance) {
        return new CourseAssessmentSimulationDTO.Request(null, new BigDecimal(percentage), Map.of(),
                attendance == null ? null : new BigDecimal(attendance), null, null, null, null, null);
    }

    private static CourseAssessmentSimulationDTO.Request scenario(SimulationScenario scenario) {
        return new CourseAssessmentSimulationDTO.Request(scenario, null, null, null, null, null, null, null, null);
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
