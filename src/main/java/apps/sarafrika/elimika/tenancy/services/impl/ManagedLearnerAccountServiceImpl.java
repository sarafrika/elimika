package apps.sarafrika.elimika.tenancy.services.impl;

import apps.sarafrika.elimika.authentication.spi.KeycloakRegistration;
import apps.sarafrika.elimika.authentication.spi.KeycloakUserService;
import apps.sarafrika.elimika.notifications.preferences.spi.NotificationPreferencesService;
import apps.sarafrika.elimika.shared.event.user.RegistrationActionsEmailRequestedEvent;
import apps.sarafrika.elimika.shared.exceptions.DuplicateResourceException;
import apps.sarafrika.elimika.shared.exceptions.KeycloakException;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import apps.sarafrika.elimika.tenancy.config.RegistrationProperties;
import apps.sarafrika.elimika.tenancy.entity.User;
import apps.sarafrika.elimika.tenancy.repository.UserRepository;
import apps.sarafrika.elimika.tenancy.services.UserNumberService;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Slf4j
public class ManagedLearnerAccountServiceImpl implements ManagedLearnerAccountService {

    private static final List<String> VERIFY_EMAIL = List.of("VERIFY_EMAIL");
    private static final String EMAIL_IN_USE = "That email is already used by another Sarafrika ID. Use a different email.";

    private final UserRepository userRepository;
    private final UserNumberService userNumberService;
    private final NotificationPreferencesService notificationPreferencesService;
    private final KeycloakUserService keycloakUserService;
    private final RegistrationProperties registrationProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transaction;
    private final String realm;

    public ManagedLearnerAccountServiceImpl(UserRepository userRepository,
                                            UserNumberService userNumberService,
                                            NotificationPreferencesService notificationPreferencesService,
                                            KeycloakUserService keycloakUserService,
                                            RegistrationProperties registrationProperties,
                                            ApplicationEventPublisher eventPublisher,
                                            PlatformTransactionManager transactionManager,
                                            @Value("${app.keycloak.realm}") String realm) {
        this.userRepository = userRepository;
        this.userNumberService = userNumberService;
        this.notificationPreferencesService = notificationPreferencesService;
        this.keycloakUserService = keycloakUserService;
        this.registrationProperties = registrationProperties;
        this.eventPublisher = eventPublisher;
        this.transaction = new TransactionTemplate(transactionManager);
        this.realm = realm;
    }

    /** No email, username or Keycloak id: {@code chk_users_email_required_for_login} keeps such rows sign-in-less. */
    @Override
    @Transactional
    public UUID createManagedLearnerAccount(ManagedLearnerAccount account) {
        User user = new User();
        user.setFirstName(account.firstName().trim());
        user.setMiddleName(blankToNull(account.middleName()));
        user.setLastName(account.lastName().trim());
        user.setDob(account.dob());
        user.setGender(account.gender());
        user.setUserNo(userNumberService.nextUserNo());
        user.setActive(true);
        User saved = userRepository.save(user);

        notificationPreferencesService.initializeUserPreferences(saved.getUuid());
        log.info("Created guardian-managed learner account {}", saved.getUuid());
        return saved.getUuid();
    }

    /**
     * A pending login is deleted first, so the learner is login-less again before the new one is made. Then Keycloak,
     * then the user row under a lock. A Keycloak account the row cannot take (a concurrent setup won, or the save
     * failed) is deleted, so a retry starts clean. The confirmation email goes out after the row commits.
     */
    @Override
    public LearnerSignIn setUpSignIn(UUID learnerUserUuid, UUID guardianUserUuid, String email, String password) {
        String normalisedEmail = email.trim().toLowerCase(Locale.ROOT);
        User learner = findLearner(learnerUserUuid);
        if (learner.getGender() == null) {
            throw new IllegalStateException("Add your child's gender first: their Sarafrika ID needs it.");
        }
        // A minor's Sarafrika ID carries the guardian's number, read here rather than copied onto the learner.
        String guardianPhoneNumber = userRepository.findByUuid(guardianUserUuid)
                .map(User::getPhoneNumber)
                .filter(phone -> !phone.isBlank())
                .orElseThrow(() -> new IllegalStateException(
                        "Add a phone number to your profile first: your child's Sarafrika ID uses it."));
        SignInStatus status = statusOf(learner);
        if (status == SignInStatus.ACTIVE) {
            throw new IllegalStateException(learner.getSignInSetUpBy() == null
                    ? "This learner already has their own Sarafrika ID."
                    : "This learner has confirmed their email and can already sign in.");
        }
        boolean usedByAnotherUser = userRepository.findByEmailIgnoreCase(normalisedEmail)
                .filter(user -> !user.getUuid().equals(learnerUserUuid))
                .isPresent();
        boolean usedByAnotherLogin = keycloakUserService.getUserByUsername(normalisedEmail, realm)
                .filter(login -> !login.getId().equals(learner.getKeycloakId()))
                .isPresent();
        if (usedByAnotherUser || usedByAnotherLogin) {
            throw new DuplicateResourceException(EMAIL_IN_USE);
        }
        if (status == SignInStatus.PENDING_EMAIL_CONFIRMATION) {
            discardPendingSignIn(learner);
        }

        String keycloakId;
        try {
            keycloakId = keycloakUserService.registerUserWithPasswordPendingEmailVerification(new KeycloakRegistration(
                    normalisedEmail, learner.getFirstName(), learner.getMiddleName(), learner.getLastName(),
                    guardianPhoneNumber, learner.getDob(), learner.getGender().name()), password, realm);
        } catch (KeycloakException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("User exists")) {
                throw new DuplicateResourceException(EMAIL_IN_USE);
            }
            throw e;
        }

