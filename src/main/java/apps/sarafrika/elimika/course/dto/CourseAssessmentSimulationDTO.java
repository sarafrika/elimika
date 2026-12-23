package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import apps.sarafrika.elimika.course.util.enums.CourseResultStatus;
import apps.sarafrika.elimika.course.util.enums.SimulationScenario;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A hypothetical learner run through the course's assessment configuration by the same rules that grade real learners. */
public final class CourseAssessmentSimulationDTO {

    private CourseAssessmentSimulationDTO() {
    }

    @Schema(name = "CourseAssessmentSimulationRequest",
            description = "A named scenario, or what the imagined learner does: a default percentage for every task, per-task "
                    + "overrides, missing, late and gate-failed tasks, attempt numbers and attendance. A scenario fills these in; "
                    + "any field sent alongside it overrides the scenario's choice.")
    public record Request(
            @Schema(description = "A named situation: perfect, mandatory_criterion, missing_task, low_ratings, competency_short, excused_all, rejected or reassessment.")
            @JsonProperty("scenario") SimulationScenario scenario,
            @Schema(description = "Percentage every task scores unless overridden. 100 when omitted.", example = "75")
            @DecimalMin("0") @DecimalMax("100")
            @JsonProperty("default_percentage") BigDecimal defaultPercentage,
            @Schema(description = "Per-task percentages by line item uuid.")
            @JsonProperty("task_percentages") Map<UUID, BigDecimal> taskPercentages,
            @Schema(description = "Percentage on the attendance component; the default percentage when omitted.")
            @DecimalMin("0") @DecimalMax("100")
            @JsonProperty("attendance_percentage") BigDecimal attendancePercentage,
            @Schema(description = "The learner was excused from every session; the policy's all-excused rule applies.")
            @JsonProperty("attendance_excused") Boolean attendanceExcused,
            @Schema(description = "Tasks with no approved attempt.")
            @JsonProperty("missing_task_uuids") List<UUID> missingTaskUuids,
            @Schema(description = "Tasks submitted after their due date; the late penalty comes off.")
            @JsonProperty("late_task_uuids") List<UUID> lateTaskUuids,
            @Schema(description = "Tasks where a rating fell below a criterion minimum.")
            @JsonProperty("gate_failed_task_uuids") List<UUID> gateFailedTaskUuids,
            @Schema(description = "Attempt number per task; 1 when omitted. A later attempt is capped by the policy.")
            @JsonProperty("attempts") Map<UUID, Integer> attempts
    ) {
    }

    @Schema(name = "CourseAssessmentSimulation",
            description = "The decision the configuration would give the imagined learner, why, and the maths behind it")
    public record Result(
            @JsonProperty("scenario") SimulationScenario scenario,
            @Schema(description = "What the simulator had to change to stage the scenario in this course, if anything.")
            @JsonProperty("scenario_note") String scenarioNote,
            @Schema(description = "One line on the decision.")
            @JsonProperty("headline") String headline,
            @Schema(description = "pass, fail, mandatory_fail, completion_held or incomplete.")
            @JsonProperty("outcome") String outcome,
            @JsonProperty("result") CourseResultStatus result,
            @JsonProperty("final_grade") BigDecimal finalGrade,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
            @Schema(description = "Pass, Fail or Incomplete: the grade against the pass mark alone.")
            @JsonProperty("academic_decision") String academicDecision,
            @JsonProperty("competencies_attained") int competenciesAttained,
            @JsonProperty("competencies_total") int competenciesTotal,
            @JsonProperty("components") List<Component> components,
            @Schema(description = "What is holding the result and what to do about it, in the order the rules applied.")
            @JsonProperty("reasons") List<Reason> reasons,
            @JsonProperty("competencies") List<CourseCompetencyAttainmentDTO> competencies
    ) {
    }

    @Schema(name = "CourseAssessmentSimulationReason")
    public record Reason(
            @JsonProperty("code") String code,
            @JsonProperty("text") String text,
            @JsonProperty("fix") String fix,
            @Schema(description = "task, component, competency, attendance or course")
            @JsonProperty("subject_type") String subjectType,
            @JsonProperty("subject_uuid") UUID subjectUuid
    ) {
    }

    @Schema(name = "CourseAssessmentSimulationComponent")
    public record Component(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("title") String title,
            @JsonProperty("weight_percentage") BigDecimal weightPercentage,
            @JsonProperty("aggregation_strategy") CourseAssessmentAggregationStrategy aggregationStrategy,
            @JsonProperty("attendance") boolean attendance,
            @JsonProperty("must_pass") boolean mustPass,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
            @Schema(description = "The component's score; null when held or left out.")
            @JsonProperty("percentage") BigDecimal percentage,
            @Schema(description = "What the component adds to the course score: its score × its share of the applied weight.")
            @JsonProperty("contribution_percentage") BigDecimal contributionPercentage,
            @Schema(description = "met, not_met, held or left_out")
            @JsonProperty("requirement") String requirement,
            @JsonProperty("tasks") List<Task> tasks
    ) {
    }

    @Schema(name = "CourseAssessmentSimulationTask")
    public record Task(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("title") String title,
            @JsonProperty("formative") boolean formative,
            @JsonProperty("required") boolean required,
            @JsonProperty("must_pass") boolean mustPass,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
            @JsonProperty("attempt") int attempt,
            @JsonProperty("missing") boolean missing,
            @JsonProperty("late") boolean late,
            @JsonProperty("capped") boolean capped,
            @JsonProperty("gate_failed") boolean gateFailed,
            @Schema(description = "The percentage scored, after the late penalty and the reassessment cap; null when missing.")
            @JsonProperty("percentage") BigDecimal percentage,
            @Schema(description = "The percentage the component counted: zero under a zero rule, null when left out or holding.")
            @JsonProperty("counted_percentage") BigDecimal countedPercentage,
            @JsonProperty("below_pass_mark") boolean belowPassMark,
            @Schema(description = "met, not_met, incomplete, left_out or practice")
            @JsonProperty("requirement") String requirement
    ) {
    }
}
