package apps.sarafrika.elimika.tenancy.services.impl;

import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.security.DomainSecurityService;
import apps.sarafrika.elimika.shared.utils.enums.DocumentStatus;
import apps.sarafrika.elimika.shared.utils.enums.DomainApprovalStatus;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewResultDTO;
import apps.sarafrika.elimika.tenancy.entity.Organisation;
import apps.sarafrika.elimika.tenancy.entity.OrganisationDocument;
import apps.sarafrika.elimika.tenancy.factory.OrganisationFactory;
import apps.sarafrika.elimika.tenancy.repository.OrganisationDocumentRepository;
import apps.sarafrika.elimika.tenancy.repository.OrganisationRepository;
import apps.sarafrika.elimika.tenancy.services.DomainApprovalService;
import apps.sarafrika.elimika.tenancy.services.OrganisationDocumentService;
import apps.sarafrika.elimika.tenancy.services.OrganisationReviewService;
import apps.sarafrika.elimika.tenancy.services.OrganisationService;
import apps.sarafrika.elimika.tenancy.util.enums.ReviewDecision;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganisationReviewServiceImpl implements OrganisationReviewService {

    private final OrganisationRepository organisationRepository;
    private final OrganisationDocumentRepository documentRepository;
    private final OrganisationService organisationService;
    private final OrganisationDocumentService organisationDocumentService;
    private final DomainApprovalService domainApprovalService;
    private final DomainSecurityService domainSecurityService;

    @Override
    @Transactional
    public OrganisationReviewResultDTO review(UUID organisationUuid, OrganisationReviewRequestDTO request) {
        domainSecurityService.enforceNotSelfApprovingOrganisation(organisationUuid);
        Organisation organisation = organisationRepository.findByUuidAndDeletedFalse(organisationUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation with ID " + organisationUuid + " not found"));
        ReviewDecision decision = request.decision();
        String reason = trimToNull(request.reason());
        if (decision != ReviewDecision.APPROVE) {
            if (reason == null) {
                throw new IllegalArgumentException("A reason is required to " + decision.getValue().replace('_', ' ') + ".");
            }
            if (Boolean.TRUE.equals(organisation.getAdminVerified())) {
                throw new IllegalStateException("This organisation is already approved. Revoke its verification with "
                        + "POST /api/v1/admin/organisations/{uuid}/moderate?action=revoke instead.");
            }
        }

        UUID reviewer = domainSecurityService.getCurrentUserUuid();
        LocalDateTime now = LocalDateTime.now();
        Map<UUID, OrganisationDocument> current = currentDocuments(organisationUuid);
        applyDocumentDecisions(request.documents(), current, reviewer, now);

        boolean changesNeeded = current.values().stream()
                .anyMatch(document -> document.getStatus() == DocumentStatus.CHANGES_REQUESTED);
        OrganisationDTO result;
        switch (decision) {
            case APPROVE -> {
                if (changesNeeded) {
                    throw new IllegalStateException("Documents still need changes. Approve them, reject them, or "
                            + "request changes instead of approving the organisation.");
                }
                current.values().stream()
                        .filter(document -> document.getStatus() == null || document.getStatus() == DocumentStatus.PENDING)
                        .forEach(document -> mark(document, DocumentStatus.APPROVED, document.getVerificationNotes(), reviewer, now));
                documentRepository.saveAll(current.values());
                result = organisationService.verifyOrganisation(organisationUuid, reason);
            }
            case REJECT -> {
                documentRepository.saveAll(current.values());
                domainApprovalService.decideOrganisationAdmins(organisationUuid, DomainApprovalStatus.REJECTED, reason, reviewer);
                result = OrganisationFactory.toDTO(organisation);
            }
            case REQUEST_CHANGES -> {
                if (!changesNeeded) {
                    throw new IllegalArgumentException("Mark at least one document request_changes, with a note, to "
                            + "request changes.");
                }
                documentRepository.saveAll(current.values());
                domainApprovalService.decideOrganisationAdmins(organisationUuid, DomainApprovalStatus.CHANGES_REQUESTED,
                        reason, reviewer);
                result = OrganisationFactory.toDTO(organisation);
            }
            default -> throw new IllegalArgumentException("Unsupported decision: " + decision);
        }
        log.info("Organisation {} reviewed by {}: {}", organisationUuid, reviewer, decision.getValue());
        return new OrganisationReviewResultDTO(decision, result,
                organisationDocumentService.getOrganisationDocuments(organisationUuid, false));
    }

    /** The organisation's documents that have not been replaced, by uuid. */
    private Map<UUID, OrganisationDocument> currentDocuments(UUID organisationUuid) {
        Map<UUID, OrganisationDocument> current = new LinkedHashMap<>();
        documentRepository.findByOrganisationUuid(organisationUuid).stream()
                .filter(document -> document.getStatus() != DocumentStatus.SUPERSEDED)
                .forEach(document -> current.put(document.getUuid(), document));
        return current;
    }

    private void applyDocumentDecisions(List<OrganisationReviewRequestDTO.DocumentReview> reviews,
                                        Map<UUID, OrganisationDocument> current, UUID reviewer, LocalDateTime now) {
        if (reviews == null) {
            return;
        }
        Set<UUID> seen = new HashSet<>();
        for (OrganisationReviewRequestDTO.DocumentReview review : reviews) {
            if (!seen.add(review.documentUuid())) {
                throw new IllegalArgumentException("Document " + review.documentUuid() + " is listed more than once.");
            }
            OrganisationDocument document = current.get(review.documentUuid());
            if (document == null) {
                throw new IllegalArgumentException("Document " + review.documentUuid()
                        + " is not a current document of this organisation.");
            }
            String note = trimToNull(review.note());
            DocumentStatus status = switch (review.decision()) {
                case APPROVE -> DocumentStatus.APPROVED;
                case REJECT -> DocumentStatus.REJECTED;
                case REQUEST_CHANGES -> {
                    if (note == null) {
                        throw new IllegalArgumentException("Say what to change on document " + review.documentUuid() + ".");
                    }
                    yield DocumentStatus.CHANGES_REQUESTED;
                }
            };
            mark(document, status, note, reviewer, now);
        }
    }

    private static void mark(OrganisationDocument document, DocumentStatus status, String note, UUID reviewer,
                             LocalDateTime now) {
        document.setStatus(status);
        document.setIsVerified(status == DocumentStatus.APPROVED);
        document.setVerificationNotes(note);
        document.setVerifiedBy(reviewer == null ? null : reviewer.toString());
        document.setVerifiedAt(now);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
