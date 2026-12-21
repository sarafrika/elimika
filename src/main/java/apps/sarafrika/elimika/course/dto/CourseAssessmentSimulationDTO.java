package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A hypothetical learner run through the course's assessment configuration. */
public final class CourseAssessmentSimulationDTO {

    private CourseAssessmentSimulationDTO() {
    }

    @Schema(name = "CourseAssessmentSimulationRequest",
            description = "What the imagined learner scores: a default percentage for every task, per-task overrides, and attendance")
    public record Request(
            @Schema(description = "Percentage every task scores unless overridden. 100 when omitted.", example = "75")
            @DecimalMin("0") @DecimalMax("100")
            @JsonProperty("default_percentage") BigDecimal defaultPercentage,
            @Schema(description = "Per-task percentages by line item uuid.")
            @JsonProperty("task_percentages") Map<UUID, BigDecimal> taskPercentages,
            @Schema(description = "Percentage on the attendance component; the default percentage when omitted.")
            @DecimalMin("0") @DecimalMax("100")
            @JsonProperty("attendance_percentage") BigDecimal attendancePercentage
    ) {
    }

    @Schema(name = "CourseAssessmentSimulation",
            description = "The grade, result and competency standing the configuration would give the imagined learner")
    public record Result(
            @JsonProperty("components") List<Component> components,
            @JsonProperty("final_grade") BigDecimal finalGrade,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
            @JsonProperty("result") CourseResultStatus result,
            @Schema(description = "Why the result is what it is, in order of the rules applied.")
            @JsonProperty("reasons") List<String> reasons,
            @JsonProperty("competencies") List<CourseCompetencyAttainmentDTO> competencies
    ) {
    }

    @Schema(name = "CourseAssessmentSimulationComponent")
    public record Component(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("title") String title,
            @JsonProperty("weight_percentage") BigDecimal weightPercentage,
            @JsonProperty("percentage") BigDecimal percentage,
            @JsonProperty("tasks") List<Task> tasks
    ) {
    }

    @Schema(name = "CourseAssessmentSimulationTask")
    public record Task(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("title") String title,
            @JsonProperty("percentage") BigDecimal percentage,
            @Schema(description = "The percentage the component actually counted: zero for a must-pass task below its pass mark under zero_task.")
            @JsonProperty("counted_percentage") BigDecimal countedPercentage,
            @JsonProperty("below_pass_mark") boolean belowPassMark
    ) {
    }
}
