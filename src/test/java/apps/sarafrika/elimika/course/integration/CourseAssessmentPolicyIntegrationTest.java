package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseCompetencyAttainmentDTO;
import apps.sarafrika.elimika.course.internal.CompetencyAttainmentService;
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
import apps.sarafrika.elimika.course.util.enums.AllExcusedRule;
import apps.sarafrika.elimika.course.util.enums.CourseAttendanceStatus;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemScore;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The course assessment policy: the attendance gate, what a must-pass task below its pass mark does,
 * and the reassessment rules (attempts, selected attempt, cap), as the gradebook enforces them.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics.class, CourseGradeBookServiceImpl.class, apps.sarafrika.elimika.course.internal.CourseResultService.class, apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies.class, apps.sarafrika.elimika.course.internal.CompetencyAttainmentService.class,
        apps.sarafrika.elimika.course.internal.GradeRevisionRecorder.class,
        apps.sarafrika.elimika.course.internal.CourseProgressReportBuilder.class,
        MultiRubricGradingIntegrationTest.TestConfig.class})
@DisplayName("Enforcing the course assessment policy")
class CourseAssessmentPolicyIntegrationTest {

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
    @Autowired private CourseAssessmentScoreRepository courseAssessmentScoreRepository;
    @Autowired private CourseResultService courseResultService;
    @Autowired private CourseLearningOutcomeRepository outcomeRepository;
    @Autowired private CourseLearningOutcomeCompetencyRepository competencyRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private ClassDefinitionLookupService classDefinitionLookupService;
    @Autowired private apps.sarafrika.elimika.course.internal.CourseAssessmentPolicies policies;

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
    @DisplayName("a live course's draft, which has no policy of its own, reads the live course's")
    void draftReadsTheLivePolicy() {
        Course live = persistCourse();
        CourseAssessmentPolicy policy = new CourseAssessmentPolicy();
        policy.setCourseUuid(live.getUuid());
        policy.setAttendanceMethod(apps.sarafrika.elimika.course.util.enums.AttendanceMethod.MINUTES);
        policy.setMinimumAttendancePercentage(new BigDecimal("75.00"));
        policyRepository.saveAndFlush(policy);
        Course draft = persistCourse();
        draft.setParentCourseUuid(live.getUuid());
        draft.setStatus(apps.sarafrika.elimika.course.util.enums.ContentStatus.DRAFT);
        draft.setActive(false);
        draft.setAdminApproved(false);
        draft = courseRepository.saveAndFlush(draft);

        assertThat(policies.effective(draft.getUuid()).attendanceMethod()).isEqualTo(apps.sarafrika.elimika.course.util.enums.AttendanceMethod.MINUTES);
        assertThat(policies.read(draft.getUuid()).minimumAttendancePercentage()).isEqualByComparingTo("75.00");
        assertThat(policies.read(draft.getUuid()).saved()).isTrue();
    }

    @Test
    @DisplayName("the attendance gate fails a learner whose attendance is below the minimum, whatever the grade")
    void attendanceGate() {
        Plain p = plain();
        score(p, p.task(), "80");
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.PASSED);

