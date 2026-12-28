package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A course's assessment read as a plan of tasks: one row per task (and one per attendance component),
 * with the same columns the CSV export carries. Every cell is text, ready to show.
 */
@Schema(name = "CourseBlueprint",
        description = "The assessment blueprint: one row per task with its lesson, method, weights, requirement, evidence, instrument and validation")
public record CourseBlueprintDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @Schema(description = "The version these rows describe, e.g. \"Draft v3\" or \"Published v2\"")
        @JsonProperty("version_label") String versionLabel,
        @Schema(description = "Sum of the active components' weights")
        @JsonProperty("weight_allocated") BigDecimal weightAllocated,
        @JsonProperty("tasks") int tasks,
        @JsonProperty("evidence_links") int evidenceLinks,
        @JsonProperty("blocking_checks") int blockingChecks,
        @Schema(description = "Every column, in export order")
        @JsonProperty("columns") List<Column> columns,
        @Schema(description = "Named column groups (Summary, Weights, Coverage, Evidence, Everything): the column keys each shows after Task")
        @JsonProperty("groups") List<Group> groups,
        @JsonProperty("rows") List<Row> rows
) {
    @Schema(name = "CourseBlueprintColumn")
    public record Column(
            @JsonProperty("key") String key,
            @JsonProperty("label") String label,
            @Schema(description = "Identity, Assessment, Grading, Evidence or Governance")
            @JsonProperty("area") String area
    ) {
    }

    @Schema(name = "CourseBlueprintGroup")
    public record Group(
            @JsonProperty("name") String name,
            @JsonProperty("keys") List<String> keys
    ) {
    }

    @Schema(name = "CourseBlueprintRow")
    public record Row(
            @Schema(description = "The task's line item; null on an attendance row")
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @Schema(description = "True when the row has no validation problem")
            @JsonProperty("ready") boolean ready,
            @Schema(description = "Cell text by column key")
            @JsonProperty("cells") Map<String, String> cells
    ) {
    }
}
