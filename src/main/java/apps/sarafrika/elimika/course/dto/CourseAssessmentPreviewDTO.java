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
        @Schema(description = "Each builder step's readiness, in builder order")
        @JsonProperty("steps") List<Step> steps,
        @Schema(description = "Steps in the valid states, over the steps counted")
        @JsonProperty("valid_steps") int validSteps,
        @JsonProperty("total_steps") int totalSteps,
        @Schema(description = "True when no issue is an error: the configuration can be published.")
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
            @JsonProperty("must_pass") boolean mustPass,
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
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
            @JsonProperty("pass_mark_percentage") BigDecimal passMarkPercentage,
            @Schema(description = "Practice only: no weight, no part in the grade")
            @JsonProperty("formative") boolean formative,
            @JsonProperty("required") boolean required,
            @JsonProperty("final_assessment") boolean finalAssessment,
            @JsonProperty("academic_only") boolean academicOnly,
            @Schema(description = "Share of the course score: component weight × task share within it")
            @JsonProperty("course_contribution_percentage") BigDecimal courseContributionPercentage
    ) {
    }

    @Schema(name = "CourseAssessmentPreviewCompetency")
    public record Competency(
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "CMP-nn")
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @Schema(description = "Codes of the outcomes the competency serves, e.g. CLO-01, CLO-03")
            @JsonProperty("outcome_codes") List<String> outcomeCodes,
            @JsonProperty("outcome_uuids") List<UUID> outcomeUuids,
            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
            @JsonProperty("minimum_qualifying_tasks") int minimumQualifyingTasks,
            @JsonProperty("evidence_aggregation") CompetencyEvidenceAggregation evidenceAggregation,
            @JsonProperty("required_for_completion") boolean requiredForCompletion,
            @JsonProperty("final_evidence_required") boolean finalEvidenceRequired,
            @Schema(description = "Tasks that feed the competency, with how many evidence rows each contributes.")
            @JsonProperty("tasks") List<CompetencyTask> tasks,
            @Schema(description = "Distinct tasks that feed the competency evidence; planned coverage, not attainment")
            @JsonProperty("planned_tasks") int plannedTasks,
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
            @JsonProperty("subject_uuid") UUID subjectUuid,
            @Schema(description = "The builder step where this is fixed: course, outcomes, competencies, evaluation, structure, lessons, tasks or policy")
            @JsonProperty("step") String step
    ) {
    }

    /** One builder step's readiness, from the issues tagged with it. */
    @Schema(name = "CourseAssessmentPreviewStep")
    public record Step(
            @Schema(description = "course, outcomes, competencies, evaluation, structure, lessons, tasks or policy")
            @JsonProperty("key") String key,
            @Schema(description = "not_started, needs_fixing, valid_with_notes or valid")
            @JsonProperty("state") String state,
            @JsonProperty("errors") int errors,
            @JsonProperty("warnings") int warnings,
            @JsonProperty("notes") int notes
    ) {
    }
}
