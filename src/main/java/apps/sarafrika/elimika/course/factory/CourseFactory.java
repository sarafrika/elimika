package apps.sarafrika.elimika.course.factory;

import apps.sarafrika.elimika.course.dto.CourseDTO;
import apps.sarafrika.elimika.course.dto.CourseTrainingRequirementDTO;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.model.CourseCategoryMapping;
import apps.sarafrika.elimika.course.util.enums.CoursePrerequisiteType;
import apps.sarafrika.elimika.shared.storage.util.FileUrlResolver;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CourseFactory {

    /**
     * Convert Course entity to CourseDTO with category information
     */
    public static CourseDTO toDTO(Course course) {
        if (course == null) {
            return null;
        }

        List<String> categoryNames = extractCategoryNames(course);
        return toDTO(course, categoryNames.isEmpty() ? null : categoryNames, null);
    }

    /**
     * Convert Course entity to CourseDTO with provided category names
     * This method is useful when category names are fetched separately
     */
    public static CourseDTO toDTO(Course course, List<String> categoryNames) {
        return toDTO(course, categoryNames, null);
    }

    public static CourseDTO toDTO(Course course,
                                  List<String> categoryNames,
                                  List<CourseTrainingRequirementDTO> trainingRequirements) {
        if (course == null) {
            return null;
        }
        return toDTO(course, extractCategoryUuids(course), categoryNames, trainingRequirements);
    }

    /** Like the others, but with category uuids loaded in a page batch so the lazy mappings stay untouched. */
    public static CourseDTO toDTO(Course course,
                                  Set<UUID> categoryUuids,
                                  List<String> categoryNames,
                                  List<CourseTrainingRequirementDTO> trainingRequirements) {
        if (course == null) {
            return null;
        }

        return new CourseDTO(
                course.getUuid(),
                course.getName(),
                course.getCourseCode(),
                course.getCourseCreatorUuid(),
                categoryUuids == null || categoryUuids.isEmpty() ? null : categoryUuids,
                course.getDifficultyUuid(),
                course.getDescription(),
                course.getObjectives(),
                course.getPrerequisites(),
                course.getPrerequisiteType(),
                course.getDurationHours(),
                course.getDurationMinutes(),
                course.getPassMark(),
                course.getClassLimit(),
                course.getPrice(),
                course.getMinimumTrainingFee(),
                course.getCreatorSharePercentage(),
                course.getInstructorSharePercentage(),
                course.getRevenueShareNotes(),
                course.getAgeLowerLimit(),
                course.getAgeUpperLimit(),
                FileUrlResolver.publicUrl(course.getThumbnailUrl()),
                FileUrlResolver.publicUrl(course.getIntroVideoUrl()),
                FileUrlResolver.publicUrl(course.getBannerUrl()),
                course.getCourseType(),
                course.getTargetAudience(),
                course.getInstructorRequirements(),
                course.getCertification(),
                course.getGoverningBody(),
                course.getVisibility(),
                course.getLicensingTerms(),
                course.getStatus(),
                course.getActive(),
                course.getAdminApproved(),
                trainingRequirements,
                categoryNames,
                course.getCreatedDate(),
                course.getCreatedBy(),
                course.getLastModifiedDate(),
                course.getLastModifiedBy(),
                null,
                null,
                null
        );
    }

    /**
     * Convert CourseDTO to Course entity
     * Note: This doesn't handle category mappings - those need to be managed separately
     */
    public static Course toEntity(CourseDTO dto) {
        if (dto == null) {
            return null;
        }
        Course course = new Course();
        course.setUuid(dto.uuid());
        course.setName(dto.name());
        course.setCourseCreatorUuid(dto.courseCreatorUuid());
        course.setDifficultyUuid(dto.difficultyUuid());
        course.setDescription(dto.description());
        course.setObjectives(dto.objectives());
        course.setPrerequisites(dto.prerequisites());
        course.setPrerequisiteType(dto.prerequisiteType() == null ? CoursePrerequisiteType.NONE : dto.prerequisiteType());
        course.setCourseCode(normalizeCode(dto.courseCode()));
        course.setPassMark(dto.passMark());
        // Creators no longer give a duration; the columns stay for legacy rows and default to zero.
        course.setDurationHours(dto.durationHours() == null ? 0 : dto.durationHours());
        course.setDurationMinutes(dto.durationMinutes() == null ? 0 : dto.durationMinutes());
        course.setClassLimit(dto.classLimit());
        course.setPrice(dto.price());
        course.setMinimumTrainingFee(dto.minimumTrainingFee());
        course.setCreatorSharePercentage(dto.creatorSharePercentage());
        course.setInstructorSharePercentage(dto.instructorSharePercentage());
        course.setRevenueShareNotes(dto.revenueShareNotes());
        course.setThumbnailUrl(FileUrlResolver.toStorableValue(dto.thumbnailUrl()));
        course.setIntroVideoUrl(FileUrlResolver.toStorableValue(dto.introVideoUrl()));
        course.setBannerUrl(FileUrlResolver.toStorableValue(dto.bannerUrl()));
        course.setCourseType(dto.courseType());
        course.setTargetAudience(blankToNull(dto.targetAudience()));
        course.setInstructorRequirements(blankToNull(dto.instructorRequirements()));
        course.setCertification(blankToNull(dto.certification()));
        course.setGoverningBody(blankToNull(dto.governingBody()));
        course.setVisibility(dto.visibility());
        course.setLicensingTerms(blankToNull(dto.licensingTerms()));
        course.setStatus(dto.status());
        course.setActive(dto.active());
        course.setAdminApproved(dto.adminApproved());
        course.setCreatedDate(dto.createdDate());
        course.setCreatedBy(dto.createdBy());
        course.setLastModifiedDate(dto.updatedDate());
        course.setLastModifiedBy(dto.updatedBy());
        course.setAgeUpperLimit(dto.ageUpperLimit());
        course.setAgeLowerLimit(dto.ageLowerLimit());

        // Initialize empty category mappings set
        course.setCategoryMappings(new HashSet<>());

        return course;
    }

    /**
     * Create a minimal CourseDTO for listing purposes
     */
    public static CourseDTO toListDTO(Course course, List<String> categoryNames) {
        if (course == null) {
            return null;
        }

        return toDTO(course, categoryNames, null);
    }

    private static Set<UUID> extractCategoryUuids(Course course) {
        return course.getCategoryMappings() != null ?
                course.getCategoryMappings().stream()
                        .map(CourseCategoryMapping::getCategoryUuid)
                        .collect(Collectors.toSet()) : new HashSet<>();
    }

    private static List<String> extractCategoryNames(Course course) {
        return course.getCategoryMappings() != null ?
                course.getCategoryMappings().stream()
                        .map(CourseCategoryMapping::getCategory)
                        .filter(category -> category != null)
                        .map(apps.sarafrika.elimika.course.model.Category::getName)
                        .sorted()
                        .collect(Collectors.toList()) : List.of();
    }

    /** Course codes are stored trimmed and upper case so uniqueness ignores case. */
    public static String normalizeCode(String code) {
        return code == null || code.isBlank() ? null : code.trim().toUpperCase(java.util.Locale.ROOT);
    }

    /** A blank descriptive field is stored as absent. */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
