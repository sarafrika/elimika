package apps.sarafrika.elimika.student.service;

import apps.sarafrika.elimika.student.dto.ChildPasswordResetRequestDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianChildRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkDTO;

import java.util.UUID;

/** Guardians adding children they manage as learners. */
public interface GuardianChildService {

    /**
     * Creates a sign-in-less account and learner profile for the child and links the guardian to it (ACTIVE, FULL
     * scope, primary), which grants the guardian the {@code parent} domain. All or nothing.
     */
    GuardianStudentLinkDTO addChild(UUID guardianUserUuid, GuardianChildRequestDTO request);

    /**
     * Sets up sign-in for a child with the email and password their guardian chose, replacing an unconfirmed one.
     * The child can sign in once they confirm the email. The caller has already been checked for an active,
     * full-access parent or guardian link to the child.
     */
    ChildSignInDTO setUpChildSignIn(UUID guardianUserUuid, UUID studentUuid, ChildSignInRequestDTO request);

    /** Emails the child's confirmation link again. */
    ChildSignInDTO resendChildEmailConfirmation(UUID studentUuid);

    /** Sets a new password on the sign-in a guardian set up for the child, and signs the child out everywhere. */
    ChildSignInDTO resetChildPassword(UUID guardianUserUuid, UUID studentUuid, ChildPasswordResetRequestDTO request);

}
