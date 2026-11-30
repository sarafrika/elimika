package apps.sarafrika.elimika.tenancy.services;

import apps.sarafrika.elimika.tenancy.dto.OrganisationDocumentDTO;

import java.util.List;
import java.util.UUID;

public interface OrganisationDocumentService {

    OrganisationDocumentDTO createOrganisationDocument(OrganisationDocumentDTO organisationDocumentDTO);

    List<OrganisationDocumentDTO> getOrganisationDocuments(UUID organisationUuid);

    /** Oldest first; replaced (SUPERSEDED) documents only when {@code includeSuperseded}. */
    List<OrganisationDocumentDTO> getOrganisationDocuments(UUID organisationUuid, boolean includeSuperseded);

    /**
     * Checks a document may be replaced, before its file is stored: it belongs to the organisation, a reviewer
     * flagged it for changes, and the organisation is not yet approved. Returns its document type.
     */
    UUID requireReplaceable(UUID organisationUuid, UUID documentUuid);

    /** The storage key of one of the organisation's documents, whatever its status; 404 when not its document. */
    String requireDocumentFile(UUID organisationUuid, UUID documentUuid);

    /** Stores {@code replacement} as a new pending document and marks the flagged one SUPERSEDED. */
    OrganisationDocumentDTO replaceOrganisationDocument(UUID organisationUuid, UUID documentUuid,
                                                        OrganisationDocumentDTO replacement);

    void deleteOrganisationDocument(UUID organisationUuid, UUID documentUuid);
}
