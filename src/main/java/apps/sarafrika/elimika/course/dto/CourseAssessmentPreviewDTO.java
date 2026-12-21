package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.CompetencyEvidenceAggregation;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** A course's assessment configuration read as one piece, with the problems found in it. */
@Schema(name = "CourseAssessmentPreview",
        description = "The components, tasks and competency coverage of a course's assessment, and every configuration problem found")
public record CourseAssessmentPreviewDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @JsonProperty("policy") CourseAssessmentPolicyDTO policy,
        @JsonProperty("components") List<Component> components,
        @Schema(description = "Sum of the active components' weights; 100 when balanced.")
        @JsonProperty("component_weight_total") BigDecimal componentWeightTotal,
        @JsonProperty("competencies") List<Competency> competencies,
        @JsonProperty("issues") List<Issue> issues,
        @Schema(description = "True when no issue is an error.")
        @JsonProperty("ready") boolean ready
) {
    @Schema(name = "CourseAssessmentPreviewComponent")
    public record Component(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("title") String title,
            @JsonProperty("weight_percentage") BigDecimal weightPercentage,
            @JsonProperty("aggregation_strategy") CourseAssessmentAggregationStrategy aggregationStrategy,
            @JsonProperty("is_required") boolean required,
            @JsonProperty("attendance") boolean attendance,
            @JsonProperty("tasks") List<Task> tasks,
            @Schema(description = "Sum of the tasks' weights under a weighted-average component; null otherwise.")
            @JsonProperty("task_weight_total") BigDecimal taskWeightTotal
    ) {
    }

    @Schema(name = "CourseAssessmentPreviewTask")
    public record Task(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("title") String title,
            @JsonProperty("lesson_number") Integer lessonNumber,
            @JsonProperty("weight_percentage") BigDecimal weightPercentage,
            @JsonProperty("max_score") BigDecimal maxScore,
            @JsonProperty("rubrics") int rubrics,
            @JsonProperty("criteria") int criteria,
            @JsonProperty("evidence") int evidence,
            @JsonProperty("mandatory_pass") boolean mandatoryPass,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage
    ) {
    }

    @Schema(name = "CourseAssessmentPreviewCompetency")
    public record Competency(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("name") String name,
            @JsonProperty("outcome_description") String outcomeDescription,
            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
            @JsonProperty("minimum_qualifying_tasks") int minimumQualifyingTasks,
            @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
            @JsonProperty("required_for_completion") boolean requiredForCompletion,
            @JsonProperty("final_evidence_required") boolean finalEvidenceRequired,
            @Schema(description = "Tasks that feed the competency, with how many evidence rows each contributes.")
            @JsonProperty("tasks") List<CompetencyTask> tasks,
            @JsonProperty("final_evidence_mapped") boolean finalEvidenceMapped,
            @Schema(description = "Enough tasks (and final evidence, when required) are mapped for the competency to be decidable.")
            @JsonProperty("coverage_ok") boolean coverageOk
    ) {
    }

    @Schema(name = "CourseAssessmentPreviewCompetencyTask")
    public record CompetencyTask(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("title") String title,
            @JsonProperty("evidence_rows") int evidenceRows,
            @JsonProperty("final") boolean finalEvidence
    ) {
    }

    @Schema(name = "CourseAssessmentPreviewIssue")
    public record Issue(
            @Schema(description = "error blocks a sound publish; warning is advice.")
            @JsonProperty("severity") String severity,
            @JsonProperty("code") String code,
            @JsonProperty("message") String message,
            @Schema(description = "component, task, competency, lesson, rubric or policy.")
            @JsonProperty("subject_type") String subjectType,
            @JsonProperty("subject_uuid") UUID subjectUuid
    ) {
    }
}
