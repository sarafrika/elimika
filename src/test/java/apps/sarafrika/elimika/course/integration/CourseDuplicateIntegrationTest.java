package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.shared.storage.service.StorageService;
import apps.sarafrika.elimika.testsupport.SharedPostgres;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@code POST /api/v1/courses/{uuid}/duplicate} end to end.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Course duplication (end-to-end)")
class CourseDuplicateIntegrationTest {

    @TempDir
    static Path storageRoot;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> "http://localhost/realms/test");
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> "http://localhost/realms/test/certs");
        registry.add("MAIL_SERVER", () -> "localhost");
        registry.add("MAIL_USERNAME", () -> "test");
        registry.add("MAIL_PASSWORD", () -> "test");
        registry.add("app.keycloak.admin.clientId", () -> "test-admin");
        registry.add("app.keycloak.admin.clientSecret", () -> "test-secret");
        registry.add("encryption.secret-key", () -> "0123456789abcdef0123456789abcdef");
        registry.add("encryption.salt", () -> "0123456789abcdef");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("storage.location", () -> storageRoot.toString());
    }

    private static final String OWNER = "keycloak-duplicate-owner";
    private static final String OTHER_CREATOR = "keycloak-duplicate-other";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private StorageService storageService;
    @Autowired private CourseDraftService courseDraftService;
    @MockitoBean private JwtDecoder jwtDecoder;

    private UUID ownerCreator;

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE course_prerequisites, course_pending_edits, course_version_snapshots, "
                + "course_assessment_line_items, course_assessments, quizzes, lesson_contents, lessons, "
                + "course_requirements, courses, course_creators, user_domain_mapping, users, media_files "
                + "RESTART IDENTITY CASCADE");
        UUID ownerUser = user(OWNER);
        grantDomain(ownerUser, "course_creator");
        ownerCreator = courseCreator(ownerUser);
        UUID otherUser = user(OTHER_CREATOR);
        grantDomain(otherUser, "course_creator");
        courseCreator(otherUser);
    }

    @Test
    @DisplayName("the copy is a new draft with its own authoring tree and its own files")
    void copiesTheAuthoringTree() throws Exception {
        UUID source = course(ownerCreator, "published", true, "Introduction to Piano");
        jdbc.update("UPDATE courses SET course_code = 'PIANO-101' WHERE uuid = ?", source);
        UUID lesson = lesson(source, 1, "published", true);
        lesson(source, 2, "published", false); // removed from the course; must not be copied
        storageService.write("course_materials/" + source + "/notes.pdf", "notes".getBytes(StandardCharsets.UTF_8));
        UUID content = content(lesson, "course_materials/" + source + "/notes.pdf");
        UUID templateQuiz = quiz(lesson, "COURSE_TEMPLATE");
        quiz(lesson, "CLASS_CLONE");
        UUID assessment = assessment(source);
        lineItem(assessment, templateQuiz);
        requirement(source);
        UUID prior = course(ownerCreator, "published", true, "Piano Basics");
        prerequisite(source, prior);

        String response = duplicate(OWNER, source, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Copy of Introduction to Piano"))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andExpect(jsonPath("$.data.admin_approved").value(false))
                .andReturn().getResponse().getContentAsString();
        UUID copy = UUID.fromString(JsonPath.read(response, "$.data.uuid"));

        Map<String, Object> copyRow = jdbc.queryForMap(
                "SELECT course_code, parent_course_uuid, active FROM courses WHERE uuid = ?", copy);
        assertThat(copyRow.get("course_code")).isNull();
        assertThat(copyRow.get("parent_course_uuid")).isNull();
        assertThat(copyRow.get("active")).isEqualTo(false);

        // The removed lesson is left behind; the kept one starts unpublished and unlinked.
        Map<String, Object> copiedLesson = jdbc.queryForMap(
                "SELECT uuid, status, active, source_lesson_uuid FROM lessons WHERE course_uuid = ?", copy);
        assertThat(copiedLesson.get("status")).isEqualTo("draft");
        assertThat(copiedLesson.get("active")).isEqualTo(false);
        assertThat(copiedLesson.get("source_lesson_uuid")).isNull();
        UUID copiedLessonUuid = (UUID) copiedLesson.get("uuid");

        // The copy owns a separate file, so deleting either side leaves the other intact.
        String copiedKey = jdbc.queryForObject(
                "SELECT file_url FROM lesson_contents WHERE lesson_uuid = ?", String.class, copiedLessonUuid);
        assertThat(copiedKey).isNotEqualTo("course_materials/" + source + "/notes.pdf");
        assertThat(storageService.exists(copiedKey)).isTrue();
        assertThat(jdbc.queryForObject("SELECT owner_uuid FROM media_files WHERE file_key = ?", UUID.class, copiedKey))
                .isEqualTo(copiedLessonUuid);

        // Only the course template quiz is copied, and the line item follows it to the copy.
        UUID copiedQuiz = jdbc.queryForObject("SELECT uuid FROM quizzes WHERE lesson_uuid = ?", UUID.class, copiedLessonUuid);
        assertThat(jdbc.queryForObject("SELECT li.quiz_uuid FROM course_assessment_line_items li "
                + "JOIN course_assessments a ON a.uuid = li.course_assessment_uuid WHERE a.course_uuid = ?",
                UUID.class, copy)).isEqualTo(copiedQuiz);
        assertThat(count("course_requirements", copy)).isEqualTo(1);
        assertThat(count("course_prerequisites", copy)).isEqualTo(1);

        // The source is untouched.
        assertThat(count("lessons", source)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT file_url FROM lesson_contents WHERE uuid = ?", String.class, content))
                .isEqualTo("course_materials/" + source + "/notes.pdf");
        assertThat(storageService.exists("course_materials/" + source + "/notes.pdf")).isTrue();
    }

    @Test
    @DisplayName("a name and code can be given; a taken code is refused")
    void nameAndCode() throws Exception {
        UUID source = course(ownerCreator, "draft", false, "Piano");
        jdbc.update("UPDATE courses SET course_code = 'PIANO-101' WHERE uuid = ?", source);

        duplicate(OWNER, source, "{\"name\": \"Piano 2027\", \"course_code\": \"piano-102\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Piano 2027"))
                .andExpect(jsonPath("$.data.course_code").value("PIANO-102"));

        duplicate(OWNER, source, "{\"course_code\": \"PIANO-101\"}").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("only the owner can duplicate, and a shadow draft cannot be duplicated")
    void ownerOnly() throws Exception {
        UUID source = course(ownerCreator, "published", true, "Piano");

        duplicate(OTHER_CREATOR, source, null).andExpect(status().isForbidden());

        UUID shadow = courseDraftService.openDraft(source).getUuid();
        duplicate(OWNER, shadow, null).andExpect(status().isNotFound());
    }

    // ----------------------------------------------------------------- plumbing

    private ResultActions duplicate(String subject, UUID course, String body) throws Exception {
        var request = post("/api/v1/courses/" + course + "/duplicate").with(jwt(subject));
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private long count(String table, UUID course) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE course_uuid = ?", Long.class, course);
    }

    private RequestPostProcessor jwt(String subject) {
        return org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .jwt().jwt(builder -> builder.subject(subject).claim("sub", subject));
    }

    private UUID user(String keycloakId) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, user_no, first_name, last_name, email, keycloak_id, created_by) "
                        + "VALUES (?, ?, 'Test', 'User', ?, ?, 'test')",
                uuid, String.format("%09d", Math.floorMod(uuid.hashCode(), 1_000_000_000)),
                keycloakId + "@t.io", keycloakId);
        return uuid;
    }

    private void grantDomain(UUID userUuid, String domainName) {
        jdbc.update("INSERT INTO user_domain_mapping (user_uuid, domain_uuid) "
                + "VALUES (?, (SELECT uuid FROM user_domain WHERE domain_name = ?))", userUuid, domainName);
    }

    private UUID courseCreator(UUID userUuid) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, created_by) "
                + "VALUES (?, ?, 'Course Creator', 'test')", uuid, userUuid);
        return uuid;
    }

    private UUID course(UUID creator, String status, boolean adminApproved, String name) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO courses (uuid, name, course_creator_uuid, status, active, admin_approved, "
                        + "creator_share_percentage, instructor_share_percentage, created_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 30, 70, 'test')",
                uuid, name, creator, status, "published".equals(status), adminApproved);
        return uuid;
    }

    private UUID lesson(UUID course, int number, String status, boolean active) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO lessons (uuid, course_uuid, lesson_number, title, status, active, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'test')", uuid, course, number, "Lesson " + number, status, active);
        return uuid;
    }

    private UUID content(UUID lesson, String fileKey) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO lesson_contents (uuid, lesson_uuid, content_type_uuid, title, file_url, display_order, "
                + "is_required, created_by) VALUES (?, ?, ?, 'Notes', ?, 1, true, 'test')",
                uuid, lesson, contentType(), fileKey);
        return uuid;
    }

    private UUID contentType() {
        var existing = jdbc.queryForList("SELECT uuid FROM lesson_content_types LIMIT 1", UUID.class);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO lesson_content_types (uuid, name, created_by) VALUES (?, ?, 'test')",
                uuid, "text-" + Long.toHexString(System.nanoTime()));
        return uuid;
    }

    private UUID quiz(UUID lesson, String scope) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO quizzes (uuid, lesson_uuid, title, status, active, scope, created_by) "
                + "VALUES (?, ?, 'Quiz', 'published', true, ?, 'test')", uuid, lesson, scope);
        return uuid;
    }

    private UUID assessment(UUID course) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO course_assessments (uuid, course_uuid, assessment_type, title, weight_percentage, "
                + "is_required, aggregation_strategy, sync_class_attendance, active, created_by) "
                + "VALUES (?, ?, 'QUIZ', 'Quizzes', 100, true, 'weighted_average', false, true, 'test')", uuid, course);
        return uuid;
    }

    private void lineItem(UUID assessment, UUID quiz) {
        jdbc.update("INSERT INTO course_assessment_line_items (uuid, course_assessment_uuid, title, item_type, quiz_uuid, "
                + "weight_percentage, display_order, active, created_by) "
                + "VALUES (?, ?, 'Quiz 1', 'quiz', ?, 100, 1, true, 'test')", UUID.randomUUID(), assessment, quiz);
    }

    private void requirement(UUID course) {
        jdbc.update("INSERT INTO course_requirements (uuid, course_uuid, requirement_type, requirement_text, "
                + "is_mandatory, created_by) VALUES (?, ?, 'student', 'A keyboard', true, 'test')",
                UUID.randomUUID(), course);
    }

    private void prerequisite(UUID course, UUID prior) {
        jdbc.update("INSERT INTO course_prerequisites (uuid, course_uuid, prerequisite_course_uuid, is_mandatory, "
                + "created_by) VALUES (?, ?, ?, true, 'test')", UUID.randomUUID(), course, prior);
    }
}
