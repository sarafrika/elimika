package apps.sarafrika.elimika.course.factory;

import apps.sarafrika.elimika.course.dto.CourseDTO;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.util.enums.CourseType;
import apps.sarafrika.elimika.course.util.enums.CourseVisibility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Course details fields from the studio")
class CourseFactoryStudioDetailsTest {

    @Test
    @DisplayName("the fields round-trip between entity and DTO, and blank text is stored as absent")
    void roundTrip() {
        Course course = new Course();
        course.setName("Piano");
        course.setCourseType(CourseType.PROFESSIONAL_DEVELOPMENT);
        course.setTargetAudience("Teachers");
        course.setVisibility(CourseVisibility.UNLISTED);
        course.setGoverningBody("KNEC");
        CourseDTO dto = CourseFactory.toDTO(course);
        assertThat(dto.courseType()).isEqualTo(CourseType.PROFESSIONAL_DEVELOPMENT);
        assertThat(dto.visibility()).isEqualTo(CourseVisibility.UNLISTED);
        assertThat(dto.targetAudience()).isEqualTo("Teachers");
        assertThat(dto.governingBody()).isEqualTo("KNEC");

        Course back = CourseFactory.toEntity(dto);
        assertThat(back.getCourseType()).isEqualTo(CourseType.PROFESSIONAL_DEVELOPMENT);
        assertThat(back.getVisibility()).isEqualTo(CourseVisibility.UNLISTED);

        assertThat(CourseFactory.blankToNull("   ")).isNull();
        assertThat(CourseFactory.blankToNull(" ABRSM ")).isEqualTo("ABRSM");
    }

    @Test
    @DisplayName("the wire values are the enum names, and the studio's labels are accepted too")
    void wireValues() {
        JsonMapper mapper = new JsonMapper();
        assertThat(mapper.writeValueAsString(CourseType.SHORT_COURSE)).isEqualTo("\"SHORT_COURSE\"");
        assertThat(CourseType.fromValue("Short course")).isEqualTo(CourseType.SHORT_COURSE);
        assertThat(CourseType.fromValue("professional-development")).isEqualTo(CourseType.PROFESSIONAL_DEVELOPMENT);
        assertThat(CourseVisibility.fromValue("public")).isEqualTo(CourseVisibility.PUBLIC);
        assertThat(CourseVisibility.fromValue("")).isNull();
        assertThatThrownBy(() -> CourseVisibility.fromValue("secret")).isInstanceOf(IllegalArgumentException.class);
    }
}
