package apps.sarafrika.elimika.tenancy.spi;

import apps.sarafrika.elimika.shared.enums.Gender;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Creates accounts for learners whom a guardian manages: a local user with a user number but no Keycloak account
 * and no email, so it cannot sign in until a guardian sets sign-in up. The guardian link is what gives anyone access
 * to it.
 */
public interface ManagedLearnerAccountService {

    /** Creates the account inside the caller's transaction and returns its uuid. Sends nothing. */
    UUID createManagedLearnerAccount(ManagedLearnerAccount account);

    /**
     * Gives a learner a Keycloak account with the email and password their guardian chose, the learner's gender, and
     * the guardian's own phone number, both of which realms such as Sarafrika ID's require. The account stays
     * inactive until the learner's email is confirmed through the link emailed to it. While it is unconfirmed, a
     * guardian may call this again to replace the email and password; the old account is deleted. Runs its own
     * transactions and must not be called inside one, because a Keycloak account whose database side fails is
     * deleted again.
     *
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException when there is no such user
     * @throws IllegalStateException when the learner can already sign in, has a Sarafrika ID of their own or no
     *                               gender, or the guardian has no phone number
     * @throws apps.sarafrika.elimika.shared.exceptions.DuplicateResourceException when the email is already in use
     * @throws IllegalArgumentException when the realm password policy rejects the password
     */
    LearnerSignIn setUpSignIn(UUID learnerUserUuid, UUID guardianUserUuid, String email, String password);

    /** Emails the confirmation link again; {@link IllegalStateException} unless the email awaits confirmation. */
    LearnerSignIn resendEmailConfirmation(UUID learnerUserUuid);

    /**
     * Replaces the password of a login a guardian set up, confirmed or not, and signs the learner out everywhere.
     * The learner signs in with the new password; a pending email confirmation stays pending.
     *
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException when there is no such user
     * @throws IllegalStateException when the learner has no login, or has a Sarafrika ID of their own
     * @throws IllegalArgumentException when the realm password policy rejects the password
     */
    LearnerSignIn resetPassword(UUID learnerUserUuid, String password);

    /** Whether the learner can sign in, and with which email. */
    LearnerSignIn getSignIn(UUID learnerUserUuid);

    record ManagedLearnerAccount(String firstName, String middleName, String lastName, LocalDate dob, Gender gender) {
    }

    /** {@code email} is null exactly when {@code status} is {@link SignInStatus#NONE}. */
    record LearnerSignIn(SignInStatus status, String email) {
    }

    enum SignInStatus {
        /** No login: the guardian may set one up. */
        NONE,
        /** A guardian set up sign-in, and the learner has not confirmed the email yet, so cannot sign in. */
        PENDING_EMAIL_CONFIRMATION,
        /** The learner can sign in: a confirmed guardian-made login, or a Sarafrika ID of their own. */
        ACTIVE
    }
}
