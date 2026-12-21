package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/** What a course's upgrade to a rubric's latest version changed. */
@Schema(name = "CourseRubricUpgrade", description = "The result of re-pointing a course from one rubric version to the latest")
public record CourseRubricUpgradeDTO(
        @Schema(description = "The course that was changed: the draft, on a live course with a pending edit.")
        @JsonProperty("course_uuid") UUID courseUuid,
        @JsonProperty("from_rubric_uuid") UUID fromRubricUuid,
        @JsonProperty("from_version") int fromVersion,
        @JsonProperty("to_rubric_uuid") UUID toRubricUuid,
        @JsonProperty("to_version") int toVersion,
        @Schema(description = "Competencies whose rubric list now names the new version.")
        @JsonProperty("competencies") int competencies,
        @JsonProperty("components") int components,
        @JsonProperty("line_items") int lineItems,
        @Schema(description = "Assignments and quizzes whose own rubric pointer now names the new version.")
        @JsonProperty("tasks") int tasks,
        @Schema(description = "Task criteria selections moved to the matching criterion of the new version.")
        @JsonProperty("criteria_rows") int criteriaRows,
        @Schema(description = "Competency evidence rows moved to the matching criterion of the new version.")
        @JsonProperty("evidence_rows") int evidenceRows,
        @Schema(description = "Selection and evidence rows dropped because the new version has no matching criterion.")
        @JsonProperty("dropped_rows") int droppedRows
) {
}
