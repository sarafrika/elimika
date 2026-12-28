package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** The course's lesson plans: what each lesson teaches against what its tasks assess. */
@Schema(name = "CourseLessonPlan", description = "Each lesson's planned competencies and outcomes, set beside the competencies its tasks assess")
public record CourseLessonPlanDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @JsonProperty("lessons") List<Lesson> lessons,
        @Schema(description = "Every competency of the course, for choosing a lesson's plan; uuids are those this plan is read from")
        @JsonProperty("competencies") List<CompetencyOption> competencies,
        @Schema(description = "Every outcome of the course")
        @JsonProperty("outcomes") List<Outcome> outcomes,
        @Schema(description = "Lessons that plan at least one competency")
        @JsonProperty("planned_lessons") int plannedLessons,
        @Schema(description = "Planned competencies, across all lessons, that no task in the lesson assesses yet")
        @JsonProperty("not_assessed_yet") int notAssessedYet,
        @Schema(description = "Lessons with no task that are not marked as deliberately unassessed")
        @JsonProperty("lessons_without_tasks") int lessonsWithoutTasks
) {
    @Schema(name = "CourseLessonPlanLesson")
    public record Lesson(
            @JsonProperty("lesson_uuid") UUID lessonUuid,
            @JsonProperty("lesson_number") Integer lessonNumber,
            @JsonProperty("title") String title,
            @Schema(description = "Learn pages") @JsonProperty("content_count") int contentCount,
            @Schema(description = "Practice activities") @JsonProperty("practice_count") int practiceCount,
            @Schema(description = "Graded tasks in the lesson") @JsonProperty("task_count") int taskCount,
            @Schema(description = "Competencies the lesson teaches, each saying whether a task in the lesson assesses it")
            @JsonProperty("planned_competencies") List<Competency> plannedCompetencies,
            @Schema(description = "Outcomes the planned competencies serve")
            @JsonProperty("competency_outcomes") List<Outcome> competencyOutcomes,
            @Schema(description = "Outcomes taught beyond the planned competencies")
            @JsonProperty("extra_outcomes") List<Outcome> extraOutcomes,
            @JsonProperty("outcome_rationale") String outcomeRationale,
            @JsonProperty("assessment_exempt") boolean assessmentExempt,
            @JsonProperty("exemption_reason") String exemptionReason,
            @Schema(description = "Competencies the lesson's tasks give evidence for")
            @JsonProperty("assessed_competencies") List<Competency> assessedCompetencies,
            @Schema(description = "Planned competencies no task in the lesson assesses yet")
            @JsonProperty("not_assessed_yet") List<Competency> notAssessedYet,
            @Schema(description = "Competencies the lesson's tasks assess that the lesson does not plan")
            @JsonProperty("assessed_not_planned") List<Competency> assessedNotPlanned
    ) {
    }

    @Schema(name = "CourseLessonPlanCompetency")
    public record Competency(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("assessed") boolean assessed
    ) {
    }

    @Schema(name = "CourseLessonPlanCompetencyOption")
    public record CompetencyOption(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("outcome_uuids") List<UUID> outcomeUuids
    ) {
    }

    @Schema(name = "CourseLessonPlanOutcome")
    public record Outcome(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("code") String code,
            @JsonProperty("description") String description
    ) {
    }

    /** One lesson's plan, replacing what it had. */
    @Schema(name = "LessonPlanRequest")
    public record Request(
            @Schema(description = "Competencies of the course the lesson teaches")
            @JsonProperty("planned_competency_uuids") List<UUID> plannedCompetencyUuids,
            @Schema(description = "Outcomes taught beyond those the planned competencies serve")
            @JsonProperty("extra_outcome_uuids") List<UUID> extraOutcomeUuids,
            @Size(max = 1000, message = "The rationale must be at most 1000 characters")
            @Schema(description = "Why the lesson plans outcomes beyond its competencies")
            @JsonProperty("outcome_rationale") String outcomeRationale,
            @Schema(description = "The lesson is deliberately not assessed")
            @JsonProperty("assessment_exempt") Boolean assessmentExempt,
            @Size(max = 500, message = "The reason must be at most 500 characters")
            @Schema(description = "Why the lesson is not assessed; required when it is not")
            @JsonProperty("exemption_reason") String exemptionReason
    ) {
    }

    /** Adds competencies to several lessons' plans at once; nothing already planned is removed. */
    @Schema(name = "LessonPlanLinkRequest")
    public record LinkRequest(
            @NotEmpty(message = "Choose at least one lesson") @JsonProperty("lesson_uuids") List<UUID> lessonUuids,
            @NotEmpty(message = "Choose at least one competency") @JsonProperty("competency_uuids") List<UUID> competencyUuids
    ) {
    }
}
