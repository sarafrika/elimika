package apps.sarafrika.elimika.course.factory;

import java.util.ArrayList;
import apps.sarafrika.elimika.course.util.enums.TaskDeliveryContext;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemCriterionDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemEvidenceDTO;
import apps.sarafrika.elimika.course.dto.CourseAssessmentLineItemDTO;
import apps.sarafrika.elimika.course.model.CourseAssessmentLineItem;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CourseAssessmentLineItemFactory {

    public static CourseAssessmentLineItemDTO toDTO(CourseAssessmentLineItem entity) {
        return toDTO(entity, List.of());
    }

    public static CourseAssessmentLineItemDTO toDTO(CourseAssessmentLineItem entity,
                                                    List<CourseAssessmentLineItemCriterionDTO> criteria) {
        return toDTO(entity, criteria, List.of());
    }

    public static CourseAssessmentLineItemDTO toDTO(CourseAssessmentLineItem entity,
                                                    List<CourseAssessmentLineItemCriterionDTO> criteria,
                                                    List<CourseAssessmentLineItemEvidenceDTO> evidence) {
        if (entity == null) {
            return null;
        }
        return new CourseAssessmentLineItemDTO(
                entity.getUuid(),
                entity.getCourseAssessmentUuid(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getItemType(),
                entity.getAssignmentUuid(),
                entity.getQuizUuid(),
                entity.getRubricUuids().isEmpty() ? null : entity.getRubricUuids().getFirst(),
                entity.getScheduledInstanceUuid(),
                entity.getMaxScore(),
                entity.getWeightPercentage(),
                entity.getDisplayOrder(),
                entity.getActive(),
                entity.getDueAt(),
                entity.getCreatedDate(),
                entity.getCreatedBy(),
                entity.getLastModifiedDate(),
                entity.getLastModifiedBy(),
                entity.getLessonUuid(),
                List.copyOf(entity.getRubricUuids()),
                criteria == null ? List.of() : List.copyOf(criteria),
                evidence == null ? List.of() : List.copyOf(evidence),
                entity.getPassMarkPercentage(),
                entity.getMandatoryPass(),
                entity.getFormative(),
                entity.getRequired(),
                entity.getFinalAssessment(),
                entity.getAllowReassessment(),
                entity.getAcademicOnly(),
                entity.getAcademicOnlyReason(),
                entity.getCumulative(),
                entity.getCumulativeReason(),
                entity.getCumulativeOutcomeUuids() == null ? List.of() : List.copyOf(entity.getCumulativeOutcomeUuids()),
                entity.getDeliveryContext(),
                entity.getExpectedMinutes(),
                entity.getInstructions(),
                entity.getSubmissionType(),
                entity.getResources()
        );
    }

    public static CourseAssessmentLineItem toEntity(CourseAssessmentLineItemDTO dto) {
        if (dto == null) {
            return null;
        }

        CourseAssessmentLineItem entity = new CourseAssessmentLineItem();
        entity.setUuid(dto.uuid());
        entity.setCourseAssessmentUuid(dto.courseAssessmentUuid());
        entity.setTitle(dto.title());
        entity.setDescription(dto.description());
        entity.setItemType(dto.itemType());
        entity.setAssignmentUuid(dto.assignmentUuid());
        entity.setQuizUuid(dto.quizUuid());
        entity.setRubricUuids(dto.requestedRubricUuids());
        entity.setScheduledInstanceUuid(dto.scheduledInstanceUuid());
        entity.setLessonUuid(dto.lessonUuid());
        entity.setMaxScore(dto.maxScore());
        entity.setWeightPercentage(dto.weightPercentage());
        entity.setDisplayOrder(dto.displayOrder());
        entity.setActive(dto.active());
        entity.setDueAt(dto.dueAt());
        entity.setPassMarkPercentage(dto.passMarkPercentage());
        entity.setMandatoryPass(dto.mandatoryPass() == null ? Boolean.FALSE : dto.mandatoryPass());
        entity.setFormative(Boolean.TRUE.equals(dto.formative()));
        entity.setRequired(dto.required() == null || dto.required());
        entity.setFinalAssessment(Boolean.TRUE.equals(dto.finalAssessment()));
        entity.setAllowReassessment(dto.allowReassessment() == null || dto.allowReassessment());
        entity.setAcademicOnly(Boolean.TRUE.equals(dto.academicOnly()));
        entity.setAcademicOnlyReason(dto.academicOnlyReason());
        entity.setCumulative(Boolean.TRUE.equals(dto.cumulative()));
        entity.setCumulativeReason(dto.cumulativeReason());
        entity.setCumulativeOutcomeUuids(dto.cumulativeOutcomeUuids() == null ? new ArrayList<>() : new ArrayList<>(dto.cumulativeOutcomeUuids()));
        entity.setDeliveryContext(dto.deliveryContext() == null ? TaskDeliveryContext.INDEPENDENT : dto.deliveryContext());
        entity.setExpectedMinutes(dto.expectedMinutes());
        entity.setInstructions(dto.instructions());
        entity.setSubmissionType(dto.submissionType());
        entity.setResources(dto.resources());
        entity.setCreatedDate(dto.createdDate());
        entity.setCreatedBy(dto.createdBy());
        entity.setLastModifiedDate(dto.updatedDate());
        entity.setLastModifiedBy(dto.updatedBy());
        return entity;
    }
}
