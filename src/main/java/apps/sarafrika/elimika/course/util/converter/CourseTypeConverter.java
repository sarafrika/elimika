package apps.sarafrika.elimika.course.util.converter;

import apps.sarafrika.elimika.course.util.enums.CourseType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CourseTypeConverter implements AttributeConverter<CourseType, String> {
    @Override
    public String convertToDatabaseColumn(CourseType attribute) {
        return attribute != null ? attribute.getValue() : null;
    }

    @Override
    public CourseType convertToEntityAttribute(String dbData) {
        return CourseType.fromValue(dbData);
    }
}
