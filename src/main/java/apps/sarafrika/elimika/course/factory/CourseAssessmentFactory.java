package apps.sarafrika.elimika.course.factory;

import apps.sarafrika.elimika.course.util.enums.OptionalWorkRule;
import apps.sarafrika.elimika.course.util.enums.MissingWorkRule;
import apps.sarafrika.elimika.course.dto.CourseAssessmentDTO;
import apps.sarafrika.elimika.course.model.CourseAssessment;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CourseAssessmentFactory {

    // Convert CourseAssessment entity to CourseAssessmentDTO
    public static CourseAssessmentDTO toDTO(CourseAssessment courseAssessment) {
        if (courseAssessment == null) {
            return null;
        }
        return new CourseAssessmentDTO(
                courseAssessment.getUuid(),
                courseAssessment.getCourseUuid(),
                courseAssessment.getAssessmentType(),
                courseAssessment.getTitle(),
                courseAssessment.getDescription(),
                courseAssessment.getWeightPercentage(),
                courseAssessment.getAggregationStrategy(),
                courseAssessment.getRubricUuids().isEmpty() ? null : courseAssessment.getRubricUuids().getFirst(),
                courseAssessment.getSyncClassAttendance(),
                courseAssessment.getIsRequired(),
                courseAssessment.getCreatedDate(),
                courseAssessment.getCreatedBy(),
                courseAssessment.getLastModifiedDate(),
                courseAssessment.getLastModifiedBy(),
                courseAssessment.getPerLesson(),
                List.copyOf(courseAssessment.getRubricUuids()),
                courseAssessment.getPassMarkPercentage(),
                courseAssessment.getMustPass(),
                courseAssessment.getAllowReassessment(),
                courseAssessment.getMissingWork(),
                courseAssessment.getOptionalWork(),
                courseAssessment.getCanBeExempted()
        );
    }

    // Convert CourseAssessmentDTO to CourseAssessment entity
    public static CourseAssessment toEntity(CourseAssessmentDTO dto) {
        if (dto == null) {
            return null;
        }
        CourseAssessment courseAssessment = new CourseAssessment();
        courseAssessment.setUuid(dto.uuid());
        courseAssessment.setCourseUuid(dto.courseUuid());
        courseAssessment.setAssessmentType(dto.assessmentType());
        courseAssessment.setTitle(dto.title());
        courseAssessment.setDescription(dto.description());
        courseAssessment.setWeightPercentage(dto.weightPercentage());
        courseAssessment.setAggregationStrategy(dto.aggregationStrategy());
        courseAssessment.setRubricUuids(dto.requestedRubricUuids());
        courseAssessment.setSyncClassAttendance(dto.syncClassAttendance());
        courseAssessment.setIsRequired(dto.isRequired());
        courseAssessment.setPerLesson(dto.perLesson() == null ? Boolean.FALSE : dto.perLesson());
        courseAssessment.setPassMarkPercentage(dto.passMarkPercentage());
        courseAssessment.setMustPass(Boolean.TRUE.equals(dto.mustPass()));
        courseAssessment.setAllowReassessment(dto.allowReassessment() == null || dto.allowReassessment());
        courseAssessment.setMissingWork(dto.missingWork() == null ? MissingWorkRule.INHERIT : dto.missingWork());
        courseAssessment.setOptionalWork(dto.optionalWork() == null ? OptionalWorkRule.INHERIT : dto.optionalWork());
        courseAssessment.setCanBeExempted(dto.canBeExempted() == null || dto.canBeExempted());
        courseAssessment.setCreatedDate(dto.createdDate());
        courseAssessment.setCreatedBy(dto.createdBy());
        courseAssessment.setLastModifiedDate(dto.updatedDate());
        courseAssessment.setLastModifiedBy(dto.updatedBy());
        return courseAssessment;
    }
}
