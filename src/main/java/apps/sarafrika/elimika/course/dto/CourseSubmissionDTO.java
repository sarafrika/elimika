package apps.sarafrika.elimika.course.dto;

import apps.sarafrika.elimika.course.util.enums.ModerationAction;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Where a course stands in moderation review, what still blocks submitting it, and the review trail. */
@Schema(name = "CourseSubmission", description = "A course's review state, readiness to submit, the moderator's latest remarks and the review history")
public record CourseSubmissionDTO(
        @JsonProperty("course_uuid") UUID courseUuid,
        @Schema(description = "draft, in_review, changes_requested, rejected, published, or published_with_pending_edit")
        @JsonProperty("state") String state,
        @Schema(description = "Who acts next, in a sentence")
        @JsonProperty("next") String next,
        @Schema(description = "No blocking check fails and no required detail is missing")
        @JsonProperty("ready") boolean ready,
        @Schema(description = "Ready, and in a state that can be submitted")
        @JsonProperty("can_submit") boolean canSubmit,
        @JsonProperty("valid_steps") int validSteps,
        @JsonProperty("total_steps") int totalSteps,
        @JsonProperty("steps") List<CourseAssessmentPreviewDTO.Step> steps,
        @Schema(description = "Errors that block submitting, each with the builder step that fixes it")
        @JsonProperty("blocking") List<CourseAssessmentPreviewDTO.Issue> blocking,
        @Schema(description = "Warnings: advice that does not block")
        @JsonProperty("warnings") List<CourseAssessmentPreviewDTO.Issue> warnings,
        @Schema(description = "Content notes: suggestions only")
        @JsonProperty("notes") List<CourseAssessmentPreviewDTO.Issue> notes,
        @Schema(description = "Course details still missing before it can be submitted")
        @JsonProperty("missing_details") List<String> missingDetails,
        @Schema(description = "The moderator's remarks when the course stands with changes requested or rejected")
        @JsonProperty("reviewer_remarks") String reviewerRemarks,
        @Schema(description = "The review trail, newest first")
        @JsonProperty("history") List<Entry> history
) {
    @Schema(name = "CourseSubmissionEntry")
    public record Entry(
            @JsonProperty("action") ModerationAction action,
            @JsonProperty("reason") String reason,
            @JsonProperty("actor_uuid") UUID actorUuid,
            @JsonProperty("actor_name") String actorName,
            @JsonProperty("at") LocalDateTime at
    ) {
    }
}
