package apps.sarafrika.elimika.tenancy.integration;

import apps.sarafrika.elimika.testsupport.SharedPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A platform admin reviews an organisation's documents: request changes, the organisation re-uploads the flagged
 * document, then approve; and reject. Real HTTP, the Flyway schema and local file storage.
 */
// Each class gets its own database; a cached context must not outlive it.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Organisation document review (end-to-end)")
class OrganisationReviewIntegrationTest {

    @TempDir
    static Path storage;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        // The resource server would otherwise try to fetch Keycloak's JWKS at boot.
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> "http://localhost/realms/test");
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> "http://localhost/realms/test/certs");
        // Deployment-supplied placeholders the app declares with no default.
        registry.add("MAIL_SERVER", () -> "localhost");
        registry.add("MAIL_USERNAME", () -> "test");
        registry.add("MAIL_PASSWORD", () -> "test");
        registry.add("app.keycloak.admin.clientId", () -> "test-admin");
        registry.add("app.keycloak.admin.clientSecret", () -> "test-secret");
        registry.add("encryption.secret-key", () -> "0123456789abcdef0123456789abcdef");
        registry.add("encryption.salt", () -> "0123456789abcdef");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("storage.location", () -> storage.toString());
    }

    private static final String REVIEWER = "keycloak-platform-admin";
    private static final String ORG_ADMIN = "keycloak-org-admin";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;

    /** Never invoked: the jwt() post-processor sets the SecurityContext directly. */
    @MockitoBean private JwtDecoder jwtDecoder;

    private UUID organisationUuid;
    private UUID orgAdminUuid;
    private UUID certificate;
    private UUID licence;

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE organisation_documents, user_organisation_domain_mapping, user_domain_mapping, "
                + "organisation, users RESTART IDENTITY CASCADE");
        UUID reviewerUuid = user("100000001", REVIEWER);
        domain(reviewerUuid, "admin", "APPROVED");

        organisationUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO organisation (uuid, name, created_by) VALUES (?, 'Sunrise School', 'test')", organisationUuid);
        orgAdminUuid = user("100000002", ORG_ADMIN);
        jdbc.update("INSERT INTO user_organisation_domain_mapping (user_uuid, organisation_uuid, domain_uuid, created_by) "
                + "VALUES (?, ?, (SELECT uuid FROM user_domain WHERE domain_name = 'admin'), 'test')", orgAdminUuid, organisationUuid);
        domain(orgAdminUuid, "organisation_user", "PENDING");
        jdbc.update("UPDATE user_domain_mapping SET submitted_at = now() WHERE user_uuid = ?", orgAdminUuid);

        certificate = document("CERTIFICATE_OF_REGISTRATION");
        licence = document("LICENCE_OR_ACCREDITATION");
    }

    @Test
    @DisplayName("request changes, re-upload the flagged document, then approve")
    void requestChangesReuploadAndApprove() throws Exception {
        review("""
                {"decision":"request_changes","reason":"Please send a current registration certificate.",
                 "documents":[{"document_uuid":"%s","decision":"request_changes","note":"The certificate has expired."},
                              {"document_uuid":"%s","decision":"approve"}]}""".formatted(certificate, licence))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.decision").value("request_changes"))
                .andExpect(jsonPath("$.data.organisation.admin_verified").value(false))
                .andExpect(jsonPath("$.data.documents[0].status").value("Changes Requested"))
                .andExpect(jsonPath("$.data.documents[0].review_note").value("The certificate has expired."))
                .andExpect(jsonPath("$.data.documents[1].status").value("Approved"));

        // What the awaiting-approval screen reads.
        // account_state stays ACTIVE for an organisation member; the organisation_user application carries the review.
        mockMvc.perform(get("/api/v1/users/me/account-status").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.domain_applications[0].domain").value("organisation_user"))
                .andExpect(jsonPath("$.data.domain_applications[0].status").value("CHANGES_REQUESTED"))
                .andExpect(jsonPath("$.data.domain_applications[0].review_reason")
                        .value("Please send a current registration certificate."));
        mockMvc.perform(get("/api/v1/onboarding/organisation_user").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.status").value("changes_requested"))
                .andExpect(jsonPath("$.data.steps[?(@.key == 'organisation_documents')].missing[*]")
                        .value(hasItem("CERTIFICATE_OF_REGISTRATION")));
        mockMvc.perform(get("/api/v1/organisations/" + organisationUuid + "/documents").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data[0].document_type_name").value("CERTIFICATE_OF_REGISTRATION"))
                .andExpect(jsonPath("$.data[0].status").value("Changes Requested"))
                .andExpect(jsonPath("$.data[0].reviewed_at").isNotEmpty());

        review("{\"decision\":\"approve\"}").andExpect(status().isConflict());
        replace(licence).andExpect(status().isConflict());

        String replacement = replace(certificate)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("Pending Review"))
                .andExpect(jsonPath("$.data.replaces_document_uuid").value(certificate.toString()))
                .andReturn().getResponse().getContentAsString();
        assertThat(replacement).contains("CERTIFICATE_OF_REGISTRATION");
        replace(certificate).andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/organisations/" + organisationUuid + "/documents").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[*].status").value(not(hasItem("Changes Requested"))));
        mockMvc.perform(get("/api/v1/organisations/" + organisationUuid + "/documents").with(as(ORG_ADMIN))
                        .param("include_superseded", "true"))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].status").value("Superseded"));
        mockMvc.perform(get("/api/v1/onboarding/organisation_user").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.steps[?(@.key == 'organisation_documents')].complete").value(hasItem(true)));

        review("{\"decision\":\"approve\",\"reason\":\"All in order.\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.organisation.admin_verified").value(true))
                .andExpect(jsonPath("$.data.documents[*].status").value(not(hasItem("Pending Review"))));
        assertThat(jdbc.queryForObject("SELECT m.status FROM user_domain_mapping m JOIN user_domain d ON d.uuid = m.domain_uuid "
                + "WHERE m.user_uuid = ? AND d.domain_name = 'organisation_user'", String.class, orgAdminUuid)).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("a flagged optional document also has to be replaced before resubmitting")
    void aFlaggedOptionalDocumentBlocksResubmission() throws Exception {
        review("""
                {"decision":"request_changes","reason":"The licence is unreadable.",
                 "documents":[{"document_uuid":"%s","decision":"request_changes","note":"Scan it again."}]}"""
                .formatted(licence))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/onboarding/organisation_user").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.steps[?(@.key == 'organisation_documents')].missing[*]")
                        .value(hasItem("LICENCE_OR_ACCREDITATION")))
                .andExpect(jsonPath("$.data.steps[?(@.key == 'organisation_documents')].complete").value(hasItem(false)));
        mockMvc.perform(post("/api/v1/onboarding/organisation_user/submit").with(as(ORG_ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("reject records the reason on the organisation admins' application")
    void rejectRecordsTheReason() throws Exception {
        review("""
                {"decision":"reject","reason":"We could not verify this organisation.",
                 "documents":[{"document_uuid":"%s","decision":"reject","note":"Not a registration certificate."}]}"""
                .formatted(certificate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.documents[0].status").value("Rejected"));

        mockMvc.perform(get("/api/v1/users/me/account-status").with(as(ORG_ADMIN)))
                .andExpect(jsonPath("$.data.domain_applications[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.data.domain_applications[0].review_reason").value("We could not verify this organisation."));
        assertThat(jdbc.queryForObject("SELECT admin_verified FROM organisation WHERE uuid = ?", Boolean.class, organisationUuid))
                .isNotEqualTo(Boolean.TRUE);
        replace(certificate).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("refuses a missing reason or note, an unknown document, or changes with nothing flagged")
    void refusesIncompleteReviews() throws Exception {
        review("{\"decision\":\"reject\"}").andExpect(status().isBadRequest());
        review("{\"decision\":\"request_changes\",\"reason\":\"Fix it\"}").andExpect(status().isBadRequest());
        review("""
                {"decision":"request_changes","reason":"Fix it",
                 "documents":[{"document_uuid":"%s","decision":"request_changes"}]}""".formatted(certificate))
                .andExpect(status().isBadRequest());
        review("""
                {"decision":"approve","documents":[{"document_uuid":"%s","decision":"approve"}]}""".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest());
        review("{\"decision\":\"maybe\"}").andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM organisation_documents WHERE status <> 'PENDING'", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("each listed document opens inline through its view_url, for the organisation and reviewers only")
    void documentsCanBeViewed() throws Exception {
        review("""
                {"decision":"request_changes","reason":"Re-upload please.",
                 "documents":[{"document_uuid":"%s","decision":"request_changes","note":"Blurry."}]}""".formatted(certificate))
                .andExpect(status().isOk());
        String body = replace(certificate).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String viewUrl = com.jayway.jsonpath.JsonPath.read(body, "$.data.view_url");
        assertThat(viewUrl).endsWith("/view").contains(organisationUuid.toString());

        mockMvc.perform(get("/api/v1/organisations/" + organisationUuid + "/documents").with(as(REVIEWER)))
                .andExpect(jsonPath("$.data[*].view_url").value(hasItem(viewUrl)));
        for (String viewer : new String[]{ORG_ADMIN, REVIEWER}) {
            mockMvc.perform(get(viewUrl).with(as(viewer)))
                    .andExpect(status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                            .string("Content-Disposition", org.hamcrest.Matchers.startsWith("inline")))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                            .bytes("%PDF-1.4 replacement".getBytes()));
        }

        user("100000003", "keycloak-outsider");
        mockMvc.perform(get(viewUrl).with(as("keycloak-outsider"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/organisations/" + organisationUuid + "/documents/" + UUID.randomUUID() + "/view")
                .with(as(REVIEWER))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("only a platform admin may review")
    void onlyPlatformAdminsMayReview() throws Exception {
        mockMvc.perform(post("/api/v1/admin/organisations/" + organisationUuid + "/review").with(as(ORG_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"approve\"}"))
                .andExpect(status().isForbidden());
    }

    private ResultActions review(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/organisations/" + organisationUuid + "/review").with(as(REVIEWER))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions replace(UUID documentUuid) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "certificate.pdf", "application/pdf",
                "%PDF-1.4 replacement".getBytes());
        return mockMvc.perform(multipart("/api/v1/organisations/" + organisationUuid + "/documents/" + documentUuid
                + "/replace").file(file).with(as(ORG_ADMIN)));
    }

    private UUID document(String typeName) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO organisation_documents (uuid, organisation_uuid, document_type_uuid, original_filename, "
                        + "stored_filename, file_path, mime_type, status, upload_date, created_by) "
                        + "VALUES (?, ?, (SELECT uuid FROM document_types WHERE name = ?), 'doc.pdf', 'doc.pdf', "
                        + "'organisation_documents/doc.pdf', 'application/pdf', 'PENDING', now(), 'test')",
                uuid, organisationUuid, typeName);
        return uuid;
    }

    private UUID user(String userNo, String subject) {
        UUID uuid = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, user_no, first_name, last_name, email, keycloak_id, created_by) "
                + "VALUES (?, ?, 'Test', 'User', ?, ?, 'test')", uuid, userNo, subject + "@test.local", subject);
        return uuid;
    }

    private void domain(UUID userUuid, String domainName, String status) {
        jdbc.update("INSERT INTO user_domain_mapping (user_uuid, domain_uuid, status) "
                + "VALUES (?, (SELECT uuid FROM user_domain WHERE domain_name = ?), ?)", userUuid, domainName, status);
    }

    private static RequestPostProcessor as(String subject) {
        return jwt().jwt(builder -> builder.subject(subject).claim("sub", subject));
    }
}
