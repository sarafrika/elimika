package apps.sarafrika.elimika.skills.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A competency a course creator names while building a course. */
@Schema(name = "SkillProposalRequest", description = "Names a skill to add to the taxonomy, or to reuse if it already exists")
public record SkillProposalRequest(
        @Schema(description = "**[REQUIRED]** The competency's name, e.g. Rhythmic Accuracy", example = "Rhythmic Accuracy")
        @NotBlank(message = "name is required")
        @Size(max = 255, message = "name must not exceed 255 characters")
        @JsonProperty("name") String name
) {
}
