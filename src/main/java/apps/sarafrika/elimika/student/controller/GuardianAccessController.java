package apps.sarafrika.elimika.student.controller;

import apps.sarafrika.elimika.shared.dto.ApiResponse;
import apps.sarafrika.elimika.shared.security.DomainSecurityService;
import apps.sarafrika.elimika.student.dto.ChildPasswordResetRequestDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInDTO;
import apps.sarafrika.elimika.student.dto.ChildSignInRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianChildRequestDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentDashboardDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkRequest;
import apps.sarafrika.elimika.student.dto.GuardianStudentSummaryDTO;
import apps.sarafrika.elimika.student.service.GuardianAccessService;
import apps.sarafrika.elimika.student.service.GuardianChildService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/guardians")
@RequiredArgsConstructor
@Tag(name = "Guardian Access", description = "Endpoints for linking guardians/parents to learner dashboards.")
public class GuardianAccessController {

    private final GuardianAccessService guardianAccessService;
    private final GuardianChildService guardianChildService;
    private final DomainSecurityService domainSecurityService;

    /**
     * Creating a link grants the named user the {@code parent} domain and standing access to this
     * learner's record, so it is gated on custody of the learner — the learner themselves, a manager
     * of an organisation they belong to, or a platform admin — rather than on holding the
     * {@code instructor} or {@code admin} domain somewhere. A domain a user can hold platform-wide
     * says nothing about which children they may appoint guardians for, and the previous role check
     * let any instructor grant anyone, themselves included, guardian access to any learner.
     */
    @PostMapping("/links")
    @PreAuthorize("@studentDirectorySecurityService.canManageGuardianLinksFor(#request.studentUuid())")
    @Operation(
            summary = "Link a guardian to a learner",
            description = "Grants a guardian/parent access to monitor a learner using their own credentials. "
                    + "Restricted to the learner, a manager of one of the learner's organisations, or a platform admin.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Guardian link created",
                            content = @Content(schema = @Schema(implementation = GuardianStudentLinkDTO.class))),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Caller has no custody of that learner")
            }
    )
    public ResponseEntity<ApiResponse<GuardianStudentLinkDTO>> createLink(
            @Valid @RequestBody GuardianStudentLinkRequest request) {
        UUID actorUuid = requireCurrentUser();
        GuardianStudentLinkDTO dto = guardianAccessService.createOrUpdateLink(request, actorUuid);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(dto, "Guardian linked to student successfully"));
    }

    /**
     * Revoking is the same custody test as creating, widened by one party: the guardian on the link
     * may always give up their own access.
     */
    @DeleteMapping("/links/{linkUuid}")
    @PreAuthorize("@studentDirectorySecurityService.canRevokeGuardianLink(#linkUuid)")
    @Operation(summary = "Revoke guardian access",
            description = "Restricted to the learner, a manager of one of the learner's organisations, "
                    + "a platform admin, or the guardian giving up their own access.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Guardian access revoked"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Caller may not revoke that link")
            })
    public ResponseEntity<ApiResponse<Void>> revokeLink(@PathVariable UUID linkUuid,
                                                        @RequestParam(required = false) String reason) {
        guardianAccessService.revokeLink(linkUuid, requireCurrentUser(), reason);
        return ResponseEntity.ok(ApiResponse.success(null, "Guardian access revoked"));
    }

    /**
     * Any signed-in Sarafrika account may add a child it supports. The child gets a learner profile with no login,
     * so nobody else's account is touched: the caller can only link to the learner this call creates.
     */
    @PostMapping("/me/students")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Add a child as a learner I manage",
            description = "Creates a learner profile for a child under 18 from their names and date of birth, without "
                    + "a login, and links the caller to it with FULL access as primary guardian. The caller gains the "
                    + "parent domain. The learner age gate applies. 400 for a child aged 18 or over, a SPONSOR "
                    + "relationship or a caller known to be under 18; 409 when the caller already added a child with "
                    + "the same name and date of birth.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Child added and linked",
                            content = @Content(schema = @Schema(implementation = GuardianStudentLinkDTO.class))),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Child, relationship or caller not eligible"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "This child was already added")
            }
    )
    public ResponseEntity<ApiResponse<GuardianStudentLinkDTO>> addChild(
            @Valid @RequestBody GuardianChildRequestDTO request) {
        GuardianStudentLinkDTO link = guardianChildService.addChild(requireCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(link, "Child added to your account"));
    }

    /**
     * The parent sets up an email they created for the child and a password. The child signs in with them on their
     * own once they confirm the email. Only a parent or guardian with full access may do it.
     */
    @PostMapping("/me/students/{studentUuid}/sign-in")
    @PreAuthorize("@guardianLinkSecurityService.canManageChildSignIn(#studentUuid)")
    @Operation(
            summary = "Set up sign-in for my child",
            description = "Gives a child who has no login a Sarafrika ID: the email the parent created for the child, "
                    + "and a password the parent chooses. Sarafrika ID also requires a gender and phone number: the "
                    + "child's gender comes from when they were added, and the phone number is the parent's own, from "
                    + "their profile. A confirmation link is emailed to the child's address, and "
                    + "the child can sign in only after following it; until then the status is "
                    + "PENDING_EMAIL_CONFIRMATION. Calling again before confirmation replaces the email and password "
                    + "and sends a new link. Requires an active PARENT or GUARDIAN link with FULL access to the "
                    + "child. 400 for a password the password policy rejects; 409 when the child can already sign "
                    + "in, has a Sarafrika ID of their own, the email belongs to another account, the child has no "
                    + "gender, or the parent has no phone number on their profile.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Sign-in set up; awaiting email confirmation",
                            content = @Content(schema = @Schema(implementation = ChildSignInDTO.class))),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid email or password"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Caller is not this child's parent or guardian with full access"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The child can already sign in, the email is in use, or the child's gender or parent's phone number is missing")
            }
    )
    public ResponseEntity<ApiResponse<ChildSignInDTO>> setUpChildSignIn(
            @PathVariable UUID studentUuid, @Valid @RequestBody ChildSignInRequestDTO request) {
        ChildSignInDTO signIn = guardianChildService.setUpChildSignIn(requireCurrentUser(), studentUuid, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(signIn, "We emailed a confirmation link to your child's address"));
    }

    @PostMapping("/me/students/{studentUuid}/sign-in/resend-confirmation")
    @PreAuthorize("@guardianLinkSecurityService.canManageChildSignIn(#studentUuid)")
    @Operation(
            summary = "Resend my child's email confirmation link",
            description = "Emails the confirmation link to the child's address again. Same access rule as setting up "
                    + "sign-in. 409 unless the child's email is awaiting confirmation.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Link sent again",
                            content = @Content(schema = @Schema(implementation = ChildSignInDTO.class))),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Caller is not this child's parent or guardian with full access"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Nothing awaits confirmation")
            }
    )
    public ResponseEntity<ApiResponse<ChildSignInDTO>> resendChildEmailConfirmation(@PathVariable UUID studentUuid) {
        ChildSignInDTO signIn = guardianChildService.resendChildEmailConfirmation(studentUuid);
        return ResponseEntity.ok(ApiResponse.success(signIn, "We emailed the confirmation link again"));
    }

    @PutMapping("/me/students/{studentUuid}/sign-in/password")
    @PreAuthorize("@guardianLinkSecurityService.canManageChildSignIn(#studentUuid)")
    @Operation(
            summary = "Reset my child's password",
            description = "Sets a new password on the sign-in the parent set up for the child, whether or not the "
                    + "child has confirmed the email yet, and signs the child out of every session. The child then "
                    + "signs in with the new password. Same access rule as setting up sign-in. 400 for a password the "
                    + "password policy rejects; 409 when the child has no sign-in yet, or has a Sarafrika ID of their "
                    + "own, whose password only they can change.",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Password reset",
                            content = @Content(schema = @Schema(implementation = ChildSignInDTO.class))),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid password"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Caller is not this child's parent or guardian with full access"),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "No sign-in set up by a parent")
            }
    )
    public ResponseEntity<ApiResponse<ChildSignInDTO>> resetChildPassword(
            @PathVariable UUID studentUuid, @Valid @RequestBody ChildPasswordResetRequestDTO request) {
        ChildSignInDTO signIn = guardianChildService.resetChildPassword(requireCurrentUser(), studentUuid, request);
        return ResponseEntity.ok(ApiResponse.success(signIn, "Your child's password was changed"));
    }

    @GetMapping("/me/students")
    @PreAuthorize("@domainSecurityService.isGuardian()")
    @Operation(summary = "List guardian-linked students")
    public ResponseEntity<ApiResponse<List<GuardianStudentSummaryDTO>>> getMyStudents() {
        UUID guardianUuid = requireCurrentUser();
        List<GuardianStudentSummaryDTO> students = guardianAccessService.getGuardianStudentSummaries(guardianUuid);
        return ResponseEntity.ok(ApiResponse.success(students, "Guardian students retrieved"));
    }

    @GetMapping("/students/{studentUuid}/dashboard")
    @PreAuthorize("@guardianLinkSecurityService.canAccessStudent(#studentUuid)")
    @Operation(summary = "Fetch learner dashboard for guardian access",
            responses = {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard data ready",
                            content = @Content(schema = @Schema(implementation = GuardianStudentDashboardDTO.class)))
            })
    public ResponseEntity<ApiResponse<GuardianStudentDashboardDTO>> getStudentDashboard(
            @PathVariable UUID studentUuid) {
        UUID guardianUuid = requireCurrentUser();
        GuardianStudentDashboardDTO dashboard = guardianAccessService.getGuardianDashboard(guardianUuid, studentUuid);
        return ResponseEntity.ok(ApiResponse.success(dashboard, "Guardian dashboard ready"));
    }

    private UUID requireCurrentUser() {
        UUID userUuid = domainSecurityService.getCurrentUserUuid();
        if (userUuid == null) {
            throw new IllegalStateException("Authenticated user required for this action");
        }
        return userUuid;
    }
}
