package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.internal.RubricVersions;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.utils.GenericSpecificationBuilder;
import apps.sarafrika.elimika.course.dto.AssessmentRubricDTO;
import apps.sarafrika.elimika.course.factory.AssessmentRubricFactory;
import apps.sarafrika.elimika.course.internal.search.CatalogueSearchRouter;
import apps.sarafrika.elimika.course.internal.search.CatalogueSearchScopes;
import apps.sarafrika.elimika.course.internal.search.RubricSearchSource;
import apps.sarafrika.elimika.course.model.AssessmentRubric;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.course.service.AssessmentRubricService;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.shared.security.DomainSecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AssessmentRubricServiceImpl implements AssessmentRubricService {

    private final AssessmentRubricRepository assessmentRubricRepository;
    private final GenericSpecificationBuilder<AssessmentRubric> specificationBuilder;
    private final DomainSecurityService domainSecurityService;
    private final CatalogueSearchRouter catalogueSearchRouter;
    private final RubricVersions rubricVersions;

    /** How rubric list params map onto the {@code rubrics} index. */
    private static final CatalogueSearchRouter.Route RUBRIC_SEARCH_ROUTE = new CatalogueSearchRouter.Route(
            RubricSearchSource.DEFINITION,
            Map.of("createddate", "created_at", "createdat", "created_at"),
            Set.of("status", "rubric_type"));

    private static final String ASSESSMENT_RUBRIC_NOT_FOUND_TEMPLATE = "Assessment rubric with ID %s not found";

    @Override
    public AssessmentRubricDTO createAssessmentRubric(AssessmentRubricDTO assessmentRubricDTO) {
        AssessmentRubric assessmentRubric = AssessmentRubricFactory.toEntity(assessmentRubricDTO);

        // Set defaults based on AssessmentRubricDTO business logic
        if (assessmentRubric.getStatus() == null) {
            assessmentRubric.setStatus(ContentStatus.DRAFT);
        }
        if (assessmentRubric.getIsActive() == null) {
            assessmentRubric.setIsActive(false);
        }
        if (assessmentRubric.getIsPublic() == null) {
            assessmentRubric.setIsPublic(false);
        }
        if (assessmentRubric.getTotalWeight() == null) {
            assessmentRubric.setTotalWeight(new java.math.BigDecimal("100.00"));
        }
        if (assessmentRubric.getWeightUnit() == null) {
            assessmentRubric.setWeightUnit("percentage");
        }
        if (assessmentRubric.getUsesCustomLevels() == null) {
            assessmentRubric.setUsesCustomLevels(true);
        }

        if (assessmentRubric.getVersionNumber() == null) {
            assessmentRubric.setVersionNumber(1);
        }
        AssessmentRubric savedAssessmentRubric = assessmentRubricRepository.save(assessmentRubric);
        if (savedAssessmentRubric.getFamilyUuid() == null) {
            savedAssessmentRubric.setFamilyUuid(savedAssessmentRubric.getUuid());
            savedAssessmentRubric = assessmentRubricRepository.save(savedAssessmentRubric);
        }
        return toDto(savedAssessmentRubric);
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentRubricDTO getAssessmentRubricByUuid(UUID uuid) {
        return assessmentRubricRepository.findByUuid(uuid)
                .map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ASSESSMENT_RUBRIC_NOT_FOUND_TEMPLATE, uuid)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AssessmentRubricDTO> getAllAssessmentRubrics(Pageable pageable) {
        specificationBuilder.validateSortProperties(AssessmentRubric.class, pageable);
        return assessmentRubricRepository.findAll(pageable).map(this::toDto);
    }

    @Override
    public AssessmentRubricDTO updateAssessmentRubric(UUID uuid, AssessmentRubricDTO assessmentRubricDTO) {
        AssessmentRubric existingAssessmentRubric = assessmentRubricRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(ASSESSMENT_RUBRIC_NOT_FOUND_TEMPLATE, uuid)));

        if (changesScoringSetup(existingAssessmentRubric, assessmentRubricDTO)) {
            // Title, description, type and visibility may change at any time; the scoring setup is part of the version.
            rubricVersions.requireEditable(uuid);
        }
        updateAssessmentRubricFields(existingAssessmentRubric, assessmentRubricDTO);

        AssessmentRubric updatedAssessmentRubric = assessmentRubricRepository.save(existingAssessmentRubric);
        return toDto(updatedAssessmentRubric);
    }

    @Override
    public void deleteAssessmentRubric(UUID uuid) {
        if (!assessmentRubricRepository.existsByUuid(uuid)) {
            throw new ResourceNotFoundException(
                    String.format(ASSESSMENT_RUBRIC_NOT_FOUND_TEMPLATE, uuid));
        }
        if (assessmentRubricRepository.isUsedByCourseAssessments(uuid)) {
            throw new IllegalStateException("This rubric is attached to a course assessment or learning outcome; detach it before deleting");
        }
        rubricVersions.requireEditable(uuid);
        assessmentRubricRepository.deleteByUuid(uuid);
    }

    @Override
    public AssessmentRubricDTO createNewVersion(UUID uuid) {
        return toDto(rubricVersions.newVersion(uuid));
    }

    /** The DTO with its version standing: the family's latest when this is not it, and whether it is frozen. */
    private AssessmentRubricDTO toDto(AssessmentRubric rubric) {
        AssessmentRubric latest = rubricVersions.latestOf(rubric);
        return AssessmentRubricFactory.toDTO(rubric).withVersionInfo(
                latest.getUuid().equals(rubric.getUuid()) ? null : latest.getUuid(),
                rubricVersions.isLocked(rubric.getUuid()));
    }

    private static boolean changesScoringSetup(AssessmentRubric existing, AssessmentRubricDTO dto) {
        return (dto.totalWeight() != null && (existing.getTotalWeight() == null || dto.totalWeight().compareTo(existing.getTotalWeight()) != 0))
                || (dto.weightUnit() != null && !dto.weightUnit().equals(existing.getWeightUnit()))
                || (dto.usesCustomLevels() != null && !dto.usesCustomLevels().equals(existing.getUsesCustomLevels()))
                || (dto.maxScore() != null && (existing.getMaxScore() == null || dto.maxScore().compareTo(existing.getMaxScore()) != 0))
                || (dto.minPassingScore() != null && (existing.getMinPassingScore() == null || dto.minPassingScore().compareTo(existing.getMinPassingScore()) != 0));
    }

    /** Superseded versions stay out of listings unless asked for with {@code include_superseded=true}. */
    private static Specification<AssessmentRubric> latestOnly(Map<String, String> searchParams) {
        if (searchParams != null && "true".equalsIgnoreCase(searchParams.get("include_superseded"))) {
            return null;
        }
        return (root, query, cb) -> cb.isNull(root.get("supersededByUuid"));
    }

    private static Map<String, String> withoutVersionFlag(Map<String, String> searchParams) {
        if (searchParams == null || !searchParams.containsKey("include_superseded")) {
            return searchParams;
        }
        Map<String, String> copy = new java.util.HashMap<>(searchParams);
        copy.remove("include_superseded");
        return copy;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AssessmentRubricDTO> search(Map<String, String> searchParams, Pageable pageable) {
        specificationBuilder.validateSortProperties(AssessmentRubric.class, pageable);
        Specification<AssessmentRubric> spec = specificationBuilder.buildSpecification(
                AssessmentRubric.class, CatalogueSearchRouter.withoutQuery(withoutVersionFlag(searchParams)));
        Specification<AssessmentRubric> latest = latestOnly(searchParams);
        if (latest != null) {
            spec = spec == null ? latest : spec.and(latest);
        }
        return assessmentRubricRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AssessmentRubricDTO> searchForCaller(Map<String, String> searchParams, Pageable pageable) {
        boolean platformAdmin = domainSecurityService.isPlatformAdmin();
        String q = CatalogueSearchRouter.queryText(searchParams);
        if (q != null) {
            UUID courseCreatorUuid = platformAdmin ? null : domainSecurityService.getCurrentCourseCreatorUuid();
            return catalogueSearchRouter.search(RUBRIC_SEARCH_ROUTE, q,
                    searchParams, pageable,
                    () -> CatalogueSearchScopes.rubrics(platformAdmin, courseCreatorUuid),
                    uuids -> hydrate(uuids, platformAdmin ? latestOnly(searchParams)
                            : latestOnly(searchParams) == null ? visibleTo(courseCreatorUuid) : visibleTo(courseCreatorUuid).and(latestOnly(searchParams))),
                    AssessmentRubricDTO::uuid);
        }
        if (platformAdmin) {
            return search(searchParams, pageable);
        }
        specificationBuilder.validateSortProperties(AssessmentRubric.class, pageable);
        Specification<AssessmentRubric> spec = specificationBuilder.buildSpecification(
                AssessmentRubric.class, CatalogueSearchRouter.withoutQuery(withoutVersionFlag(searchParams)));
        Specification<AssessmentRubric> visible = visibleToCaller();
        spec = spec == null ? visible : spec.and(visible);
        Specification<AssessmentRubric> latest = latestOnly(searchParams);
        if (latest != null) {
            spec = spec.and(latest);
        }
        return assessmentRubricRepository.findAll(spec, pageable).map(this::toDto);
    }

    /**
     * The rubrics the caller authored as a course creator. Rubrics are private to their author: no
     * creator sees or reuses another's, whatever {@code is_public} says.
     */
    private Specification<AssessmentRubric> visibleToCaller() {
        return visibleTo(domainSecurityService.getCurrentCourseCreatorUuid());
    }

    private static Specification<AssessmentRubric> visibleTo(UUID courseCreatorUuid) {
        return (root, query, cb) -> courseCreatorUuid == null
                ? cb.disjunction()
                : cb.equal(root.get("courseCreatorUuid"), courseCreatorUuid);
    }

    private static Specification<AssessmentRubric> publicAndActive() {
        return (root, query, cb) -> cb.and(cb.isTrue(root.get("isPublic")), cb.isTrue(root.get("isActive")));
    }

    /**
     * Loads the search hits in one batch query that re-applies the caller's SQL visibility, so a hit
     * from a document that has not caught up with the database yet is never shown.
     */
    private List<AssessmentRubricDTO> hydrate(List<UUID> uuids, Specification<AssessmentRubric> visible) {
        Specification<AssessmentRubric> byUuid = (root, query, cb) -> root.get("uuid").in(uuids);
        return assessmentRubricRepository.findAll(visible == null ? byUuid : byUuid.and(visible)).stream()
                .map(this::toDto)
                .toList();
    }

    private void updateAssessmentRubricFields(AssessmentRubric existingAssessmentRubric, AssessmentRubricDTO dto) {
        if (dto.title() != null) {
            existingAssessmentRubric.setTitle(dto.title());
        }
        if (dto.description() != null) {
            existingAssessmentRubric.setDescription(dto.description());
        }
        if (dto.rubricType() != null) {
            existingAssessmentRubric.setRubricType(dto.rubricType());
        }
        if (dto.courseCreatorUuid() != null) {
            existingAssessmentRubric.setCourseCreatorUuid(dto.courseCreatorUuid());
        }
        if (dto.isPublic() != null) {
            existingAssessmentRubric.setIsPublic(dto.isPublic());
        }
        if (dto.status() != null) {
            existingAssessmentRubric.setStatus(dto.status());
        }
        if (dto.active() != null) {
            existingAssessmentRubric.setIsActive(dto.active());
        }
        if (dto.totalWeight() != null) {
            existingAssessmentRubric.setTotalWeight(dto.totalWeight());
        }
        if (dto.weightUnit() != null) {
            existingAssessmentRubric.setWeightUnit(dto.weightUnit());
        }
        if (dto.usesCustomLevels() != null) {
            existingAssessmentRubric.setUsesCustomLevels(dto.usesCustomLevels());
        }
        if (dto.maxScore() != null) {
            existingAssessmentRubric.setMaxScore(dto.maxScore());
        }
        if (dto.minPassingScore() != null) {
            existingAssessmentRubric.setMinPassingScore(dto.minPassingScore());
        }
    }

    @Override
    public Page<AssessmentRubricDTO> getPublicRubrics(Pageable pageable) {
        return assessmentRubricRepository.findByIsPublicTrueAndIsActiveTrueOrderByCreatedDateDesc(pageable)
                .map(this::toDto);
    }

    /**
     * Public, active rubrics. Free text goes only to the {@code rubrics} index; the type is an exact,
     * case-insensitive match on {@code rubric_type} - through the index with text, in SQL without.
     */
    @Override
    public Page<AssessmentRubricDTO> searchPublicRubrics(String searchTerm, String rubricType, Pageable pageable) {
        String type = StringUtils.hasText(rubricType) ? rubricType.trim() : null;
        if (StringUtils.hasText(searchTerm)) {
            Map<String, String> params = type == null ? Map.of() : Map.of("rubric_type", type);
            return catalogueSearchRouter.search(RUBRIC_SEARCH_ROUTE, searchTerm, params, pageable,
                    CatalogueSearchScopes::publicRubrics,
                    uuids -> hydrate(uuids, publicAndActive()),
                    AssessmentRubricDTO::uuid);
        }
        if (type != null) {
            return assessmentRubricRepository.findPublicActiveByRubricType(type.toLowerCase(Locale.ROOT), pageable)
                    .map(this::toDto);
        }
        return getPublicRubrics(pageable);
    }

    @Override
    public Page<AssessmentRubricDTO> getCourseCreatorRubrics(UUID courseCreatorUuid, boolean includePrivate, Pageable pageable) {
        // Private rubrics belong to their author: anyone else asking for them gets the public ones.
        boolean mayIncludePrivate = includePrivate
                && (domainSecurityService.isPlatformAdmin()
                        || domainSecurityService.isCourseCreatorWithUuid(courseCreatorUuid));
        return assessmentRubricRepository.findCourseCreatorShareableRubrics(courseCreatorUuid, mayIncludePrivate, pageable)
                .map(this::toDto);
    }

    @Override
    public Page<AssessmentRubricDTO> getGeneralRubrics(Pageable pageable) {
        // All rubrics are now general-use and can be associated with multiple courses
        return getPublicRubrics(pageable);
    }

    @Override
    public Page<AssessmentRubricDTO> getPopularRubrics(Pageable pageable) {
        return assessmentRubricRepository.findPopularPublicRubrics(pageable)
                .map(this::toDto);
    }

    @Override
    public Page<AssessmentRubricDTO> getRubricsByStatus(ContentStatus status, Pageable pageable) {
        Page<AssessmentRubric> rubrics = domainSecurityService.isPlatformAdmin()
                ? assessmentRubricRepository.findByStatusAndIsActiveTrueOrderByCreatedDateDesc(status, pageable)
                : assessmentRubricRepository.findByStatusAndIsPublicTrueAndIsActiveTrueOrderByCreatedDateDesc(status, pageable);
        return rubrics.map(this::toDto);
    }

    @Override
    public Map<String, Long> getRubricStatistics() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("totalPublicRubrics", assessmentRubricRepository.countByIsPublicTrueAndIsActiveTrue());
        stats.put("totalRubrics", assessmentRubricRepository.count());
        // Add more statistics as needed
        return stats;
    }

    @Override
    public Map<String, Long> getCourseCreatorRubricStatistics(UUID courseCreatorUuid) {
        Map<String, Long> stats = new HashMap<>();
        stats.put("totalRubrics", assessmentRubricRepository.countByCourseCreatorUuidAndIsActiveTrue(courseCreatorUuid));
        // Add more course creator-specific statistics as needed
        return stats;
    }
}