        try {
            transaction.executeWithoutResult(tx -> attachSignIn(learnerUserUuid, guardianUserUuid, normalisedEmail,
                    keycloakId));
        } catch (RuntimeException e) {
            log.warn("Setting up sign-in for learner {} failed after the Keycloak account was created; removing it",
                    learnerUserUuid, e);
            try {
                keycloakUserService.deleteUser(keycloakId, realm);
            } catch (RuntimeException cleanup) {
                log.error("Could not remove Keycloak user {} after a failed learner sign-in setup", keycloakId, cleanup);
            }
            throw e;
        }
        log.info("Guardian {} set up sign-in for learner {}; awaiting email confirmation", guardianUserUuid,
                learnerUserUuid);
        return new LearnerSignIn(SignInStatus.PENDING_EMAIL_CONFIRMATION, normalisedEmail);
    }

    @Override
    public LearnerSignIn resendEmailConfirmation(UUID learnerUserUuid) {
        User learner = findLearner(learnerUserUuid);
        if (statusOf(learner) != SignInStatus.PENDING_EMAIL_CONFIRMATION) {
            throw new IllegalStateException("This learner has no email waiting to be confirmed.");
        }
        // The listener sends after commit, so the event needs a transaction to be published in.
        transaction.executeWithoutResult(tx -> requestConfirmationEmail(learner.getKeycloakId()));
        return new LearnerSignIn(SignInStatus.PENDING_EMAIL_CONFIRMATION, learner.getEmail());
    }

    /** Signing out is best effort: the password has changed by then, so a failure there must not report one. */
    @Override
    public LearnerSignIn resetPassword(UUID learnerUserUuid, String password) {
        User learner = findLearner(learnerUserUuid);
        if (learner.getKeycloakId() == null) {
            throw new IllegalStateException("This learner has no sign-in yet. Set it up first.");
        }
        if (learner.getSignInSetUpBy() == null) {
            throw new IllegalStateException("This learner has their own Sarafrika ID; only they can change its password.");
        }
        keycloakUserService.setPassword(learner.getKeycloakId(), password, realm);
        try {
            keycloakUserService.logoutUser(learner.getKeycloakId(), realm);
        } catch (RuntimeException e) {
            log.warn("Reset the password of learner {} but could not sign them out", learnerUserUuid, e);
        }
        log.info("Reset the password of learner {}", learnerUserUuid);
        return new LearnerSignIn(statusOf(learner), learner.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public LearnerSignIn getSignIn(UUID learnerUserUuid) {
        User learner = findLearner(learnerUserUuid);
        return new LearnerSignIn(statusOf(learner), learner.getEmail());
    }

    /** Only a guardian-made login asks Keycloak: a learner's own Sarafrika ID is theirs to confirm. */
    private SignInStatus statusOf(User learner) {
        if (learner.getKeycloakId() == null) {
            return SignInStatus.NONE;
        }
        if (learner.getSignInSetUpBy() == null) {
            return SignInStatus.ACTIVE;
        }
        boolean confirmed = keycloakUserService.getUserById(learner.getKeycloakId(), realm)
                .map(login -> Boolean.TRUE.equals(login.isEmailVerified()))
                .orElse(false);
        return confirmed ? SignInStatus.ACTIVE : SignInStatus.PENDING_EMAIL_CONFIRMATION;
    }

    /** Keycloak first: a delete that fails leaves the row pointing at the login, so a retry tries again. */
    private void discardPendingSignIn(User learner) {
        String pendingKeycloakId = learner.getKeycloakId();
        keycloakUserService.deleteUser(pendingKeycloakId, realm);
        transaction.executeWithoutResult(tx -> {
            User locked = userRepository.findByUuidForUpdate(learner.getUuid())
                    .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
            if (!pendingKeycloakId.equals(locked.getKeycloakId())) {
                throw new IllegalStateException("This learner's sign-in changed meanwhile. Reload and try again.");
            }
            locked.setEmail(null);
            locked.setUsername(null);
            locked.setKeycloakId(null);
            locked.setSignInSetUpBy(null);
            userRepository.save(locked);
        });
        log.info("Discarded the unconfirmed sign-in of learner {}", learner.getUuid());
    }

    private void attachSignIn(UUID learnerUserUuid, UUID guardianUserUuid, String email, String keycloakId) {
        User learner = userRepository.findByUuidForUpdate(learnerUserUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
        if (learner.getKeycloakId() != null || learner.getEmail() != null) {
            throw new IllegalStateException("This learner's sign-in was set up meanwhile. Reload and try again.");
        }
        learner.setEmail(email);
        learner.setUsername(email);
        learner.setKeycloakId(keycloakId);
        learner.setSignInSetUpBy(guardianUserUuid);
        userRepository.save(learner);
        requestConfirmationEmail(keycloakId);
    }

    private void requestConfirmationEmail(String keycloakId) {
        eventPublisher.publishEvent(new RegistrationActionsEmailRequestedEvent(keycloakId, realm, VERIFY_EMAIL,
                registrationProperties.getClientId(), registrationProperties.getRedirectUri(),
                registrationProperties.getActionsEmailLifespanSeconds()));
    }

    private User findLearner(UUID learnerUserUuid) {
        return userRepository.findByUuid(learnerUserUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
