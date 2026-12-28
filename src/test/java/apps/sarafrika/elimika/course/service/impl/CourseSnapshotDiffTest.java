package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.dto.CourseEditDiffDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Snapshot diff: live against draft, matched by what a person calls things")
class CourseSnapshotDiffTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("ignores the draft's new uuids and reports changed, added and removed items")
    void compare() {
        JsonNode live = tree("""
                {"schema_version": 13,
                 "course": {"uuid": "a", "name": "Intro to Piano", "price": "1500.00"},
                 "category_uuids": ["c1"],
                 "learning_outcomes": [{"uuid": "o1", "code": "CLO-01", "description": "Keep a pulse"}],
                 "competencies": [{"uuid": "k1", "code": "CMP-01", "name": "Pulse", "outcome_uuids": ["o1"], "outcome_codes": ["CLO-01"]}],
                 "lessons": [{"uuid": "l1", "lesson_number": 1, "title": "Notes"}, {"uuid": "l2", "lesson_number": 2, "title": "Rhythm"}],
                 "assessments": [{"uuid": "s1", "title": "Coursework", "weight_percentage": "60.00",
                                  "line_items": [{"uuid": "t1", "title": "Recital", "lesson_number": 2, "weight_percentage": "50.00", "mandatory_pass": false}]}]}
                """);
        JsonNode draft = tree("""
                {"schema_version": 13,
                 "course": {"uuid": "b", "name": "Introduction to Piano", "price": "1500.00"},
                 "category_uuids": ["c1"],
                 "learning_outcomes": [{"uuid": "o9", "code": "CLO-01", "description": "Keep a pulse"}],
                 "competencies": [{"uuid": "k9", "code": "CMP-01", "name": "Pulse", "outcome_uuids": ["o9"], "outcome_codes": ["CLO-01"]}],
                 "lessons": [{"uuid": "l8", "lesson_number": 1, "title": "Notes"}, {"uuid": "l9", "lesson_number": 3, "title": "Scales"}],
                 "assessments": [{"uuid": "s9", "title": "Coursework", "weight_percentage": "70.00",
                                  "line_items": [{"uuid": "t9", "title": "Recital", "lesson_number": 2, "weight_percentage": "50.00", "mandatory_pass": true}]}]}
                """);

        List<CourseEditDiffDTO.Change> changes = CourseSnapshotDiff.compare(live, draft);

        assertThat(changes).extracting(CourseEditDiffDTO.Change::area, CourseEditDiffDTO.Change::item, CourseEditDiffDTO.Change::field,
                        CourseEditDiffDTO.Change::from, CourseEditDiffDTO.Change::to)
                .containsExactly(
                        tuple("Course", "", "name", "Intro to Piano", "Introduction to Piano"),
                        tuple("Lessons", "Lesson 2", "", "present", "removed"),
                        tuple("Lessons", "Lesson 3", "", "none", "added"),
                        tuple("Assessment structure", "Coursework", "weight_percentage", "60.00", "70.00"),
                        tuple("Assessment structure", "Coursework › Line items › Recital", "mandatory_pass", "No", "Yes"));
    }

    @Test
    @DisplayName("an unchanged draft has no differences")
    void unchanged() {
        JsonNode live = tree("{\"course\": {\"uuid\": \"a\", \"name\": \"Piano\"}, \"lessons\": [{\"uuid\": \"l1\", \"lesson_number\": 1, \"title\": \"Notes\"}]}");
        JsonNode draft = tree("{\"course\": {\"uuid\": \"b\", \"name\": \"Piano\"}, \"lessons\": [{\"uuid\": \"l2\", \"lesson_number\": 1, \"title\": \"Notes\"}]}");
        assertThat(CourseSnapshotDiff.compare(live, draft)).isEmpty();
    }

    private JsonNode tree(String json) {
        return mapper.readTree(json);
    }
}
