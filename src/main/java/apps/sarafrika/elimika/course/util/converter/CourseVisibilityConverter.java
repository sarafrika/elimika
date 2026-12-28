package apps.sarafrika.elimika.course.util.converter;

import apps.sarafrika.elimika.course.util.enums.CourseVisibility;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CourseVisibilityConverter implements AttributeConverter<CourseVisibility, String> {
    @Override
    public String convertToDatabaseColumn(CourseVisibility attribute) {
        return attribute != null ? attribute.getValue() : null;
    }

    @Override
    public CourseVisibility convertToEntityAttribute(String dbData) {
        return CourseVisibility.fromValue(dbData);
    }
}
