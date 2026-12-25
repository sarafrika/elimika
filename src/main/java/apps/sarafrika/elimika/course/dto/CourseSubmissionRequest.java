package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** The creator's note when submitting, or a moderator's remarks when sending a course back. */
@Schema(name = "CourseSubmissionRequest")
public record CourseSubmissionRequest(
        @Schema(description = "Submitting: what changed and what the reviewer should look at (optional). Requesting changes: what to fix (required).")
        @Size(max = 4000, message = "The note must be at most 4000 characters")
        @JsonProperty("reason") String reason
) {
}
