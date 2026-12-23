package apps.sarafrika.elimika.shared.spi.enrollment;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when attendance is marked for a class enrollment.
 */
public record AttendanceMarkedEventDTO(
        UUID enrollmentUuid,
        UUID instanceUuid,
        UUID studentUuid,
        UUID classDefinitionUuid,
        UUID instructorUuid,
        String attendanceStatus,
        LocalDateTime markedAt,
        String classTitle,
        Integer sessionNumber,
        UUID lessonUuid,
        /** Attended, but arrived late. */
        Boolean late,
        /** Minutes actually attended, when recorded. */
        Integer minutesAttended,
        /** The session's scheduled length in minutes. */
        Integer sessionMinutes
) { }
