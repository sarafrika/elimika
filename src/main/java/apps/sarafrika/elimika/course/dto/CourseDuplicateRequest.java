package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Optional overrides for a course copy. Both fields may be omitted.
 */
@Schema(name = "CourseDuplicateRequest", description = "Name and code for a copy of an existing course",
        example = """
                {
                  "name": "Introduction to Piano (2027 intake)",
                  "course_code": "PIANO-101-B"
                }
                """)
public record CourseDuplicateRequest(
        @Schema(description = "**[OPTIONAL]** The copy's name. Defaults to \"Copy of <source name>\".")
        @Size(max = 255, message = "Course name must not exceed 255 characters")
        @JsonProperty("name") String name,

        @Schema(description = "**[OPTIONAL]** The copy's course code; must be unique. Defaults to none, "
                + "because course codes are unique and the source's code is taken.")
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9-]{1,29}$",
                message = "Course code must be 2-30 letters, digits or hyphens")
        @JsonProperty("course_code") String courseCode
) {
}
