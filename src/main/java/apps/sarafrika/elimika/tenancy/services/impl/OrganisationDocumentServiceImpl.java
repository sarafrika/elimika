package apps.sarafrika.elimika.tenancy.services.impl;

import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.model.DocumentType;
import apps.sarafrika.elimika.shared.repository.DocumentTypeRepository;
import apps.sarafrika.elimika.shared.utils.enums.DocumentStatus;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDocumentDTO;
import apps.sarafrika.elimika.tenancy.entity.Organisation;
import apps.sarafrika.elimika.tenancy.entity.OrganisationDocument;
import apps.sarafrika.elimika.tenancy.factory.OrganisationDocumentFactory;
import apps.sarafrika.elimika.tenancy.repository.OrganisationDocumentRepository;
import apps.sarafrika.elimika.tenancy.repository.OrganisationRepository;
import apps.sarafrika.elimika.tenancy.services.OrganisationDocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganisationDocumentServiceImpl implements OrganisationDocumentService {

    private final OrganisationDocumentRepository organisationDocumentRepository;
    private final OrganisationRepository organisationRepository;
    private final DocumentTypeRepository documentTypeRepository;

    @Override
    @Transactional
    public OrganisationDocumentDTO createOrganisationDocument(OrganisationDocumentDTO organisationDocumentDTO) {
        requireOrganisation(organisationDocumentDTO.organisationUuid());

        OrganisationDocument document = OrganisationDocumentFactory.toEntity(organisationDocumentDTO);
        document.setUploadDate(LocalDateTime.now());
        document.setIsVerified(false);
        document.setStatus(DocumentStatus.PENDING);

        OrganisationDocument saved = organisationDocumentRepository.save(document);
        log.debug("Stored validation document {} for organisation {}", saved.getUuid(), saved.getOrganisationUuid());
        return OrganisationDocumentFactory.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganisationDocumentDTO> getOrganisationDocuments(UUID organisationUuid) {
        return getOrganisationDocuments(organisationUuid, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganisationDocumentDTO> getOrganisationDocuments(UUID organisationUuid, boolean includeSuperseded) {
        requireOrganisation(organisationUuid);

        Map<UUID, String> typeNames = new HashMap<>();
        return organisationDocumentRepository.findByOrganisationUuid(organisationUuid)
                .stream()
                .filter(document -> includeSuperseded || document.getStatus() != DocumentStatus.SUPERSEDED)
                .sorted(Comparator.comparing(OrganisationDocument::getId))
                .map(document -> OrganisationDocumentFactory.toDTO(document, typeNames.computeIfAbsent(
                        document.getDocumentTypeUuid(), this::documentTypeName)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String requireDocumentFile(UUID organisationUuid, UUID documentUuid) {
        return organisationDocumentRepository.findByUuid(documentUuid)
                .filter(document -> organisationUuid.equals(document.getOrganisationUuid()))
                .map(OrganisationDocument::getFilePath)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organisation document with ID " + documentUuid + " not found for organisation " + organisationUuid));
    }

    @Override
    @Transactional(readOnly = true)
    public UUID requireReplaceable(UUID organisationUuid, UUID documentUuid) {
        return requireReplaceableDocument(organisationUuid, documentUuid).getDocumentTypeUuid();
    }

    @Override
    @Transactional
    public OrganisationDocumentDTO replaceOrganisationDocument(UUID organisationUuid, UUID documentUuid,
                                                               OrganisationDocumentDTO replacement) {
        OrganisationDocument flagged = requireReplaceableDocument(organisationUuid, documentUuid);

        OrganisationDocument document = OrganisationDocumentFactory.toEntity(replacement);
        document.setOrganisationUuid(organisationUuid);
        document.setDocumentTypeUuid(flagged.getDocumentTypeUuid());
        document.setUploadDate(LocalDateTime.now());
        document.setIsVerified(false);
        document.setStatus(DocumentStatus.PENDING);
        document.setReplacesDocumentUuid(flagged.getUuid());
        OrganisationDocument saved = organisationDocumentRepository.save(document);

        flagged.setStatus(DocumentStatus.SUPERSEDED);
        organisationDocumentRepository.save(flagged);
        log.info("Organisation {} replaced document {} with {}", organisationUuid, flagged.getUuid(), saved.getUuid());
        return OrganisationDocumentFactory.toDTO(saved, documentTypeName(saved.getDocumentTypeUuid()));
    }

    private OrganisationDocument requireReplaceableDocument(UUID organisationUuid, UUID documentUuid) {
        Organisation organisation = organisationRepository.findByUuidAndDeletedFalse(organisationUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation with ID " + organisationUuid + " not found"));
        OrganisationDocument document = organisationDocumentRepository.findByUuid(documentUuid)
                .filter(found -> organisationUuid.equals(found.getOrganisationUuid()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organisation document with ID " + documentUuid + " not found for organisation " + organisationUuid));
        if (Boolean.TRUE.equals(organisation.getAdminVerified())) {
            throw new IllegalStateException("This organisation is already approved; its documents can no longer be replaced.");
        }
        if (document.getStatus() != DocumentStatus.CHANGES_REQUESTED) {
            throw new IllegalStateException("Only a document the reviewer asked you to change can be replaced; this one is "
                    + (document.getStatus() == null ? "unreviewed" : document.getStatus().name()) + ".");
        }
        return document;
    }

    private String documentTypeName(UUID documentTypeUuid) {
        return documentTypeUuid == null ? null
                : documentTypeRepository.findByUuid(documentTypeUuid).map(DocumentType::getName).orElse(null);
    }

    @Override
    @Transactional
    public void deleteOrganisationDocument(UUID organisationUuid, UUID documentUuid) {
        OrganisationDocument document = organisationDocumentRepository.findByUuid(documentUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organisation document with ID " + documentUuid + " not found"));

        if (!document.getOrganisationUuid().equals(organisationUuid)) {
            throw new ResourceNotFoundException(
                    "Organisation document with ID " + documentUuid + " not found for organisation " + organisationUuid);
        }

        organisationDocumentRepository.delete(document);
    }

    private void requireOrganisation(UUID organisationUuid) {
        if (organisationUuid == null
                || organisationRepository.findByUuidAndDeletedFalse(organisationUuid).isEmpty()) {
            throw new ResourceNotFoundException("Organisation with ID " + organisationUuid + " not found");
        }
    }
}
