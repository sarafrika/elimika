package apps.sarafrika.elimika.authentication.spi;

import apps.sarafrika.elimika.shared.event.user.UserCreationEvent;
import org.keycloak.representations.idm.UserRepresentation;

import java.util.List;
import java.util.Optional;

/**
 * Service Provider Interface for Keycloak user management operations.
 * This interface is exposed via Spring Modulith's named interface pattern (spi)
 * to allow other modules to interact with Keycloak user operations.
 *
 * <p>Only essential operations used across the application are included.
 * Unused operations have been removed to maintain a clean API surface.</p>
 *
 * @author Wilfred Njuguna
 * @version 2.0
 * @since 2025-10-20
 */
public interface KeycloakUserService {

    /**
     * Creates a new user in Keycloak from a user creation event.
     *
     * @param newUserRecord the user creation event containing user details
     * @return the created user representation
     */
    UserRepresentation createUser(UserCreationEvent newUserRecord);

    /**
     * Retrieves a user from Keycloak by their ID.
     *
     * @param userId the Keycloak user ID
     * @param realm the Keycloak realm
     * @return Optional containing the user if found, empty otherwise
     */
    Optional<UserRepresentation> getUserById(String userId, String realm);

    /**
     * Retrieves a user from Keycloak by their username.
     *
     * @param username the username to search for
     * @param realm the Keycloak realm
     * @return Optional containing the user if found, empty otherwise
     */
    Optional<UserRepresentation> getUserByUsername(String username, String realm);

    /**
     * Updates an existing user in Keycloak.
     *
     * @param userId the Keycloak user ID
     * @param userRepresentation the updated user representation
     * @param realm the Keycloak realm
     */
    void updateUser(String userId, UserRepresentation userRepresentation, String realm);

    /**
     * Sends required action emails to a user (e.g., VERIFY_EMAIL, UPDATE_PASSWORD).
     *
     * @param userId the Keycloak user ID
     * @param actions list of required actions to send
     * @param realm the Keycloak realm
     */
    void sendRequiredActionEmail(String userId, List<String> actions, String realm);

    /** Sends required action emails whose link returns the user to {@code clientId} at {@code redirectUri}. */
    void sendRequiredActionEmail(String userId, List<String> actions, String realm,
                                 String clientId, String redirectUri, Integer lifespanSeconds);

    /** Creates a self-registered Keycloak account with actions pending; sends no email. Returns the user id. */
    String registerUser(KeycloakRegistration registration, String realm);

    /**
     * Creates a Keycloak account that can sign in at once: the password is permanent, the email is marked verified
     * and no actions are pending; sends no email. Only for callers that have already proven the inbox (an emailed
     * invitation token). Throws {@link IllegalArgumentException} when the realm password policy rejects the password.
     */
    String registerVerifiedUserWithPassword(KeycloakRegistration registration, String password, String realm);

    /**
     * Creates a Keycloak account with a permanent password whose email is not yet verified: {@code VERIFY_EMAIL} is
     * pending, so it cannot sign in until the emailed link is followed. Sends no email itself. Throws
     * {@link IllegalArgumentException} when the realm password policy rejects the password.
     */
    String registerUserWithPasswordPendingEmailVerification(KeycloakRegistration registration, String password,
                                                            String realm);

    /**
     * Deletes a Keycloak user. Used to undo a registration whose Elimika side failed to commit.
     */
    void deleteUser(String userId, String realm);

    /**
     * Logs out a user from Keycloak, invalidating all their sessions.
     *
     * @param userId the Keycloak user ID
     * @param realm the Keycloak realm
     */
    void logoutUser(String userId, String realm);

    /** Replaces the user's password with a temporary one they must change at next login. */
    void setTemporaryPassword(String userId, String password, String realm);

    /**
     * Replaces the user's password with a permanent one, leaving any other required actions in place. Throws
     * {@link IllegalArgumentException} when the realm password policy rejects the password.
     */
    void setPassword(String userId, String password, String realm);
}