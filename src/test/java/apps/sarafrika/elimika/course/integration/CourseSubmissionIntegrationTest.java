package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseSubmissionDTO;
import apps.sarafrika.elimika.course.internal.CourseAssessmentPreview;
import apps.sarafrika.elimika.course.internal.CourseSubmissionService;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.course.service.CourseService;
import apps.sarafrika.elimika.course.service.impl.ContentModerationHistoryServiceImpl;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.ModerationAction;
import apps.sarafrika.elimika.coursecreator.spi.CourseCreatorLookupService;
import apps.sarafrika.elimika.shared.service.UserContextService;
import apps.sarafrika.elimika.shared.spi.PartyNameLookupService;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Review and submit: a creator submits a finished course; a moderator approves it or sends it back. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({CourseSubmissionService.class, ContentModerationHistoryServiceImpl.class, CourseSubmissionIntegrationTest.TestConfig.class})
@DisplayName("Course submission: submit for review, request changes, approve")
class CourseSubmissionIntegrationTest {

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

        @Bean CourseAssessmentPreview preview() { return Mockito.mock(CourseAssessmentPreview.class); }
        @Bean CourseService courseService() { return Mockito.mock(CourseService.class); }
        @Bean CoursePendingEditService pendingEdits() { return Mockito.mock(CoursePendingEditService.class); }
        @Bean PartyNameLookupService partyNames() { return Mockito.mock(PartyNameLookupService.class); }
        @Bean CourseCreatorLookupService courseCreators() { return Mockito.mock(CourseCreatorLookupService.class); }
        @Bean UserContextService userContext() { return Mockito.mock(UserContextService.class); }
    }

    @Autowired private CourseSubmissionService submissions;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CourseAssessmentPreview preview;
    @Autowired private CourseService courseService;
    @Autowired private CoursePendingEditService pendingEdits;
    @Autowired private PartyNameLookupService partyNames;
    @Autowired private UserContextService userContext;
    @Autowired private JdbcTemplate jdbc;

    private UUID courseCreatorUuid;
    private final UUID creatorUser = UUID.randomUUID();

    @BeforeEach
    void seed() {
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) VALUES (?, 'Grace', 'Mwangi', ?, ?, 'test')",
                creatorUser, "g" + Long.toHexString(System.nanoTime()) + "@example.com", String.valueOf(100_000_000 + (int) (Math.random() * 899_999_999)));
        courseCreatorUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, admin_verified, created_by) VALUES (?, ?, 'Grace Mwangi', true, 'test')",
                courseCreatorUuid, creatorUser);
        when(userContext.getCurrentUserUuidOptional()).thenReturn(Optional.of(creatorUser));
        when(partyNames.findUserNames(any())).thenReturn(Map.of(creatorUser, "Grace Mwangi"));
        when(pendingEdits.findPending(any())).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("a course with a blocking check cannot be submitted; once clear it goes to review with the creator's note")
    void submitThenReview() {
        Course course = persistCourse();
        when(preview.preview(course.getUuid())).thenReturn(previewWith(List.of(issue("error", "NO_COMPONENTS", "The course has no assessment components", "structure"),
                issue("note", "OUTCOME_NO_DOMAIN", "CLO-01 has no learning domain", "outcomes"))));
        CourseSubmissionDTO draft = submissions.submission(course.getUuid());
        assertThat(draft.state()).isEqualTo("draft");
        assertThat(draft.ready()).isFalse();
        assertThat(draft.canSubmit()).isFalse();
        assertThat(draft.blocking()).singleElement().satisfies(i -> assertThat(i.step()).isEqualTo("structure"));
        assertThat(draft.notes()).hasSize(1);
        assertThatThrownBy(() -> submissions.submit(course.getUuid(), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("blocking check");

        when(preview.preview(course.getUuid())).thenReturn(previewWith(List.of()));
        assertThat(submissions.submission(course.getUuid()).canSubmit()).isTrue();
        CourseSubmissionDTO submitted = submissions.submit(course.getUuid(), "First version; please check the final practical");
        assertThat(submitted.state()).isEqualTo("in_review");
        assertThat(submitted.canSubmit()).isFalse();
        assertThat(submitted.history()).singleElement().satisfies(e -> {
            assertThat(e.action()).isEqualTo(ModerationAction.SUBMITTED);
            assertThat(e.reason()).isEqualTo("First version; please check the final practical");
            assertThat(e.actorName()).isEqualTo("Grace Mwangi");
        });
        assertThat(courseRepository.findByUuid(course.getUuid()).orElseThrow().getStatus()).isEqualTo(ContentStatus.IN_REVIEW);
        assertThatThrownBy(() -> submissions.submit(course.getUuid(), null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("already waiting");
    }

    @Test
    @DisplayName("a moderator's request for changes returns the course to draft with remarks; it can be submitted again, and approval publishes it")
    void requestChangesThenApprove() {
        Course course = persistCourse();
        when(preview.preview(course.getUuid())).thenReturn(previewWith(List.of()));
        submissions.submit(course.getUuid(), null);

        assertThatThrownBy(() -> submissions.requestChanges(course.getUuid(), "  "))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("what the creator should change");
        submissions.requestChanges(course.getUuid(), "Lesson 3 needs a practice activity");
        CourseSubmissionDTO back = submissions.submission(course.getUuid());
        assertThat(back.state()).isEqualTo("changes_requested");
        assertThat(back.reviewerRemarks()).isEqualTo("Lesson 3 needs a practice activity");
        assertThat(back.canSubmit()).isTrue();
        assertThat(back.history()).extracting(CourseSubmissionDTO.Entry::action)
                .containsExactly(ModerationAction.CHANGES_REQUESTED, ModerationAction.SUBMITTED);
        assertThat(courseRepository.findByUuid(course.getUuid()).orElseThrow().getStatus()).isEqualTo(ContentStatus.DRAFT);

        submissions.submit(course.getUuid(), "Added the activity");
        submissions.approve(course.getUuid(), "Looks good");
        Mockito.verify(courseService).approveCourse(course.getUuid(), "Looks good");
        Mockito.verify(courseService).publishCourse(course.getUuid());
    }

    @Test
    @DisplayName("a course published but not yet approved is already in review; sending it back makes it an inactive draft")
    void publishedUnapprovedCourseIsInReview() {
        Course course = persistCourse();
        course.setStatus(ContentStatus.PUBLISHED);
        course.setActive(true);
        courseRepository.saveAndFlush(course);
        when(preview.preview(course.getUuid())).thenReturn(previewWith(List.of()));
        assertThat(submissions.submission(course.getUuid()).state()).isEqualTo("in_review");
        assertThatThrownBy(() -> submissions.submit(course.getUuid(), null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("already waiting");

        submissions.requestChanges(course.getUuid(), "Add a practice activity");
        courseRepository.flush();
        Course back = courseRepository.findByUuid(course.getUuid()).orElseThrow();
        assertThat(back.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(back.getActive()).isFalse();

        submissions.submit(course.getUuid(), null);
        courseRepository.flush();
        assertThat(courseRepository.findByUuid(course.getUuid()).orElseThrow().getStatus()).isEqualTo(ContentStatus.IN_REVIEW);
    }

    @Test
    @DisplayName("a live, approved course is not submitted: its edits go to review by themselves")
    void liveCourseIsNotSubmitted() {
        Course course = persistCourse();
        course.setStatus(ContentStatus.PUBLISHED);
        course.setActive(true);
        course.setAdminApproved(true);
        courseRepository.saveAndFlush(course);
        when(preview.preview(course.getUuid())).thenReturn(previewWith(List.of()));
        assertThat(submissions.submission(course.getUuid()).state()).isEqualTo("published");
        assertThatThrownBy(() -> submissions.submit(course.getUuid(), null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("already approved and live");
        assertThatThrownBy(() -> submissions.requestChanges(course.getUuid(), "Fix it"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("is live");
    }

    private static CourseAssessmentPreviewDTO previewWith(List<CourseAssessmentPreviewDTO.Issue> issues) {
        List<CourseAssessmentPreviewDTO.Step> steps = List.of(new CourseAssessmentPreviewDTO.Step("structure", issues.stream()
                .anyMatch(i -> "error".equals(i.severity())) ? "needs_fixing" : "valid", (int) issues.stream().filter(i -> "error".equals(i.severity())).count(), 0, 0));
        return new CourseAssessmentPreviewDTO(UUID.randomUUID(), null, List.of(), BigDecimal.ZERO, List.of(), issues, steps,
                1, 1, issues.stream().noneMatch(i -> "error".equals(i.severity())));
    }

    private static CourseAssessmentPreviewDTO.Issue issue(String severity, String code, String message, String step) {
        return new CourseAssessmentPreviewDTO.Issue(severity, code, message, "course", null, step);
    }

    private Course persistCourse() {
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
        course.setStatus(ContentStatus.DRAFT);
        course.setActive(false);
        course.setAdminApproved(false);
        return courseRepository.saveAndFlush(course);
    }
}
