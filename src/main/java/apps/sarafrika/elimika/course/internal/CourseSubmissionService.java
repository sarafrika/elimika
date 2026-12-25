package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.dto.CourseAssessmentPreviewDTO;
import apps.sarafrika.elimika.course.dto.CourseDTO;
import apps.sarafrika.elimika.course.dto.CourseSubmissionDTO;
import apps.sarafrika.elimika.course.model.ContentModerationHistory;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.repository.ContentModerationHistoryRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import apps.sarafrika.elimika.course.service.ContentModerationHistoryService;
import apps.sarafrika.elimika.course.service.CoursePendingEditService;
import apps.sarafrika.elimika.course.service.CourseService;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.ModerationAction;
import apps.sarafrika.elimika.course.util.enums.ModerationContentType;
import apps.sarafrika.elimika.shared.event.notification.NotificationRequestedEvent;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.coursecreator.spi.CourseCreatorLookupService;
import apps.sarafrika.elimika.shared.spi.PartyNameLookupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The builder's Review and submit step and the moderator's decisions on it. A creator submits a
 * finished course for review (optionally with a note); it waits in review, hidden from learners,
 * until a moderator approves it, which publishes it, or sends it back with remarks, which returns it
 * to draft. A live, approved course does not need submitting: its edits go to review by themselves.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class CourseSubmissionService {

    private final CourseRepository courseRepository;
    private final CourseService courseService;
    private final CourseAssessmentPreview preview;
    private final CoursePendingEditService pendingEdits;
    private final ContentModerationHistoryService historyService;
    private final ContentModerationHistoryRepository historyRepository;
    private final PartyNameLookupService partyNames;
    private final CourseCreatorLookupService courseCreatorLookupService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public CourseSubmissionDTO submission(UUID courseUuid) {
        Course course = course(courseUuid);
        CourseAssessmentPreviewDTO checked = preview.preview(courseUuid);
        List<CourseAssessmentPreviewDTO.Issue> blocking = checked.issues().stream().filter(i -> "error".equals(i.severity())).toList();
        List<CourseAssessmentPreviewDTO.Issue> warnings = checked.issues().stream().filter(i -> "warning".equals(i.severity())).toList();
        List<CourseAssessmentPreviewDTO.Issue> notes = checked.issues().stream().filter(i -> "note".equals(i.severity())).toList();
        List<String> missing = missingDetails(course);

        List<ContentModerationHistory> rows = historyRepository
                .findByContentTypeAndContentUuidOrderByCreatedDateDesc(ModerationContentType.COURSE, courseUuid, PageRequest.of(0, 100))
                .getContent();
        Map<UUID, String> names = partyNames.findUserNames(rows.stream().map(ContentModerationHistory::getModeratorUuid)
                .filter(Objects::nonNull).distinct().toList());
        List<CourseSubmissionDTO.Entry> history = rows.stream()
                .map(row -> new CourseSubmissionDTO.Entry(row.getAction(), row.getReason(), row.getModeratorUuid(),
                        row.getModeratorUuid() == null ? null : names.get(row.getModeratorUuid()), row.getCreatedDate()))
                .toList();

        String state = state(course, rows);
        boolean ready = blocking.isEmpty() && missing.isEmpty();
        boolean canSubmit = ready && ("draft".equals(state) || "changes_requested".equals(state) || "rejected".equals(state));
        String remarks = ("changes_requested".equals(state) || "rejected".equals(state)) && !rows.isEmpty() ? rows.getFirst().getReason() : null;
        String next = switch (state) {
            case "in_review" -> "A moderator reviews the course; it stays hidden from learners until approved";
            case "changes_requested" -> "You: make the changes the moderator asked for, then submit again";
            case "rejected" -> "You: address the moderator's remarks, then submit again";
            case "published" -> "Nothing: the course is live. Edits you make go to review by themselves";
            case "published_with_pending_edit" -> "A moderator reviews your edits; learners see the live version until then";
            default -> ready ? "You: submit the course for review" : "You: fix the blocking checks, then submit";
        };
        return new CourseSubmissionDTO(courseUuid, state, next, ready, canSubmit, checked.validSteps(), checked.totalSteps(), checked.steps(),
                blocking, warnings, notes, missing, remarks, history);
    }

    /** The creator sends the course to a moderator. */
    public CourseSubmissionDTO submit(UUID courseUuid, String note) {
        Course course = course(courseUuid);
        if (course.getParentCourseUuid() != null) {
            throw new IllegalStateException("This is the working draft of a live course; its edits go to review by themselves");
        }
        if (Boolean.TRUE.equals(course.getAdminApproved()) && course.getStatus() == ContentStatus.PUBLISHED) {
            throw new IllegalStateException("The course is already approved and live; edits you make go to review by themselves");
        }
        CourseSubmissionDTO current = submission(courseUuid);
        if ("in_review".equals(current.state())) {
            throw new IllegalStateException("The course is already waiting for a moderator");
        }
        if (!current.missingDetails().isEmpty()) {
            throw new IllegalArgumentException("Before submitting: " + String.join("; ", current.missingDetails()));
        }
        if (!current.blocking().isEmpty()) {
            throw new IllegalArgumentException(current.blocking().size() + (current.blocking().size() == 1 ? " blocking check fails" : " blocking checks fail")
                    + ": " + current.blocking().getFirst().message());
        }
        course.setStatus(ContentStatus.IN_REVIEW);
        // Only a published course may be active: one waiting for review is hidden from learners.
        course.setActive(false);
        course.setAdminApproved(false);
        courseRepository.save(course);
        historyService.record(ModerationContentType.COURSE, courseUuid, ModerationAction.SUBMITTED, blankToNull(note));
        log.info("Course {} submitted for review", courseUuid);
        return submission(courseUuid);
    }

    /** A moderator approves a course in review: it is approved and published. */
    public CourseDTO approve(UUID courseUuid, String reason) {
        Course course = course(courseUuid);
        CourseDTO approved = courseService.approveCourse(courseUuid, reason);
        if (course.getStatus() != ContentStatus.PUBLISHED) {
            approved = courseService.publishCourse(courseUuid);
        }
        return approved;
    }

    /** A moderator sends the course back to its creator with remarks; it returns to draft. */
    public CourseDTO requestChanges(UUID courseUuid, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Say what the creator should change");
        }
        Course course = course(courseUuid);
        if (Boolean.TRUE.equals(course.getAdminApproved()) && course.getStatus() == ContentStatus.PUBLISHED) {
            throw new IllegalStateException("The course is live; reject its pending edit or revoke its approval instead");
        }
        course.setStatus(ContentStatus.DRAFT);
        course.setActive(false);
        course.setAdminApproved(false);
        courseRepository.save(course);
        historyService.record(ModerationContentType.COURSE, courseUuid, ModerationAction.CHANGES_REQUESTED, reason.trim());
        notifyCreator(course, reason.trim());
        log.info("Changes requested on course {}", courseUuid);
        return courseService.getCourseByUuid(courseUuid);
    }

    // ------------------------------------------------------------------- helpers

    private String state(Course course, List<ContentModerationHistory> rows) {
        if (course.getStatus() == ContentStatus.PUBLISHED && Boolean.TRUE.equals(course.getAdminApproved())) {
            return pendingEdits.findPending(course.getUuid()).isPresent() ? "published_with_pending_edit" : "published";
        }
        if (course.getStatus() == ContentStatus.IN_REVIEW
                || (course.getStatus() == ContentStatus.PUBLISHED && !Boolean.TRUE.equals(course.getAdminApproved()))) {
            return "in_review";
        }
        ModerationAction last = rows.isEmpty() ? null : rows.getFirst().getAction();
        if (last == ModerationAction.CHANGES_REQUESTED) {
            return "changes_requested";
        }
        if (last == ModerationAction.REJECTED || last == ModerationAction.REVOKED) {
            return "rejected";
        }
        return "draft";
    }

    private static List<String> missingDetails(Course course) {
        List<String> missing = new ArrayList<>();
        if (course.getName() == null || course.getName().isBlank()) {
            missing.add("Give the course a name");
        }
        if (course.getDescription() == null || course.getDescription().isBlank()) {
            missing.add("Describe the course");
        }
        return missing;
    }

    private void notifyCreator(Course course, String reason) {
        if (course.getCourseCreatorUuid() == null) {
            return;
        }
        UUID recipient = courseCreatorLookupService.getCourseCreatorUserUuid(course.getCourseCreatorUuid()).orElse(null);
        if (recipient == null) {
            return;
        }
        String name = course.getName() == null ? "Your course" : course.getName();
        eventPublisher.publishEvent(NotificationRequestedEvent.inApp(recipient, "COURSE_CHANGES_REQUESTED", "INBOX",
                "Changes requested", name + " needs changes before it can be published.",
                "/dashboard/course-creator/course-management/create-course?id=" + course.getUuid(),
                Map.of("course_uuid", course.getUuid(), "course_name", name, "reason", reason),
                "course-moderation:" + course.getUuid() + ":COURSE_CHANGES_REQUESTED:" + System.currentTimeMillis()));
    }

    private Course course(UUID courseUuid) {
        return courseRepository.findByUuid(courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + courseUuid));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
