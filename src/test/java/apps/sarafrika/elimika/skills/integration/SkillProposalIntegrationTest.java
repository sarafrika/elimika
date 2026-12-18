package apps.sarafrika.elimika.skills.integration;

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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** {@code POST /api/v1/skills}: a course creator names a competency; it is reused when it already exists. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Naming a competency adds it to the taxonomy once (end-to-end)")
class SkillProposalIntegrationTest {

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

    private static final String CREATOR = "keycloak-skill-creator";
    private static final String STUDENT = "keycloak-skill-student";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private JwtDecoder jwtDecoder;

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE skills, user_domain_mapping, users RESTART IDENTITY CASCADE");
        grantDomain(user(CREATOR), "course_creator");
        grantDomain(user(STUDENT), "student");
    }

    @Test
    @DisplayName("a new name is added active; the same name, an alias or a different spelling reuses it; students may not")
    void proposeAndReuse() throws Exception {
        propose(CREATOR, "  Rhythmic   Accuracy ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Rhythmic Accuracy"))
                .andExpect(jsonPath("$.data.slug").value("rhythmic-accuracy"))
                .andExpect(jsonPath("$.data.active").value(true));
        String uuid = jdbc.queryForObject("SELECT uuid FROM skills WHERE slug = 'rhythmic-accuracy'", String.class);
        jdbc.update("UPDATE skills SET aliases = ARRAY['rhythm accuracy'] WHERE slug = 'rhythmic-accuracy'");

        propose(CREATOR, "rhythmic accuracy").andExpect(status().isOk()).andExpect(jsonPath("$.data.uuid").value(uuid));
        propose(CREATOR, "Rhythm Accuracy").andExpect(status().isOk()).andExpect(jsonPath("$.data.uuid").value(uuid));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM skills", Long.class)).isEqualTo(1);

        propose(CREATOR, "   ").andExpect(status().isBadRequest());
        propose(STUDENT, "Pulse Control").andExpect(status().isForbidden());

        jdbc.update("UPDATE skills SET active = false WHERE uuid = CAST(? AS uuid)", uuid);
        propose(CREATOR, "Rhythmic Accuracy").andExpect(status().isConflict());
    }

    private ResultActions propose(String subject, String name) throws Exception {
        return mockMvc.perform(post("/api/v1/skills").with(jwt(subject)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"" + name + "\"}"));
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
}
