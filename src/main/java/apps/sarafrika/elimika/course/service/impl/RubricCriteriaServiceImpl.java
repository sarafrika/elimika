package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.utils.GenericSpecificationBuilder;
import apps.sarafrika.elimika.course.dto.RubricCriteriaDTO;
import apps.sarafrika.elimika.course.internal.RubricVersions;
import apps.sarafrika.elimika.course.dto.CriteriaCreationResponse;
import apps.sarafrika.elimika.course.dto.RubricScoringLevelDTO;
import apps.sarafrika.elimika.course.factory.RubricCriteriaFactory;
import apps.sarafrika.elimika.course.model.RubricCriteria;
import apps.sarafrika.elimika.course.repository.RubricCriteriaRepository;
import apps.sarafrika.elimika.course.service.RubricCriteriaService;
import apps.sarafrika.elimika.course.service.RubricScoringLevelService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RubricCriteriaServiceImpl implements RubricCriteriaService {

    private final RubricCriteriaRepository rubricCriteriaRepository;
    private final GenericSpecificationBuilder<RubricCriteria> specificationBuilder;
    private final RubricScoringLevelService rubricScoringLevelService;
    private final RubricVersions rubricVersions;

    private static final String RUBRIC_CRITERIA_NOT_FOUND_TEMPLATE = "Rubric criteria with ID %s not found";

    @Override
    public RubricCriteriaDTO createRubricCriteria(UUID rubricUuid, RubricCriteriaDTO rubricCriteriaDTO) {
        rubricVersions.requireEditable(rubricUuid);
        RubricCriteria rubricCriteria = RubricCriteriaFactory.toEntity(rubricCriteriaDTO);
        rubricCriteria.setRubricUuid(rubricUuid);

        RubricCriteria savedRubricCriteria = rubricCriteriaRepository.save(rubricCriteria);
        return RubricCriteriaFactory.toDTO(savedRubricCriteria);
    }

    @Override
    @Transactional(readOnly = true)
    public RubricCriteriaDTO getRubricCriteriaByUuid(UUID uuid) {
        return rubricCriteriaRepository.findByUuid(uuid)
                .map(RubricCriteriaFactory::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(RUBRIC_CRITERIA_NOT_FOUND_TEMPLATE, uuid)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RubricCriteriaDTO> getAllRubricCriterias(Pageable pageable) {
        specificationBuilder.validateSortProperties(RubricCriteria.class, pageable);
        return rubricCriteriaRepository.findAll(pageable).map(RubricCriteriaFactory::toDTO);
    }

    @Override
    public RubricCriteriaDTO updateRubricCriteria(UUID rubricUuid, UUID criteriaUuid, RubricCriteriaDTO rubricCriteriaDTO) {
        rubricVersions.requireEditable(rubricUuid);
        RubricCriteria existingRubricCriteria = rubricCriteriaRepository.findByUuidAndRubricUuid(criteriaUuid, rubricUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Rubric criteria with ID %s not found in rubric %s", criteriaUuid, rubricUuid)));

        updateRubricCriteriaFields(existingRubricCriteria, rubricCriteriaDTO);

        RubricCriteria updatedRubricCriteria = rubricCriteriaRepository.save(existingRubricCriteria);
        return RubricCriteriaFactory.toDTO(updatedRubricCriteria);
    }

    @Override
    public void deleteRubricCriteria(UUID rubricUuid, UUID criteriaUuid) {
        rubricVersions.requireEditable(rubricUuid);
        if (!rubricCriteriaRepository.existsByUuidAndRubricUuid(criteriaUuid, rubricUuid)) {
            throw new ResourceNotFoundException(
                    String.format("Rubric criteria with ID %s not found in rubric %s", criteriaUuid, rubricUuid));
        }
        rubricCriteriaRepository.deleteByUuid(criteriaUuid);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RubricCriteriaDTO> search(Map<String, String> searchParams, Pageable pageable) {
        specificationBuilder.validateSortProperties(RubricCriteria.class, pageable);
        Specification<RubricCriteria> spec = specificationBuilder.buildSpecification(
                RubricCriteria.class, searchParams);
        return rubricCriteriaRepository.findAll(spec, pageable).map(RubricCriteriaFactory::toDTO);
    }

    private void updateRubricCriteriaFields(RubricCriteria existingRubricCriteria, RubricCriteriaDTO dto) {
        // rubric_uuid is not settable: a criterion stays in the rubric it was created in, so an
        // update cannot move it into a rubric the caller was never authorised against.
        if (dto.componentName() != null) {
            existingRubricCriteria.setComponentName(dto.componentName());
        }
        if (dto.description() != null) {
            existingRubricCriteria.setDescription(dto.description());
        }
        if (dto.displayOrder() != null) {
            existingRubricCriteria.setDisplayOrder(dto.displayOrder());
        }
        // The studio fields are replaced as sent: a missing value clears them, so a minimum can be removed.
        existingRubricCriteria.setObservableEvidence(dto.observableEvidence() == null || dto.observableEvidence().isBlank()
                ? null : dto.observableEvidence().trim());
        existingRubricCriteria.setWeightPercentage(dto.weightPercentage());
        existingRubricCriteria.setMinimumLevelOrder(dto.minimumLevelOrder());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RubricCriteriaDTO> getAllByRubricUuid(UUID rubricUuid, Pageable pageable) {
        return rubricCriteriaRepository.findAllByRubricUuid(rubricUuid, pageable).map(RubricCriteriaFactory::toDTO);
    }

    @Override
    public CriteriaCreationResponse createRubricCriteriaWithMatrixCheck(UUID rubricUuid, RubricCriteriaDTO rubricCriteriaDTO) {
        rubricVersions.requireEditable(rubricUuid);
        // Create the criteria first
        RubricCriteriaDTO createdCriteria = createRubricCriteria(rubricUuid, rubricCriteriaDTO);
        
        // Check if scoring levels exist to determine if matrix can be auto-generated
        try {
            java.util.List<RubricScoringLevelDTO> scoringLevels = rubricScoringLevelService.getScoringLevelsByRubricUuid(rubricUuid);
            
            if (!scoringLevels.isEmpty()) {
                // Scoring levels exist - matrix can be auto-generated by calling the matrix service separately
                return new CriteriaCreationResponse(
                    createdCriteria,
                    null,
                    true,
                    "Criterion added successfully. Matrix can be auto-generated."
                );
            } else {
                // No scoring levels exist yet
                return new CriteriaCreationResponse(
                    createdCriteria,
                    null,
                    false,
                    "Criterion added successfully. Add scoring levels to generate matrix."
                );
            }
        } catch (Exception e) {
            // If any error occurs, still return the criteria
            return new CriteriaCreationResponse(
                createdCriteria,
                null,
                false,
                "Criterion added successfully: " + e.getMessage()
            );
        }
    }
}