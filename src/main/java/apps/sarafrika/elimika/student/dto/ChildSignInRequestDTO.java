package apps.sarafrika.elimika.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The email and password a guardian sets up for a child so the child can sign in on their own. */
@Schema(name = "ChildSignInRequest",
        description = "Sign-in details a parent or guardian sets up for a child they manage. The child then signs in "
                + "with this email and password.")
public record ChildSignInRequestDTO(

        @Schema(description = "**[REQUIRED]** An email address the parent created for the child. It becomes the "
                + "child's Sarafrika ID and must not belong to another account. Nothing is sent to it.",
                example = "wanjiru.kamau@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 50, message = "Email cannot exceed 50 characters")
        @JsonProperty("email")
        String email,

        @Schema(description = "**[REQUIRED]** The child's password. Keycloak's password policy also applies; a "
                + "password it rejects answers 400.", example = "S3cure-passphrase",
                requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY,
                format = "password")
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        @JsonProperty(value = "password", access = JsonProperty.Access.WRITE_ONLY)
        String password
) {
}
