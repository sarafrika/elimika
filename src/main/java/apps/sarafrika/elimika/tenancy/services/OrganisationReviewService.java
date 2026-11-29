package apps.sarafrika.elimika.tenancy.services;

import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewResultDTO;

import java.util.UUID;

/** A platform admin's review of an organisation application and its validation documents. */
public interface OrganisationReviewService {

    /**
     * Records the document decisions and the overall decision in one transaction.
     * <ul>
     *     <li>approve: refused while any current document needs changes; pending documents are approved, the
     *     organisation is verified and its admins' applications approved.</li>
     *     <li>reject: the admins' applications become REJECTED with the reason.</li>
     *     <li>request_changes: at least one document must need changes; the admins' applications become
     *     CHANGES_REQUESTED with the reason, and they replace the flagged documents and resubmit.</li>
     * </ul>
     */
    OrganisationReviewResultDTO review(UUID organisationUuid, OrganisationReviewRequestDTO request);
}
