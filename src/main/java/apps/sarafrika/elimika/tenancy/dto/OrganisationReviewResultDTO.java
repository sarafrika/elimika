package apps.sarafrika.elimika.tenancy.dto;

import apps.sarafrika.elimika.tenancy.util.enums.ReviewDecision;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "OrganisationReviewResult", description = "The organisation and its current documents after a review.")
public record OrganisationReviewResultDTO(

        @Schema(description = "The decision recorded")
        @JsonProperty("decision")
        ReviewDecision decision,

        @Schema(description = "The organisation; admin_verified is true only after approve")
        @JsonProperty("organisation")
        OrganisationDTO organisation,

        @Schema(description = "Current documents (replaced ones excluded) with their review status and notes")
        @JsonProperty("documents")
        List<OrganisationDocumentDTO> documents
) {
}
