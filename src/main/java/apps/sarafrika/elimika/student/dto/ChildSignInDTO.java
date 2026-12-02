package apps.sarafrika.elimika.student.dto;

import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService.SignInStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "ChildSignIn", description = "A child's sign-in: whether they can sign in yet, and with which email.")
public record ChildSignInDTO(
        @Schema(description = "The child's learner profile")
        @JsonProperty("student_uuid") UUID studentUuid,

        @Schema(description = "`PENDING_EMAIL_CONFIRMATION` until the child follows the link emailed to them, then "
                + "`ACTIVE`. `NONE` when no sign-in is set up.", example = "PENDING_EMAIL_CONFIRMATION")
        @JsonProperty("status") SignInStatus status,

        @Schema(description = "The email the child signs in with, lower-cased; null when no sign-in is set up",
                example = "wanjiru.kamau@example.com", nullable = true)
        @JsonProperty("email") String email
) {
}
