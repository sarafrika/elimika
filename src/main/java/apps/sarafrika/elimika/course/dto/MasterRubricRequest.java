package apps.sarafrika.elimika.course.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** A new master rubric for the course, made from the Evaluation step. */
@Schema(name = "MasterRubricRequest", description = "A new master rubric: its title, the competencies it gives evidence for, and its rating scale")
public record MasterRubricRequest(
        @NotBlank(message = "The rubric needs a title")
        @Size(max = 255, message = "The title must be at most 255 characters")
        @JsonProperty("title") String title,
        @Size(max = 2000, message = "The description must be at most 2000 characters")
        @JsonProperty("description") String description,
        @Schema(description = "The course competencies the rubric gives evidence for; at least one, so the rubric belongs to the course.")
        @NotEmpty(message = "Choose at least one competency the rubric gives evidence for")
        @JsonProperty("competency_uuids") List<UUID> competencyUuids,
        @Schema(description = "The rating scale, lowest first. Omitted: Not demonstrated (0), Emerging (1), Developing (2), Proficient (3), Advanced (4), passing from Developing.")
        @Valid
        @JsonProperty("levels") List<Level> levels
) {
    @Schema(name = "MasterRubricLevel")
    public record Level(
            @NotBlank(message = "Each level needs a name")
            @Size(max = 100)
            @JsonProperty("name") String name,
            @JsonProperty("points") BigDecimal points,
            @JsonProperty("is_passing") Boolean passing
    ) {
    }
}
