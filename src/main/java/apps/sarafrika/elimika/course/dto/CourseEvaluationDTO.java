package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * The course's evaluation instruments read as one piece: every master rubric (the rubrics its
 * competencies link) with its scoring levels, criteria, matrix descriptors, each criterion's grading
 * weight and minimum rating, and the competencies each criterion gives evidence for.
 */
@Schema(name = "CourseEvaluation", description = "A course's master instruments: its rubrics with their criteria and the competencies each criterion evidences, and its quizzes")
public record CourseEvaluationDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @Schema(description = "Master rubrics, numbered in order: those the competencies link, then any a task marks against")
        @JsonProperty("rubrics") List<Rubric> rubrics,
        @Schema(description = "Every criterion across the master rubrics, in rubric order, with its links; codes are unique across the course")
        @JsonProperty("criteria") List<Criterion> criteria,
        @Schema(description = "The course's quizzes, the instruments that need no rubric, with the tasks that use them")
        @JsonProperty("quizzes") List<Quiz> quizzes
) {
    @Schema(name = "CourseEvaluationRubric")
    public record Rubric(
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "Rubric n, in course order")
            @JsonProperty("number") int number,
            @JsonProperty("title") String title,
            @JsonProperty("version_number") Integer versionNumber,
            @Schema(description = "The family's latest version when this is not it")
            @JsonProperty("latest_version_uuid") UUID latestVersionUuid,
            @Schema(description = "Graded work or a published course refers to it, so its structure cannot change")
            @JsonProperty("locked") boolean locked,
            @Schema(description = "Competencies that link this rubric, by uuid")
            @JsonProperty("competency_uuids") List<UUID> competencyUuids,
            @Schema(description = "Scoring levels, lowest first")
            @JsonProperty("levels") List<Level> levels,
            @JsonProperty("criteria") List<Criterion> criteria,
            @Schema(description = "Sum of the criteria's master grading weights; null when none is set")
            @JsonProperty("weight_total") BigDecimal weightTotal,
            @Schema(description = "Tasks of this course that mark against the rubric")
            @JsonProperty("tasks") List<TaskUse> tasks
    ) {
    }

    @Schema(name = "CourseEvaluationLevel")
    public record Level(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("points") BigDecimal points,
            @JsonProperty("level_order") Integer levelOrder,
            @JsonProperty("is_passing") Boolean passing
    ) {
    }

    @Schema(name = "CourseEvaluationCriterion")
    public record Criterion(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("rubric_uuid") UUID rubricUuid,
            @Schema(description = "EC-nn, unique across the course's master rubrics")
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("observable_evidence") String observableEvidence,
            @JsonProperty("weight_percentage") BigDecimal weightPercentage,
            @JsonProperty("minimum_level_order") Integer minimumLevelOrder,
            @JsonProperty("display_order") Integer displayOrder,
            @Schema(description = "The descriptor for each level, keyed by level uuid; a missing level has no descriptor yet")
            @JsonProperty("descriptors") List<Descriptor> descriptors,
            @Schema(description = "The competencies this criterion gives evidence for, with the task defaults")
            @JsonProperty("links") List<Link> links,
            @Schema(description = "Tasks of this course that mark on this criterion")
            @JsonProperty("task_uuids") List<UUID> taskUuids
    ) {
    }

    @Schema(name = "CourseEvaluationDescriptor")
    public record Descriptor(
            @JsonProperty("level_uuid") UUID levelUuid,
            @JsonProperty("description") String description
    ) {
    }

    @Schema(name = "CourseEvaluationLink")
    public record Link(
            @JsonProperty("competency_uuid") UUID competencyUuid,
            @JsonProperty("competency_code") String competencyCode,
            @JsonProperty("competency_name") String competencyName,
            @Schema(description = "Relative evidence weight a task starts with")
            @JsonProperty("evidence_weight") BigDecimal evidenceWeight,
            @JsonProperty("required") boolean required,
            @Schema(description = "Source minimum a task starts with; null inherits the competency threshold")
            @JsonProperty("minimum_percentage") BigDecimal minimumPercentage
    ) {
    }

    @Schema(name = "CourseEvaluationQuiz")
    public record Quiz(
            @JsonProperty("uuid") UUID uuid,
            @Schema(description = "Quiz n, in lesson order")
            @JsonProperty("number") int number,
            @JsonProperty("title") String title,
            @JsonProperty("lesson_uuid") UUID lessonUuid,
            @JsonProperty("lesson_number") Integer lessonNumber,
            @JsonProperty("lesson_title") String lessonTitle,
            @JsonProperty("questions") int questions,
            @JsonProperty("total_points") BigDecimal totalPoints,
            @Schema(description = "Tasks of this course marked with the quiz")
            @JsonProperty("tasks") List<TaskUse> tasks
    ) {
    }

    @Schema(name = "CourseEvaluationTaskUse")
    public record TaskUse(
            @JsonProperty("line_item_uuid") UUID lineItemUuid,
            @JsonProperty("title") String title,
            @Schema(description = "Criteria of the rubric this task marks on; empty means every criterion, equally")
            @JsonProperty("criteria_uuids") List<UUID> criteriaUuids
    ) {
    }
}
