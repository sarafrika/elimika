package apps.sarafrika.elimika.student.integration;

import apps.sarafrika.elimika.authentication.spi.KeycloakRegistration;
import apps.sarafrika.elimika.authentication.spi.KeycloakUserService;
import apps.sarafrika.elimika.shared.exceptions.KeycloakException;
import apps.sarafrika.elimika.testsupport.SharedPostgres;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.ArgumentCaptor;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A parent sets up sign-in for a child they added, which waits for the child to confirm the email: {@code POST /api/v1/guardians/me/students/{uuid}/sign-in} over
 * real HTTP and the Flyway schema, with Keycloak mocked at its SPI. The parent may later reset that login's password
 * ({@code PUT …/sign-in/password}).
 */
// Each class gets its own database; a cached context must not outlive it.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Parent sets up sign-in for a child (end-to-end)")
class ChildSignInIntegrationTest {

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
    }

    private static final String PARENT_SUBJECT = "keycloak-parent";
    private static final String OTHER_SUBJECT = "keycloak-other";
    private static final String CHILD_KEYCLOAK_ID = "keycloak-child";
    private static final String PASSWORD = "Child-passphrase-1";
    private static final String NEW_PASSWORD = "Child-passphrase-2";
    private static final String PARENT_PHONE = "+254712345678";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;

    /** Never invoked: the jwt() post-processor sets the SecurityContext directly. */
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private KeycloakUserService keycloakUserService;

    private UUID parentUserUuid;

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE student_guardian_links, students, user_domain_mapping, users RESTART IDENTITY CASCADE");
        parentUserUuid = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, user_no, first_name, last_name, email, keycloak_id, dob, phone_number, "
                        + "created_by) VALUES (?, '100000001', 'Mary', 'Kamau', 'mary@test.local', ?, '1985-04-12', ?, 'test')",
                parentUserUuid, PARENT_SUBJECT, PARENT_PHONE);
        jdbc.update("INSERT INTO users (uuid, user_no, first_name, last_name, email, keycloak_id, dob, created_by) "
                        + "VALUES (?, '100000002', 'Other', 'Adult', 'other@test.local', ?, '1980-01-01', 'test')",
                UUID.randomUUID(), OTHER_SUBJECT);
        when(keycloakUserService.getUserByUsername(anyString(), anyString())).thenReturn(Optional.empty());
        when(keycloakUserService.registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString()))
                .thenReturn(CHILD_KEYCLOAK_ID);
    }

    @Test
    @DisplayName("the child's Sarafrika ID waits for email confirmation, then signs in to their own learner account")
    void parentSetsUpSignIn() throws Exception {
        UUID studentUuid = addChild();
        mockMvc.perform(get("/api/v1/guardians/me/students").with(as(PARENT_SUBJECT)))
                .andExpect(jsonPath("$.data[0].sign_in_status").value("NONE"))
                .andExpect(jsonPath("$.data[0].sign_in_email").doesNotExist());

        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("Wanjiru.Kamau@Example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.student_uuid").value(studentUuid.toString()))
                .andExpect(jsonPath("$.data.status").value("PENDING_EMAIL_CONFIRMATION"))
                .andExpect(jsonPath("$.data.email").value("wanjiru.kamau@example.com"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        ArgumentCaptor<KeycloakRegistration> registration = ArgumentCaptor.forClass(KeycloakRegistration.class);
        verify(keycloakUserService).registerUserWithPasswordPendingEmailVerification(registration.capture(),
                eq(PASSWORD), anyString());
        verify(keycloakUserService, never()).registerVerifiedUserWithPassword(any(), anyString(), anyString());
        assertThat(registration.getValue().email()).isEqualTo("wanjiru.kamau@example.com");
        assertThat(registration.getValue().firstName()).isEqualTo("Wanjiru");
        assertThat(registration.getValue().lastName()).isEqualTo("Kamau");
        assertThat(registration.getValue().dateOfBirth()).isEqualTo(childDob());
        // The Sarafrika ID realm rejects an account without a phone number and gender; a minor's carries the parent's.
        assertThat(registration.getValue().phoneNumber()).isEqualTo(PARENT_PHONE);
        assertThat(registration.getValue().gender()).isEqualTo("FEMALE");
        // The confirmation link goes to the child's address after commit.
        verify(keycloakUserService, timeout(5000)).sendRequiredActionEmail(eq(CHILD_KEYCLOAK_ID),
                eq(List.of("VERIFY_EMAIL")), anyString(), any(), any(), any());

        Map<String, Object> child = jdbc.queryForMap("SELECT u.uuid, u.email, u.username, u.keycloak_id, "
                + "u.sign_in_set_up_by, u.phone_number, u.gender FROM students s JOIN users u ON u.uuid = s.user_uuid "
                + "WHERE s.uuid = ?", studentUuid);
        assertThat(child.get("email")).isEqualTo("wanjiru.kamau@example.com");
        assertThat(child.get("username")).isEqualTo("wanjiru.kamau@example.com");
        assertThat(child.get("keycloak_id")).isEqualTo(CHILD_KEYCLOAK_ID);
        assertThat(child.get("sign_in_set_up_by")).isEqualTo(parentUserUuid);
        // The parent's number stays theirs: it is read at setup, not copied onto the child.
        assertThat(child.get("phone_number")).isNull();
        assertThat(child.get("gender")).isEqualTo("FEMALE");

        mockMvc.perform(get("/api/v1/guardians/me/students").with(as(PARENT_SUBJECT)))
                .andExpect(jsonPath("$.data[0].sign_in_status").value("PENDING_EMAIL_CONFIRMATION"))
                .andExpect(jsonPath("$.data[0].sign_in_email").value("wanjiru.kamau@example.com"));

        confirmChildEmail();
        mockMvc.perform(get("/api/v1/guardians/me/students").with(as(PARENT_SUBJECT)))
                .andExpect(jsonPath("$.data[0].sign_in_status").value("ACTIVE"));

        // The child's own token resolves to the learner account the parent created, which holds the student domain.
        mockMvc.perform(get("/api/v1/users/me").with(as(CHILD_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.uuid").value(child.get("uuid").toString()))
                .andExpect(jsonPath("$.data.user_domain[0]").value("student"));
    }

    @Test
    @DisplayName("before confirmation the parent may resend the link or replace the email; after it, a 409")
    void pendingSignInCanBeResentOrReplaced() throws Exception {
        UUID studentUuid = addChild();
        mockMvc.perform(post(signInPath(studentUuid) + "/resend-confirmation").with(as(PARENT_SUBJECT)))
                .andExpect(status().isConflict());

        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@exmaple.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(post(signInPath(studentUuid) + "/resend-confirmation").with(as(PARENT_SUBJECT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_EMAIL_CONFIRMATION"))
                .andExpect(jsonPath("$.data.email").value("wanjiru@exmaple.com"));
        verify(keycloakUserService, timeout(5000).times(2)).sendRequiredActionEmail(eq(CHILD_KEYCLOAK_ID),
                eq(List.of("VERIFY_EMAIL")), anyString(), any(), any(), any());

        // A typo is fixed by setting up again: the unconfirmed login is deleted and a new one made.
        when(keycloakUserService.registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString()))
                .thenReturn("keycloak-child-2");
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("wanjiru@example.com"));
        verify(keycloakUserService).deleteUser(eq(CHILD_KEYCLOAK_ID), anyString());
        assertThat(childKeycloakId(studentUuid)).isEqualTo("keycloak-child-2");

        confirmChildEmail();
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru2@example.com")))
                .andExpect(status().isConflict());
        mockMvc.perform(post(signInPath(studentUuid) + "/resend-confirmation").with(as(PARENT_SUBJECT)))
                .andExpect(status().isConflict());
        verify(keycloakUserService, never()).deleteUser(eq("keycloak-child-2"), anyString());
    }

    @Test
    @DisplayName("a child with a Sarafrika ID of their own is never replaced, confirmed or not")
    void ownAccountIsNeverReplaced() throws Exception {
        UUID studentUuid = addChild();
        jdbc.update("UPDATE users SET email = 'own@example.com', keycloak_id = 'keycloak-own' "
                + "WHERE uuid = (SELECT user_uuid FROM students WHERE uuid = ?)", studentUuid);

        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/guardians/me/students").with(as(PARENT_SUBJECT)))
                .andExpect(jsonPath("$.data[0].sign_in_status").value("ACTIVE"));
        verify(keycloakUserService, never()).deleteUser(anyString(), anyString());
        verify(keycloakUserService, never()).registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("an email another account uses is a 409, whether Elimika or Keycloak knows it")
    void emailInUseIsRefused() throws Exception {
        UUID studentUuid = addChild();
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("MARY@test.local")))
                .andExpect(status().isConflict());

        when(keycloakUserService.registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString()))
                .thenThrow(new KeycloakException("User exists: taken@example.com"));
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("taken@example.com")))
                .andExpect(status().isConflict());

        assertThat(childKeycloakId(studentUuid)).isNull();
    }

    @Test
    @DisplayName("a password the realm policy rejects is a 400, leaving the child without a login")
    void weakPasswordIsRefused() throws Exception {
        UUID studentUuid = addChild();
        when(keycloakUserService.registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString()))
                .thenThrow(new IllegalArgumentException("The password does not meet the password requirements"));

        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signIn("wanjiru@example.com").replace(PASSWORD, "short")))
                .andExpect(status().isBadRequest());
        assertThat(childKeycloakId(studentUuid)).isNull();
    }

    @Test
    @DisplayName("a child with no gender, or a parent with no phone number, is a 409 before any Keycloak account is made")
    void childGenderAndParentPhoneAreRequired() throws Exception {
        UUID studentUuid = addChild();
        jdbc.update("UPDATE users SET gender = NULL WHERE uuid = (SELECT user_uuid FROM students WHERE uuid = ?)",
                studentUuid);
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("gender")));

        jdbc.update("UPDATE users SET gender = 'FEMALE' WHERE uuid = (SELECT user_uuid FROM students WHERE uuid = ?)",
                studentUuid);
        jdbc.update("UPDATE users SET phone_number = NULL WHERE uuid = ?", parentUserUuid);
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("phone number")));
        verify(keycloakUserService, never()).registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString());
        assertThat(childKeycloakId(studentUuid)).isNull();
    }

    @Test
    @DisplayName("losing a race to another activation deletes the Keycloak account this one made")
    void concurrentActivationCleansUp() throws Exception {
        UUID studentUuid = addChild();
        when(keycloakUserService.registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString())).thenAnswer(call -> {
            jdbc.update("UPDATE users SET email = 'first@example.com', keycloak_id = 'keycloak-first' "
                    + "WHERE uuid = (SELECT user_uuid FROM students WHERE uuid = ?)", studentUuid);
            return CHILD_KEYCLOAK_ID;
        });

        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("second@example.com")))
                .andExpect(status().isConflict());
        verify(keycloakUserService).deleteUser(eq(CHILD_KEYCLOAK_ID), anyString());
        assertThat(childKeycloakId(studentUuid)).isEqualTo("keycloak-first");
    }

    @Test
    @DisplayName("only a parent or guardian with full access may set it up")
    void onlyFullAccessGuardiansMaySetUpSignIn() throws Exception {
        UUID studentUuid = addChild();
        mockMvc.perform(post(signInPath(studentUuid)).with(as(OTHER_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isForbidden());

        jdbc.update("UPDATE student_guardian_links SET share_scope = 'ACADEMICS' WHERE student_uuid = ?", studentUuid);
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(signInPath(studentUuid))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isUnauthorized());
        verify(keycloakUserService, never()).registerUserWithPasswordPendingEmailVerification(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("the parent resets the password of the login they set up, confirmed or not, and the child is signed out")
    void parentResetsChildPassword() throws Exception {
        UUID studentUuid = addChild();
        setUpSignIn(studentUuid);

        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_EMAIL_CONFIRMATION"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        confirmChildEmail();
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student_uuid").value(studentUuid.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.email").value("wanjiru@example.com"));
        verify(keycloakUserService, times(2)).setPassword(eq(CHILD_KEYCLOAK_ID), eq(NEW_PASSWORD), anyString());
        verify(keycloakUserService, times(2)).logoutUser(eq(CHILD_KEYCLOAK_ID), anyString());
        verify(keycloakUserService, never()).setTemporaryPassword(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("a reset succeeds even when signing the child out fails, since the password has already changed")
    void resetSurvivesFailedSignOut() throws Exception {
        UUID studentUuid = addChild();
        setUpSignIn(studentUuid);
        doThrow(new KeycloakException("Logout failed")).when(keycloakUserService).logoutUser(anyString(), anyString());

        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isOk());
        verify(keycloakUserService).setPassword(eq(CHILD_KEYCLOAK_ID), eq(NEW_PASSWORD), anyString());
    }

    @Test
    @DisplayName("no reset without a parent-made login: none yet, or the child's own Sarafrika ID, is a 409")
    void resetNeedsParentMadeLogin() throws Exception {
        UUID studentUuid = addChild();
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isConflict());

        jdbc.update("UPDATE users SET email = 'own@example.com', keycloak_id = 'keycloak-own' "
                + "WHERE uuid = (SELECT user_uuid FROM students WHERE uuid = ?)", studentUuid);
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isConflict());
        verify(keycloakUserService, never()).setPassword(anyString(), anyString(), anyString());
        verify(keycloakUserService, never()).logoutUser(anyString(), anyString());
    }

    @Test
    @DisplayName("a reset password the policy rejects, or a short one, is a 400 and nobody is signed out")
    void weakResetPasswordIsRefused() throws Exception {
        UUID studentUuid = addChild();
        setUpSignIn(studentUuid);
        doThrow(new IllegalArgumentException("The password does not meet the password requirements"))
                .when(keycloakUserService).setPassword(anyString(), anyString(), anyString());

        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword("short")))
                .andExpect(status().isBadRequest());
        verify(keycloakUserService, never()).logoutUser(anyString(), anyString());
    }

    @Test
    @DisplayName("only a parent or guardian with full access may reset the password")
    void onlyFullAccessGuardiansMayResetPassword() throws Exception {
        UUID studentUuid = addChild();
        setUpSignIn(studentUuid);
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(OTHER_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isForbidden());

        jdbc.update("UPDATE student_guardian_links SET share_scope = 'ACADEMICS' WHERE student_uuid = ?", studentUuid);
        mockMvc.perform(put(passwordPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put(passwordPath(studentUuid))
                        .contentType(MediaType.APPLICATION_JSON).content(newPassword(NEW_PASSWORD)))
                .andExpect(status().isUnauthorized());
        verify(keycloakUserService, never()).setPassword(anyString(), anyString(), anyString());
    }

    private void setUpSignIn(UUID studentUuid) throws Exception {
        mockMvc.perform(post(signInPath(studentUuid)).with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON).content(signIn("wanjiru@example.com")))
                .andExpect(status().isCreated());
        // The confirmation email goes out from an after-commit listener on another thread. Wait for it, or it
        // can call the mock while a test is stubbing it (UnfinishedStubbingException, or a lost stub).
        verify(keycloakUserService, timeout(5_000)).sendRequiredActionEmail(eq(CHILD_KEYCLOAK_ID), any(),
                anyString(), any(), any(), any());
    }

    private static String passwordPath(UUID studentUuid) {
        return signInPath(studentUuid) + "/password";
    }

    private static String newPassword(String password) {
        return """
                {"password":"%s"}
                """.formatted(password);
    }

    private UUID addChild() throws Exception {
        String response = mockMvc.perform(post("/api/v1/guardians/me/students").with(as(PARENT_SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"first_name":"Wanjiru","last_name":"Kamau","dob":"%s","gender":"FEMALE","relationship_type":"PARENT"}
                                """.formatted(childDob())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(response, "$.data.student_uuid"));
    }

    /** The child followed the emailed link: Keycloak now reports the email verified. */
    private void confirmChildEmail() {
        when(keycloakUserService.getUserById(anyString(), anyString())).thenAnswer(call -> {
            UserRepresentation login = new UserRepresentation();
            login.setId(call.getArgument(0));
            login.setEmailVerified(true);
            return Optional.of(login);
        });
    }

    private String childKeycloakId(UUID studentUuid) {
        return jdbc.queryForObject("SELECT u.keycloak_id FROM students s JOIN users u ON u.uuid = s.user_uuid "
                + "WHERE s.uuid = ?", String.class, studentUuid);
    }

    private static String signInPath(UUID studentUuid) {
        return "/api/v1/guardians/me/students/%s/sign-in".formatted(studentUuid);
    }

    private static String signIn(String email) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, PASSWORD);
    }

    private static RequestPostProcessor as(String subject) {
        return jwt().jwt(builder -> builder.subject(subject).claim("sub", subject));
    }

    private static LocalDate childDob() {
        return LocalDate.now(ZoneOffset.UTC).minusYears(10).minusDays(30);
    }
}
