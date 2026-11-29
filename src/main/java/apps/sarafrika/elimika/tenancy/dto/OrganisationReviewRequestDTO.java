package apps.sarafrika.elimika.tenancy.dto;

import apps.sarafrika.elimika.tenancy.util.enums.ReviewDecision;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

@Schema(name = "OrganisationReviewRequest",
        description = "A platform admin's decision on an organisation application, with a decision per document.")
public record OrganisationReviewRequestDTO(

        @Schema(description = "**[REQUIRED]** approve, reject or request_changes.", example = "request_changes",
                allowableValues = {"approve", "reject", "request_changes"})
        @NotNull(message = "decision is required")
        @JsonProperty("decision")
        ReviewDecision decision,

        @Schema(description = "**[REQUIRED for reject and request_changes]** Comment shown to the organisation on its "
                + "awaiting-approval screen and in the email.", example = "Please re-upload a current registration certificate.")
        @Size(max = 2000, message = "reason cannot exceed 2000 characters")
        @JsonProperty("reason")
        String reason,

        @Schema(description = "**[OPTIONAL]** Decisions on individual documents. Documents not listed keep their "
                + "status, except that approving the organisation approves any still pending.")
        @Valid
        @JsonProperty("documents")
        List<DocumentReview> documents
) {

    @Schema(name = "OrganisationDocumentReview", description = "A decision on one current document.")
    public record DocumentReview(

            @Schema(description = "**[REQUIRED]** The document.", format = "uuid")
            @NotNull(message = "document_uuid is required")
            @JsonProperty("document_uuid")
            UUID documentUuid,

            @Schema(description = "**[REQUIRED]** approve, reject or request_changes.", example = "request_changes",
                    allowableValues = {"approve", "reject", "request_changes"})
            @NotNull(message = "document decision is required")
            @JsonProperty("decision")
            ReviewDecision decision,

            @Schema(description = "**[REQUIRED for request_changes]** What to fix; shown next to the document.",
                    example = "The certificate has expired.")
            @Size(max = 1000, message = "note cannot exceed 1000 characters")
            @JsonProperty("note")
            String note
    ) {
    }
}
