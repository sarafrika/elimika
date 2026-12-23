package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.internal.EffectiveRubrics;
import apps.sarafrika.elimika.course.internal.OutcomeLinkedRubrics;
import apps.sarafrika.elimika.course.repository.AssessmentRubricRepository;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.shared.utils.GenericSpecificationBuilder;
import apps.sarafrika.elimika.course.dto.CourseAssessmentDTO;
import apps.sarafrika.elimika.course.factory.CourseAssessmentFactory;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import apps.sarafrika.elimika.course.repository.CourseAssessmentLineItemRepository;
import apps.sarafrika.elimika.course.repository.CourseAssessmentRepository;
import apps.sarafrika.elimika.course.service.CourseAssessmentService;
import apps.sarafrika.elimika.course.service.CourseGradeBookService;
import apps.sarafrika.elimika.course.util.enums.CourseAssessmentAggregationStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseAssessmentServiceImpl implements CourseAssessmentService {

    private final CourseAssessmentRepository courseAssessmentRepository;
    private final CourseAssessmentLineItemRepository courseAssessmentLineItemRepository;
    private final GenericSpecificationBuilder<CourseAssessment> specificationBuilder;
    private final CourseGradeBookService courseGradeBookService;
    private final AssessmentRubricRepository assessmentRubricRepository;
    private final OutcomeLinkedRubrics outcomeLinkedRubrics;

    private static final String COURSE_ASSESSMENT_NOT_FOUND_TEMPLATE = "Course assessment with ID %s not found";

    @Override
    public CourseAssessmentDTO createCourseAssessment(UUID courseUuid, CourseAssessmentDTO courseAssessmentDTO) {
        CourseAssessment courseAssessment = CourseAssessmentFactory.toEntity(courseAssessmentDTO);
        courseAssessment.setCourseUuid(courseUuid);
        if (courseAssessment.getAggregationStrategy() == null) {
            courseAssessment.setAggregationStrategy(CourseAssessmentAggregationStrategy.POINTS_SUM);
        }
        validateCourseWeight(courseUuid, null, courseAssessment.getWeightPercentage());
        validateAttendanceConfiguration(courseUuid, null, courseAssessment);
        EffectiveRubrics.requireValid(courseAssessment.getRubricUuids(), assessmentRubricRepository);
        outcomeLinkedRubrics.requireLinked(courseUuid, courseAssessment.getRubricUuids(), List.of());

        // Set defaults
        if (courseAssessment.getIsRequired() == null) {
            courseAssessment.setIsRequired(false);
        }
        if (courseAssessment.getSyncClassAttendance() == null) {
            courseAssessment.setSyncClassAttendance(false);
        }
        if (courseAssessment.getActive() == null) {
            courseAssessment.setActive(Boolean.TRUE);
        }

        CourseAssessment savedCourseAssessment = courseAssessmentRepository.save(courseAssessment);
        return CourseAssessmentFactory.toDTO(savedCourseAssessment);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssessmentDTO getCourseAssessmentByUuid(UUID uuid) {
        return courseAssessmentRepository.findByUuid(uuid)
                .map(CourseAssessmentFactory::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(COURSE_ASSESSMENT_NOT_FOUND_TEMPLATE, uuid)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CourseAssessmentDTO> getAllCourseAssessments(Pageable pageable) {
        specificationBuilder.validateSortProperties(CourseAssessment.class, pageable);
        return courseAssessmentRepository.findAll(pageable).map(CourseAssessmentFactory::toDTO);
    }

    @Override
    public CourseAssessmentDTO updateCourseAssessment(UUID courseUuid, UUID uuid, CourseAssessmentDTO courseAssessmentDTO) {
        CourseAssessment existingCourseAssessment = courseAssessmentRepository.findByUuidAndCourseUuid(uuid, courseUuid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(COURSE_ASSESSMENT_NOT_FOUND_TEMPLATE, uuid)));

        List<UUID> attachedRubricUuids = List.copyOf(existingCourseAssessment.getRubricUuids());
        updateCourseAssessmentFields(existingCourseAssessment, courseAssessmentDTO);
        existingCourseAssessment.setCourseUuid(courseUuid);
        validateCourseWeight(courseUuid, uuid, existingCourseAssessment.getWeightPercentage());
        validateAttendanceConfiguration(courseUuid, uuid, existingCourseAssessment);
        validateAggregationConfiguration(existingCourseAssessment);
        EffectiveRubrics.requireValid(existingCourseAssessment.getRubricUuids(), assessmentRubricRepository);
        outcomeLinkedRubrics.requireLinked(courseUuid, existingCourseAssessment.getRubricUuids(), attachedRubricUuids);

        CourseAssessment updatedCourseAssessment = courseAssessmentRepository.save(existingCourseAssessment);
        courseGradeBookService.recalculateCourseAssessment(courseUuid, uuid);
        return CourseAssessmentFactory.toDTO(updatedCourseAssessment);
    }

    @Override
    public void deleteCourseAssessment(UUID uuid) {
        if (!courseAssessmentRepository.existsByUuid(uuid)) {
            throw new ResourceNotFoundException(
                    String.format(COURSE_ASSESSMENT_NOT_FOUND_TEMPLATE, uuid));
        }
        courseAssessmentRepository.deleteByUuid(uuid);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CourseAssessmentDTO> search(Map<String, String> searchParams, Pageable pageable) {
        specificationBuilder.validateSortProperties(CourseAssessment.class, pageable);
        Specification<CourseAssessment> spec = specificationBuilder.buildSpecification(
                CourseAssessment.class, searchParams);
        return courseAssessmentRepository.findAll(spec, pageable).map(CourseAssessmentFactory::toDTO);
    }

    private void updateCourseAssessmentFields(CourseAssessment existingCourseAssessment, CourseAssessmentDTO dto) {
        if (dto.courseUuid() != null) {
            existingCourseAssessment.setCourseUuid(dto.courseUuid());
        }
        if (dto.assessmentType() != null) {
            existingCourseAssessment.setAssessmentType(dto.assessmentType());
        }
        if (dto.title() != null) {
            existingCourseAssessment.setTitle(dto.title());
        }
        if (dto.description() != null) {
            existingCourseAssessment.setDescription(dto.description());
        }
        if (dto.weightPercentage() != null) {
            existingCourseAssessment.setWeightPercentage(dto.weightPercentage());
        }
        if (dto.aggregationStrategy() != null) {
            existingCourseAssessment.setAggregationStrategy(dto.aggregationStrategy());
        }
        if (dto.requestedRubricUuids() != null) {
            existingCourseAssessment.setRubricUuids(dto.requestedRubricUuids());
        }
        if (dto.syncClassAttendance() != null) {
            existingCourseAssessment.setSyncClassAttendance(dto.syncClassAttendance());
        }
        if (dto.isRequired() != null) {
            existingCourseAssessment.setIsRequired(dto.isRequired());
        }
        if (dto.perLesson() != null) {
            existingCourseAssessment.setPerLesson(dto.perLesson());
        }
        if (dto.passMarkPercentage() != null || dto.mustPass() != null) {
            existingCourseAssessment.setPassMarkPercentage(dto.passMarkPercentage());
        }
        if (dto.mustPass() != null) {
            existingCourseAssessment.setMustPass(dto.mustPass());
        }
        if (dto.allowReassessment() != null) {
            existingCourseAssessment.setAllowReassessment(dto.allowReassessment());
        }
        if (dto.missingWork() != null) {
            existingCourseAssessment.setMissingWork(dto.missingWork());
        }
        if (dto.optionalWork() != null) {
            existingCourseAssessment.setOptionalWork(dto.optionalWork());
        }
        if (dto.canBeExempted() != null) {
            existingCourseAssessment.setCanBeExempted(dto.canBeExempted());
        }
    }


    private void validateCourseWeight(UUID courseUuid, UUID assessmentUuid, BigDecimal assessmentWeight) {
        BigDecimal otherWeightTotal = courseAssessmentRepository.sumWeightPercentageByCourseUuidExcluding(courseUuid, assessmentUuid);
        BigDecimal totalWeight = otherWeightTotal.add(assessmentWeight != null ? assessmentWeight : BigDecimal.ZERO);
        if (totalWeight.compareTo(new BigDecimal("100.00")) > 0) {
            throw new IllegalArgumentException("Course assessment weights cannot exceed 100% for a single course");
        }
    }

    private void validateAggregationConfiguration(CourseAssessment assessment) {
        CourseAssessmentAggregationStrategy strategy = assessment.getAggregationStrategy() != null
                ? assessment.getAggregationStrategy()
                : CourseAssessmentAggregationStrategy.POINTS_SUM;
        if (strategy != CourseAssessmentAggregationStrategy.WEIGHTED_AVERAGE) {
            return;
        }

        boolean hasUnweightedLineItem = courseAssessmentLineItemRepository
                .findByCourseAssessmentUuidOrderByDisplayOrderAscCreatedDateAsc(assessment.getUuid())
                .stream()
                .filter(lineItem -> !Boolean.FALSE.equals(lineItem.getActive()))
                .anyMatch(lineItem -> lineItem.getWeightPercentage() == null || lineItem.getWeightPercentage().compareTo(BigDecimal.ZERO) <= 0);

        if (hasUnweightedLineItem) {
            throw new IllegalArgumentException("Weighted assessment components require all active linked tasks to have positive weights");
        }
    }

    private void validateAttendanceConfiguration(UUID courseUuid, UUID assessmentUuid, CourseAssessment assessment) {
        if (!Boolean.TRUE.equals(assessment.getSyncClassAttendance())) {
            return;
        }

        CourseAssessmentAggregationStrategy strategy = assessment.getAggregationStrategy() != null
                ? assessment.getAggregationStrategy()
                : CourseAssessmentAggregationStrategy.POINTS_SUM;
        if (strategy != CourseAssessmentAggregationStrategy.POINTS_SUM) {
            throw new IllegalArgumentException("Class attendance sync components must use points_sum aggregation");
        }

        boolean duplicateAttendanceSyncComponent = courseAssessmentRepository
                .findByCourseUuidAndSyncClassAttendanceTrueOrderByCreatedDateAsc(courseUuid)
                .stream()
                .anyMatch(existing -> !Objects.equals(existing.getUuid(), assessmentUuid));

        if (duplicateAttendanceSyncComponent) {
            throw new IllegalArgumentException("Only one course assessment component can sync class attendance for a course");
        }
    }
}
