package apps.sarafrika.elimika.course.internal;

import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CoursePrerequisite;
import apps.sarafrika.elimika.course.repository.CoursePrerequisiteRepository;
import apps.sarafrika.elimika.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A creator may name their own draft course as a prerequisite while authoring, but a course cannot
 * be approved until every prerequisite it names has been approved itself — otherwise learners would
 * be sent to a course they cannot enrol in.
 */
@Component
@RequiredArgsConstructor
public class CoursePrerequisiteApprovalRule {

    private final CoursePrerequisiteRepository prerequisiteRepository;
    private final CourseRepository courseRepository;

    /**
     * @param courseUuid the course being approved, or the draft holding an edit being approved
     * @throws IllegalStateException naming every prerequisite that is not yet approved
     */
    public void enforce(UUID courseUuid) {
        List<UUID> prerequisiteUuids = prerequisiteRepository.findByCourseUuidOrderByIdAsc(courseUuid).stream()
                .map(CoursePrerequisite::getPrerequisiteCourseUuid)
                .distinct()
                .toList();
        if (prerequisiteUuids.isEmpty()) {
            return;
        }
        List<Course> unapproved = courseRepository.findByUuidIn(prerequisiteUuids).stream()
                .filter(prerequisite -> !Boolean.TRUE.equals(prerequisite.getAdminApproved()))
                .toList();
        if (!unapproved.isEmpty()) {
            String names = unapproved.stream()
                    .map(prerequisite -> "\"" + prerequisite.getName() + "\"")
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException("Approve the prerequisite course(s) first: " + names + ".");
        }
    }
}
