package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.course.service.AssessmentRubricService;
import apps.sarafrika.elimika.course.service.CourseDraftService;
import apps.sarafrika.elimika.testsupport.SharedPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@code GET/PUT /api/v1/courses/{uuid}/learning-outcomes} end to end: outcomes and competencies as two lists,
 * each competency serving one or more outcomes with the rubrics that evidence it, and the rule it feeds: an
 * assessment component or line item may newly attach only rubrics of the course's master rubric, the rubrics
 * linked by one of its competencies.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Course learning outcomes (end-to-end)")
class CourseLearningOutcomeIntegrationTest {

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
    }

    private static final String OWNER = "keycloak-outcome-owner";
    private static final String OTHER_CREATOR = "keycloak-outcome-other";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CourseDraftService courseDraftService;
    @Autowired private AssessmentRubricService assessmentRubricService;
    @MockitoBean private JwtDecoder jwtDecoder;

    private UUID ownerCreator;
    private static final String TECHNIQUE = "Piano technique";
    private static final String MUSICIANSHIP = "Musicianship";

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE course_learning_outcome_competencies, course_learning_outcomes, "
                + "course_assessment_line_items, course_assessments, course_pending_edits, course_version_snapshots, "
                + "courses, assessment_rubrics, course_creators, user_domain_mapping, users RESTART IDENTITY CASCADE");
        UUID ownerUser = user(OWNER);
        grantDomain(ownerUser, "course_creator");
        ownerCreator = courseCreator(ownerUser);
        grantDomain(user(OTHER_CREATOR), "course_creator");
    }

    @Test
    @DisplayName("the owner replaces both lists; they read back with codes, a competency serving two outcomes, and objectives rewritten")
    void ownerReplacesAndReads() throws Exception {
        UUID course = course("draft", false);
        UUID scales = rubric("Scales");
        UUID recital = rubric("Recital");

        putOutcomes(OWNER, course, body(
                outcomes(outcome("Play scales & arpeggios", "practical_skill"), outcome("Read <simple> notation", null)),
                competencies(competency("  Piano   technique ", new int[]{0}, scales, recital),
                        competency(MUSICIANSHIP, new int[]{0, 1}, recital))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcomes.length()").value(2))
                .andExpect(jsonPath("$.data.competencies.length()").value(2));

        mockMvc.perform(get(url(course)).with(jwt(OWNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcomes[0].code").value("CLO-01"))
                .andExpect(jsonPath("$.data.outcomes[0].description").value("Play scales & arpeggios"))
                .andExpect(jsonPath("$.data.outcomes[0].learning_domain").value("practical_skill"))
                .andExpect(jsonPath("$.data.outcomes[0].display_order").value(1))
                .andExpect(jsonPath("$.data.outcomes[0].competency_uuids.length()").value(2))
                .andExpect(jsonPath("$.data.outcomes[1].code").value("CLO-02"))
                .andExpect(jsonPath("$.data.outcomes[1].competency_uuids.length()").value(1))
                .andExpect(jsonPath("$.data.competencies[0].code").value("CMP-01"))
                .andExpect(jsonPath("$.data.competencies[0].name").value("Piano technique"))
                .andExpect(jsonPath("$.data.competencies[0].display_order").value(1))
                .andExpect(jsonPath("$.data.competencies[0].outcome_uuids.length()").value(1))
                .andExpect(jsonPath("$.data.competencies[0].rubric_uuids[1]").value(recital.toString()))
                .andExpect(jsonPath("$.data.competencies[0].rubrics[0].title").value("Scales"))
                .andExpect(jsonPath("$.data.competencies[1].code").value("CMP-02"))
                .andExpect(jsonPath("$.data.competencies[1].name").value("Musicianship"))
                .andExpect(jsonPath("$.data.competencies[1].outcome_uuids.length()").value(2))
                .andExpect(jsonPath("$.data.competencies[1].rubrics[0].title").value("Recital"));

        assertThat(objectives(course))
                .isEqualTo("<ul><li>Play scales &amp; arpeggios</li><li>Read &lt;simple&gt; notation</li></ul>");

        // A kept uuid keeps its row and code; a competency without a uuid whose name the course already has (any
        // case) reuses that row; a new row never takes a code the course has used. An empty pair of lists clears
        // everything, including the objectives.
        String first = jdbc.queryForObject("SELECT uuid FROM course_learning_outcomes WHERE course_uuid = ? "
                + "AND display_order = 1", String.class, course);
        String firstCompetency = jdbc.queryForObject("SELECT uuid FROM course_learning_outcome_competencies "
                + "WHERE course_uuid = ? AND display_order = 1", String.class, course);
        putOutcomes(OWNER, course, "{\"outcomes\": [{\"uuid\": \"" + first + "\", \"description\": \"Play scales\"}], "
                + "\"competencies\": [{\"name\": \"musicianship\", \"outcome_indexes\": [0]}, {\"uuid\": \"" + firstCompetency
                + "\", \"name\": \"" + TECHNIQUE + "\", \"outcome_indexes\": [0], " + rubricsField(scales) + "}, "
                + "{\"name\": \"Sight-reading\", \"outcome_indexes\": [0]}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcomes[0].uuid").value(first))
                .andExpect(jsonPath("$.data.outcomes[0].code").value("CLO-01"))
                .andExpect(jsonPath("$.data.competencies[0].name").value("musicianship"))
                .andExpect(jsonPath("$.data.competencies[0].code").value("CMP-02"))
                .andExpect(jsonPath("$.data.competencies[1].uuid").value(firstCompetency))
                .andExpect(jsonPath("$.data.competencies[1].code").value("CMP-01"))
                .andExpect(jsonPath("$.data.competencies[1].rubric_uuids.length()").value(1))
                .andExpect(jsonPath("$.data.competencies[2].code").value("CMP-03"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM course_learning_outcome_competencies", Long.class))
                .isEqualTo(3);

        putOutcomes(OWNER, course, "{\"outcomes\": [], \"competencies\": []}").andExpect(status().isOk());
        assertThat(count(course)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM course_learning_outcome_competencies", Long.class))
                .isZero();
        assertThat(objectives(course)).isNull();
    }

    @Test
    @DisplayName("competencies need distinct names, outcomes within the list and known, distinct rubrics; writes are owner-only")
    void validation() throws Exception {
        UUID course = course("draft", false);
        UUID scales = rubric("Scales");

        putOutcomes(OWNER, course, "{\"outcomes\": [{\"description\": \"No competency\"}]}")
                .andExpect(status().isBadRequest());
        putOutcomes(OWNER, course, body(outcomes(outcome("Blank name", null)), competencies(competency("   ", new int[]{0}))))
                .andExpect(status().isBadRequest());
        putOutcomes(OWNER, course, body(outcomes(outcome("Same name twice", null)),
                competencies(competency(TECHNIQUE, new int[]{0}), competency("piano TECHNIQUE", new int[]{0}))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("once")));
        putOutcomes(OWNER, course, body(outcomes(outcome("No outcome", null)), competencies(competency(TECHNIQUE, new int[]{}))))
                .andExpect(status().isBadRequest());
        putOutcomes(OWNER, course, body(outcomes(outcome("Outcome out of range", null)), competencies(competency(TECHNIQUE, new int[]{1}))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("position")));
        putOutcomes(OWNER, course, body(outcomes(outcome("Unknown rubric", null)),
                competencies(competency(TECHNIQUE, new int[]{0}, UUID.randomUUID()))))
                .andExpect(status().isNotFound());
        putOutcomes(OWNER, course, body(outcomes(outcome("Rubric twice", null)),
                competencies(competency(TECHNIQUE, new int[]{0}, scales, scales))))
                .andExpect(status().isBadRequest());
        putOutcomes(OTHER_CREATOR, course, body(outcomes(outcome("Not mine", null)), competencies(competency(TECHNIQUE, new int[]{0}))))
                .andExpect(status().isForbidden());
        assertThat(count(course)).isZero();

        // An outcome may be saved before it has a competency (the preview reports it), and one competency may serve
        // two outcomes with the same rubric under two competencies.
        putOutcomes(OWNER, course, body(outcomes(outcome("Play", null), outcome("Perform", null), outcome("Later", null)),
                competencies(competency(TECHNIQUE, new int[]{0, 1}, scales), competency(MUSICIANSHIP, new int[]{1}, scales))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcomes[2].competency_uuids.length()").value(0));
        assertThat(count(course)).isEqualTo(3);
    }

    @Test
    @DisplayName("a component attaches only rubrics of the master rubric; its existing rubrics stay valid")
    void componentRubricsComeFromOutcomes() throws Exception {
        UUID course = course("draft", false);
        UUID scales = rubric("Scales");
        UUID recital = rubric("Recital");
        putOutcomes(OWNER, course, body(outcomes(outcome("Play scales", null)),
                competencies(competency(TECHNIQUE, new int[]{0}, scales)))).andExpect(status().isOk());

        createComponent(course, recital)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("not linked")));
        createComponent(course, scales).andExpect(status().isCreated());

        // Set up before the rule: the unlinked rubric stays while the component is edited around it.
        UUID legacy = UUID.randomUUID();
        jdbc.update("INSERT INTO course_assessments (uuid, course_uuid, assessment_type, title, weight_percentage, "
                + "rubric_uuids, created_by) VALUES (?, ?, 'PRACTICAL', 'Legacy', 10, ARRAY[?]::uuid[], 'test')",
                legacy, course, recital);
        updateComponent(course, legacy, "\"description\": \"Renamed\"").andExpect(status().isOk());
        updateComponent(course, legacy, rubricsField(recital, scales)).andExpect(status().isOk());
        UUID other = rubric("Sight-reading");
        updateComponent(course, legacy, rubricsField(recital, other)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("a line item may repeat its component's rubrics but not attach one outside the master rubric")
    void lineItemRubricsComeFromOutcomes() throws Exception {
        UUID course = course("draft", false);
        UUID scales = rubric("Scales");
        UUID recital = rubric("Recital");
        UUID component = UUID.randomUUID();
        jdbc.update("INSERT INTO course_assessments (uuid, course_uuid, assessment_type, title, weight_percentage, "
                + "rubric_uuids, created_by) VALUES (?, ?, 'PRACTICAL', 'Practical', 10, ARRAY[?]::uuid[], 'test')",
                component, course, scales);

        createLineItem(course, component, scales).andExpect(status().isCreated());
        createLineItem(course, component, recital).andExpect(status().isBadRequest());

        // Linking the rubric under a second competency is enough.
        putOutcomes(OWNER, course, body(outcomes(outcome("Perform", null)),
                competencies(competency(TECHNIQUE, new int[]{0}), competency(MUSICIANSHIP, new int[]{0}, recital))))
                .andExpect(status().isOk());
        createLineItem(course, component, recital).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("on a live approved course the outcomes wait on the draft, go live on promotion and are snapshotted")
    void liveCourseRoutesThroughTheDraft() throws Exception {
        UUID live = course("published", true);
        UUID scales = rubric("Scales");

        putOutcomes(OWNER, live, body(outcomes(outcome("Play scales", "practical_skill")),
                competencies(competency(TECHNIQUE, new int[]{0}, scales), competency(MUSICIANSHIP, new int[]{0}))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.course_uuid").value(not(live.toString())));
        assertThat(count(live)).isZero();

        // Line items are written on the live course while the outcome is still on the draft.
        UUID component = UUID.randomUUID();
        jdbc.update("INSERT INTO course_assessments (uuid, course_uuid, assessment_type, title, weight_percentage, "
                + "created_by) VALUES (?, ?, 'PRACTICAL', 'Practical', 10, 'test')", component, live);
        createLineItem(live, component, scales).andExpect(status().isCreated());

        UUID pendingEdit = jdbc.queryForObject(
                "SELECT uuid FROM course_pending_edits WHERE course_uuid = ? AND status = 'pending'", UUID.class, live);
        courseDraftService.promote(live, pendingEdit);

        assertThat(count(live)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM course_learning_outcome_competencies WHERE course_uuid = ?",
                Long.class, live)).isEqualTo(2);
        // The promoted competencies serve the promoted outcome, not the draft's.
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM course_learning_outcome_competencies k "
                + "JOIN course_learning_outcomes o ON o.uuid = k.outcome_uuids[1] WHERE k.course_uuid = ? AND o.course_uuid = ?",
                Long.class, live, live)).isEqualTo(2);
        assertThat(objectives(live)).isEqualTo("<ul><li>Play scales</li></ul>");
        assertThat(jdbc.queryForObject("SELECT snapshot ->> 'schema_version' FROM course_version_snapshots "
                + "WHERE course_uuid = ?", String.class, live)).isEqualTo("13");
        assertThat(jdbc.queryForObject("SELECT snapshot -> 'learning_outcomes' -> 0 ->> 'code' "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live)).isEqualTo("CLO-01");
        assertThat(jdbc.queryForObject("SELECT snapshot -> 'competencies' -> 0 ->> 'name' "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live)).isEqualTo(TECHNIQUE);
        assertThat(jdbc.queryForObject("SELECT snapshot -> 'competencies' -> 0 -> 'outcome_codes' ->> 0 "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live)).isEqualTo("CLO-01");
        assertThat(jdbc.queryForObject("SELECT snapshot -> 'competencies' -> 0 -> 'rubric_uuids' ->> 0 "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live)).isEqualTo(scales.toString());
        assertThat(jdbc.queryForObject("SELECT snapshot -> 'rubrics' -> 0 ->> 'uuid' "
                + "FROM course_version_snapshots WHERE course_uuid = ?", String.class, live)).isEqualTo(scales.toString());

        // The next edit names the live rows; the new draft's copies keep their codes instead of being replaced.
        UUID liveOutcome = jdbc.queryForObject("SELECT uuid FROM course_learning_outcomes WHERE course_uuid = ?", UUID.class, live);
        putOutcomes(OWNER, live, body(outcomes("{\"uuid\": \"" + liveOutcome + "\", \"description\": \"Play scales evenly\", \"learning_domain\": \"practical_skill\"}"),
                competencies(competency(TECHNIQUE, new int[]{0}, scales), competency(MUSICIANSHIP, new int[]{0}))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcomes.length()").value(1))
                .andExpect(jsonPath("$.data.outcomes[0].code").value("CLO-01"))
                .andExpect(jsonPath("$.data.outcomes[0].description").value("Play scales evenly"));
    }

    @Test
    @DisplayName("a rubric linked by a competency cannot be deleted")
    void linkedRubricCannotBeDeleted() throws Exception {
        UUID course = course("draft", false);
        UUID scales = rubric("Scales");
        putOutcomes(OWNER, course, body(outcomes(outcome("Play scales", null)),
                competencies(competency(TECHNIQUE, new int[]{0}, scales)))).andExpect(status().isOk());

        assertThatThrownBy(() -> assessmentRubricService.deleteAssessmentRubric(scales))
                .isInstanceOf(IllegalStateException.class);
    }

    // ----------------------------------------------------------------- plumbing

    private ResultActions putOutcomes(String subject, UUID course, String body) throws Exception {
        return mockMvc.perform(put(url(course)).with(jwt(subject)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions createComponent(UUID course, UUID... rubrics) throws Exception {
        String json = "{\"course_uuid\": \"" + course + "\", \"assessment_type\": \"PRACTICAL\", \"title\": \"Practical\", "
                + "\"weight_percentage\": 10, " + rubricsField(rubrics) + "}";
        return mockMvc.perform(post("/api/v1/courses/" + course + "/assessments").with(jwt(OWNER))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions updateComponent(UUID course, UUID component, String fields) throws Exception {
        String json = "{\"course_uuid\": \"" + course + "\", \"assessment_type\": \"PRACTICAL\", \"title\": \"Legacy\", "
                + "\"weight_percentage\": 10, " + fields + "}";
        return mockMvc.perform(put("/api/v1/courses/" + course + "/assessments/" + component).with(jwt(OWNER))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions createLineItem(UUID course, UUID component, UUID... rubrics) throws Exception {
        String json = "{\"title\": \"Item " + UUID.randomUUID().toString().substring(0, 6) + "\", \"item_type\": \"MANUAL\", "
                + "\"max_score\": 10, \"display_order\": 1, " + rubricsField(rubrics) + "}";
        return mockMvc.perform(post("/api/v1/courses/" + course + "/assessments/" + component + "/line-items")
                .with(jwt(OWNER)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String rubricsField(UUID... rubrics) {
        return "\"rubric_uuids\": [" + Arrays.stream(rubrics).map(r -> "\"" + r + "\"").collect(Collectors.joining(","))
                + "]";
    }

    private static String competency(String name, int[] outcomes, UUID... rubrics) {
        return "{\"name\": \"" + name + "\", \"outcome_indexes\": [" + Arrays.stream(outcomes).mapToObj(String::valueOf)
                .collect(Collectors.joining(",")) + "], " + rubricsField(rubrics) + "}";
    }

    private static String outcome(String description, String domain) {
        return "{\"description\": \"" + description.replace("\"", "\\\"") + "\""
                + (domain == null ? "" : ", \"learning_domain\": \"" + domain + "\"") + "}";
    }

    private static String outcomes(String... outcomes) {
        return "\"outcomes\": [" + String.join(",", outcomes) + "]";
    }

    private static String competencies(String... competencies) {
        return "\"competencies\": [" + String.join(",", competencies) + "]";
    }

    private static String body(String outcomes, String competencies) {
        return "{" + outcomes + ", " + competencies + "}";
    }

    private long count(UUID course) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM course_learning_outcomes WHERE course_uuid = ?", Long.class, course);
    }

    private String objectives(UUID course) {
        return jdbc.queryForObject("SELECT objectives FROM courses WHERE uuid = ?", String.class, course);
    }

    private static String url(UUID course) {
        return "/api/v1/courses/" + course + "/learning-outcomes";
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

    private UUID course(String status, boolean adminApproved) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO courses (uuid, name, course_creator_uuid, status, active, admin_approved, "
                        + "creator_share_percentage, instructor_share_percentage, created_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 30, 70, 'test')",
                uuid, "Course " + uuid.toString().substring(0, 8), ownerCreator, status, "published".equals(status),
                adminApproved);
        return uuid;
    }

    private UUID rubric(String title) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO assessment_rubrics (uuid, title, rubric_type, course_creator_uuid, is_public, "
                + "is_active, status, created_by) VALUES (?, ?, 'Assignment', ?, false, true, 'published', 'test')",
                uuid, title, ownerCreator);
        return uuid;
    }
}
