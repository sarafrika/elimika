package apps.sarafrika.elimika.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The new password a guardian sets for a child whose sign-in they set up. */
@Schema(name = "ChildPasswordResetRequest",
        description = "A new password a parent or guardian sets for a child whose sign-in they set up. The child then "
                + "signs in with it.")
public record ChildPasswordResetRequestDTO(

        @Schema(description = "**[REQUIRED]** The child's new password. Keycloak's password policy also applies; a "
                + "password it rejects answers 400.", example = "N3w-passphrase",
                requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY,
                format = "password")
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        @JsonProperty(value = "password", access = JsonProperty.Access.WRITE_ONLY)
        String password
) {
}
