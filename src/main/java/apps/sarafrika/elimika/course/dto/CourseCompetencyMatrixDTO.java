package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Planned competency coverage: which tasks will give evidence for each competency. Not learner results. */
@Schema(name = "CourseCompetencyMatrix",
        description = "Each competency against the tasks that will give evidence for it, groupable by lesson or by task")
public record CourseCompetencyMatrixDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @JsonProperty("lessons") List<Lesson> lessons,
        @Schema(description = "Tasks in course order")
        @JsonProperty("tasks") List<Task> tasks,
        @JsonProperty("competencies") List<Competency> competencies
) {
    @Schema(name = "CourseCompetencyMatrixLesson")
    public record Lesson(
            @JsonProperty("lesson_uuid") UUID lessonUuid,
            @JsonProperty("lesson_number") Integer lessonNumber,
            @JsonProperty("title") String title
    ) {
    }

    @Schema(name = "CourseCompetencyMatrixTask")
    public record Task(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @Schema(description = "AT-nn")
            @JsonProperty("code") String code,
            @JsonProperty("title") String title,
            @JsonProperty("lesson_uuid") UUID lessonUuid,
            @JsonProperty("final_assessment") boolean finalAssessment,
            @Schema(description = "The instrument the task marks with, e.g. \"Pulse Control Rubric v2 · 3 criteria\"")
            @JsonProperty("instrument") String instrument
    ) {
    }

    @Schema(name = "CourseCompetencyMatrixCompetency")
    public record Competency(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("outcome_codes") List<String> outcomeCodes,
            @JsonProperty("attainment_threshold_percentage") BigDecimal attainmentThresholdPercentage,
            @JsonProperty("minimum_qualifying_tasks") int minimumQualifyingTasks,
            @JsonProperty("required_for_completion") boolean requiredForCompletion,
            @JsonProperty("final_evidence_required") boolean finalEvidenceRequired,
            @JsonProperty("planned_tasks") int plannedTasks,
            @JsonProperty("final_evidence_mapped") boolean finalEvidenceMapped,
            @JsonProperty("coverage_ok") boolean coverageOk,
            @Schema(description = "One cell per task that gives evidence for the competency")
            @JsonProperty("cells") List<Cell> cells
    ) {
    }

    @Schema(name = "CourseCompetencyMatrixCell")
    public record Cell(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @Schema(description = "Where the evidence is read: criterion names, a rubric, or the task score")
            @JsonProperty("sources") List<String> sources,
            @Schema(description = "At least one of the task's evidence rows is a required source")
            @JsonProperty("required") boolean required,
            @Schema(description = "The task's evidence rows for the competency, one per source")
            @JsonProperty("evidence") List<Evidence> evidence
    ) {
    }

    @Schema(name = "CourseCompetencyMatrixEvidence")
    public record Evidence(
            @Schema(description = "Where the evidence is read: a criterion, a rubric, or the task score")
            @JsonProperty("source") String source,
            @Schema(description = "Relative weight among the competency's evidence; not a percentage")
            @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
            @Schema(description = "The percentage this source must reach to qualify; null inherits the competency threshold")
            @JsonProperty("minimum_percentage") BigDecimal minimumPercentage,
            @JsonProperty("required") boolean required,
            @JsonProperty("counts_as_final") boolean countsAsFinal
    ) {
    }
}