        policy(p, policy -> policy.setMinimumAttendancePercentage(new BigDecimal("75.00")));
        score(p, p.session(), "1", "2");          // 50% attendance
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.FAILED);
        score(p, p.session(), "2", "2");          // 100%
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.PASSED);
    }

    @Test
    @DisplayName("a must-pass task below its pass mark blocks the course, or counts as zero, per the policy")
    void mustPassTask() {
        Plain p = plain();
        p.task().setMandatoryPass(true);
        p.task().setPassMarkPercentage(new BigDecimal("60.00"));
        lineItemRepository.saveAndFlush(p.task());

        score(p, p.task(), "50");
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component()))).isEqualTo(CourseResultStatus.FAILED);
        score(p, p.task(), "65");
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component()))).isEqualTo(CourseResultStatus.PASSED);

        policy(p, policy -> policy.setMandatoryTaskFailure(MandatoryTaskFailure.ZERO_TASK));
        score(p, p.task(), "50");
        // The task counts as zero in its component; without a course pass mark the result still passes.
        assertThat(courseAssessmentScoreRepository.findByEnrollmentUuidAndAssessmentUuid(p.enrollment().getUuid(), p.component().getUuid())
                .orElseThrow().getPercentage()).isEqualByComparingTo("0.00");
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component()))).isEqualTo(CourseResultStatus.PASSED);
        p.course().setPassMark(new BigDecimal("40.00"));
        courseRepository.saveAndFlush(p.course());
        score(p, p.task(), "50");
        assertThat(courseEnrollmentRepository.findByUuid(p.enrollment().getUuid()).orElseThrow().getFinalGrade()).isEqualByComparingTo("0.00");
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component()))).isEqualTo(CourseResultStatus.FAILED);
    }

    @Test
    @DisplayName("reassessments are limited, capped, and the best one stands when the policy says so")
    void reassessmentRules() {
        Plain p = plain();
        policy(p, policy -> {
            policy.setMaxAttempts(2);
            policy.setReassessmentCapPercentage(new BigDecimal("70.00"));
            policy.setSelectedAttempt(SelectedAttempt.LATEST);
        });
        score(p, p.task(), "40");
        score(p, p.task(), "95");                 // a reassessment: capped at 70
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(p.task().getUuid(), p.enrollment().getUuid())
                .orElseThrow().getPercentage()).isEqualByComparingTo("70.00");
        assertThatThrownBy(() -> score(p, p.task(), "80"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("attempt 3 is not permitted");

        Plain q = plain();
        policy(q, policy -> {
            policy.setMaxAttempts(3);
            policy.setReassessmentCapPercentage(new BigDecimal("70.00"));
            policy.setSelectedAttempt(SelectedAttempt.BEST);
        });
        score(q, q.task(), "90");
        score(q, q.task(), "95");                 // capped to 70, so the first attempt stays as the best
        assertThat(lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(q.task().getUuid(), q.enrollment().getUuid())
                .orElseThrow().getPercentage()).isEqualByComparingTo("90.00");
    }

    @Test
    @DisplayName("work submitted after the task's due date loses the policy's late points")
    void lateWork() {
        Plain p = plain();
        policy(p, policy -> policy.setLatePenaltyPoints(new BigDecimal("10.00")));
        p.task().setDueAt(LocalDateTime.of(2026, 1, 10, 23, 59));
        lineItemRepository.saveAndFlush(p.task());

        scoreAt(p, p.task(), "80", LocalDateTime.of(2026, 1, 12, 9, 0));
        CourseAssessmentLineItemScore late = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(p.task().getUuid(), p.enrollment().getUuid()).orElseThrow();
        assertThat(late.getPercentage()).isEqualByComparingTo("70.00");
        assertThat(late.getScore()).isEqualByComparingTo("70.00");
        assertThat(late.getLate()).isTrue();
        assertThat(late.getLatePenaltyPoints()).isEqualByComparingTo("10.00");
        assertThat(late.getComments()).contains("Submitted late: 10 points deducted");

        policy(p, policy -> policy.setMaxAttempts(3));
        scoreAt(p, p.task(), "80", LocalDateTime.of(2026, 1, 10, 8, 0));
        CourseAssessmentLineItemScore onTime = lineItemScoreRepository.findByLineItemUuidAndEnrollmentUuid(p.task().getUuid(), p.enrollment().getUuid()).orElseThrow();
        assertThat(onTime.getPercentage()).isEqualByComparingTo("80.00");
        assertThat(onTime.getLate()).isFalse();
    }

    @Test
    @DisplayName("the final grade is rounded to the policy's decimal places")
    void precision() {
        Plain p = plain();
        score(p, p.task(), "83");
        score(p, p.session(), "1", "2");
        assertThat(courseEnrollmentRepository.findByUuid(p.enrollment().getUuid()).orElseThrow().getFinalGrade()).isEqualByComparingTo("79.70");

        policy(p, policy -> {
            policy.setDecimalPlaces(0);
            policy.setMaxAttempts(5);
        });
        score(p, p.task(), "83");
        assertThat(courseEnrollmentRepository.findByUuid(p.enrollment().getUuid()).orElseThrow().getFinalGrade()).isEqualByComparingTo("80.00");
    }

    @Test
    @DisplayName("a learner excused from every session has attendance left out, or the result held, per the policy")
    void excusedFromEverySession() {
        Plain p = plain();
        score(p, p.task(), "80");
        ClassDefinitionLookupService.ClassDefinitionSnapshot snapshot = Mockito.mock(ClassDefinitionLookupService.ClassDefinitionSnapshot.class);
        Mockito.when(snapshot.courseUuid()).thenReturn(p.course().getUuid());
        UUID classUuid = UUID.randomUUID();
        Mockito.when(classDefinitionLookupService.findByUuid(classUuid)).thenReturn(Optional.of(snapshot));
        gradeBookService.syncAttendanceMark(UUID.randomUUID(), classUuid, studentUuid, "Class 1", LocalDateTime.now(),
                CourseAttendanceStatus.EXCUSED, 1, null);

        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.PASSED);
        policy(p, policy -> policy.setAllExcused(AllExcusedRule.HOLD_INCOMPLETE));
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.IN_PROGRESS);
        gradeBookService.syncAttendanceMark(UUID.randomUUID(), classUuid, studentUuid, "Class 2", LocalDateTime.now(),
                CourseAttendanceStatus.ATTENDED, 2, null);
        assertThat(courseResultService.decide(p.enrollment(), List.of(p.component(), p.attendance()))).isEqualTo(CourseResultStatus.PASSED);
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

    private void scoreAt(Plain p, CourseAssessmentLineItem item, String score, LocalDateTime submittedAt) {
        CourseAssessment component = courseAssessmentRepository.findByUuid(item.getCourseAssessmentUuid()).orElseThrow();
        gradeBookService.upsertLineItemScore(p.course().getUuid(), component.getUuid(), item.getUuid(), p.enrollment().getUuid(),
                new CourseAssessmentLineItemScoreDTO(null, item.getUuid(), p.enrollment().getUuid(), new BigDecimal(score),
                        item.getMaxScore(), null, null, null, null, null, null, null, null, submittedAt, null));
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
