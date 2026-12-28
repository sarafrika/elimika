package apps.sarafrika.elimika.course.service.impl;

import apps.sarafrika.elimika.course.dto.CourseEditDiffDTO;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compares two snapshot trees of the same course (live and draft) field by field. A draft holds copies
 * under new uuids, so identifiers are ignored and list items are matched by what a person would call
 * them: code, lesson number, title or name.
 */
final class CourseSnapshotDiff {

    static final int LIMIT = 300;

    private static final Map<String, String> AREAS = new LinkedHashMap<>();

    static {
        AREAS.put("course", "Course");
        AREAS.put("category_uuids", "Categories");
        AREAS.put("learning_outcomes", "Outcomes");
        AREAS.put("competencies", "Competencies");
        AREAS.put("lessons", "Lessons");
        AREAS.put("assessments", "Assessment structure");
        AREAS.put("rubrics", "Rubrics");
        AREAS.put("requirements", "Requirements");
        AREAS.put("training_requirements", "Training requirements");
        AREAS.put("prerequisites", "Prerequisites");
    }

    /** Keys a person would match items by, in order of preference. */
    private static final List<String> IDENTITY = List.of("code", "title", "name", "component_name", "question_text", "text");

    private CourseSnapshotDiff() {
    }

    static List<CourseEditDiffDTO.Change> compare(JsonNode live, JsonNode draft) {
        List<CourseEditDiffDTO.Change> out = new ArrayList<>();
        for (Map.Entry<String, String> area : AREAS.entrySet()) {
            JsonNode a = live.path(area.getKey()), b = draft.path(area.getKey());
            if ("category_uuids".equals(area.getKey())) {
                // Categories are shared, so their uuids are the same on both sides.
                if (!scalars(a).equals(scalars(b))) {
                    add(out, area.getValue(), "", "", String.valueOf(scalars(a).size()) + " categories", String.valueOf(scalars(b).size()) + " categories");
                }
                continue;
            }
            node(out, area.getValue(), "", a, b);
        }
        return out.size() > LIMIT ? new ArrayList<>(out.subList(0, LIMIT)) : out;
    }

    private static void node(List<CourseEditDiffDTO.Change> out, String area, String item, JsonNode a, JsonNode b) {
        if (a.isArray() || b.isArray()) {
            list(out, area, item, a, b);
        } else if (a.isObject() || b.isObject()) {
            object(out, area, item, a, b);
        }
    }

    private static void object(List<CourseEditDiffDTO.Change> out, String area, String item, JsonNode a, JsonNode b) {
        Set<String> keys = new LinkedHashSet<>();
        a.propertyNames().forEach(keys::add);
        b.propertyNames().forEach(keys::add);
        for (String key : keys) {
            if (ignored(key)) {
                continue;
            }
            JsonNode x = a.path(key), y = b.path(key);
            boolean nested = x.isObject() || y.isObject() || objects(x) || objects(y);
            if (nested) {
                node(out, area, join(item, label(key)), x, y);
            } else if (!text(x).equals(text(y))) {
                add(out, area, item, key, text(x), text(y));
            }
        }
    }

    private static void list(List<CourseEditDiffDTO.Change> out, String area, String item, JsonNode a, JsonNode b) {
        if (!objects(a) && !objects(b)) {
            if (!text(a).equals(text(b))) {
                add(out, area, item, "", text(a), text(b));
            }
            return;
        }
        boolean lessons = "Lessons".equals(area) && item.isEmpty();
        Map<String, JsonNode> left = keyed(a, lessons), right = keyed(b, lessons);
        for (Map.Entry<String, JsonNode> entry : left.entrySet()) {
            JsonNode other = right.get(entry.getKey());
            String name = join(item, entry.getKey());
            if (other == null) {
                add(out, area, name, "", "present", "removed");
            } else {
                object(out, area, name, entry.getValue(), other);
            }
        }
        for (String key : right.keySet()) {
            if (!left.containsKey(key)) {
                add(out, area, join(item, key), "", "none", "added");
            }
        }
    }

    /** Each element under the name a person knows it by; a repeated name gets "(2)", "(3)". */
    private static Map<String, JsonNode> keyed(JsonNode array, boolean lessons) {
        Map<String, JsonNode> out = new LinkedHashMap<>();
        if (!array.isArray()) {
            return out;
        }
        int index = 0;
        for (JsonNode element : array) {
            index++;
            String name = identity(element, index, lessons);
            String unique = name;
            for (int n = 2; out.containsKey(unique); n++) {
                unique = name + " (" + n + ")";
            }
            out.put(unique, element);
        }
        return out;
    }

    private static String identity(JsonNode element, int index, boolean lessons) {
        if (lessons && element.hasNonNull("lesson_number")) {
            return "Lesson " + element.get("lesson_number").asString();
        }
        for (String key : IDENTITY) {
            JsonNode value = element.path(key);
            if (value.isValueNode() && !value.isNull() && !value.asString().isBlank()) {
                String text = value.asString();
                return text.length() > 80 ? text.substring(0, 77) + "…" : text;
            }
        }
        return "#" + index;
    }

    private static boolean ignored(String key) {
        return "uuid".equals(key) || key.endsWith("_uuid") || key.endsWith("_uuids") || "id".equals(key)
                || "schema_version".equals(key) || "created_date".equals(key) || "updated_date".equals(key);
    }

    private static boolean objects(JsonNode node) {
        if (!node.isArray()) {
            return false;
        }
        for (JsonNode element : node) {
            if (element.isObject()) {
                return true;
            }
        }
        return false;
    }

    private static List<String> scalars(JsonNode node) {
        List<String> out = new ArrayList<>();
        if (node.isArray()) {
            node.forEach(element -> out.add(element.asString()));
        }
        out.sort(String::compareTo);
        return out;
    }

    private static String text(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return "none";
        }
        if (node.isBoolean()) {
            return node.asBoolean() ? "Yes" : "No";
        }
        if (node.isArray()) {
            List<String> parts = new ArrayList<>();
            node.forEach(element -> parts.add(element.isValueNode() ? element.asString() : "…"));
            return parts.isEmpty() ? "none" : String.join(", ", parts);
        }
        if (node.isObject()) {
            return "updated";
        }
        String text = node.asString();
        return text.isBlank() ? "none" : text;
    }

    private static String label(String key) {
        String words = key.replace('_', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static String join(String item, String next) {
        return item.isEmpty() ? next : item + " › " + next;
    }

    private static void add(List<CourseEditDiffDTO.Change> out, String area, String item, String field, String from, String to) {
        out.add(new CourseEditDiffDTO.Change(area, item, field, from, to));
    }
}
