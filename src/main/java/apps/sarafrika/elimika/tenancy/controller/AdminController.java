package apps.sarafrika.elimika.tenancy.controller;

import apps.sarafrika.elimika.shared.dto.ApiResponse;
import apps.sarafrika.elimika.shared.dto.PagedDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminActivityEventDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminDashboardStatsDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminDomainAssignmentRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminCreateUserRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminUserActivityEventDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationUserCreateRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.DomainDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationReviewResultDTO;
import apps.sarafrika.elimika.tenancy.dto.UserDTO;
import apps.sarafrika.elimika.shared.security.DomainSecurityService;
import apps.sarafrika.elimika.shared.utils.enums.DomainApprovalStatus;
import apps.sarafrika.elimika.tenancy.dto.AdminDomainApplicationDTO;
import apps.sarafrika.elimika.tenancy.dto.DomainApplicationDTO;
import apps.sarafrika.elimika.tenancy.services.AdminService;
import apps.sarafrika.elimika.tenancy.services.DomainApprovalService;
import apps.sarafrika.elimika.tenancy.services.OrganisationReviewService;
import apps.sarafrika.elimika.tenancy.services.OrganisationService;
import apps.sarafrika.elimika.instructor.spi.InstructorDTO;
import apps.sarafrika.elimika.instructor.spi.InstructorManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST Controller for admin management operations
 *
 * @author Wilfred Njuguna
 * @version 1.0
 * @since 2024-12-01
 */
@RestController
@RequestMapping("api/v1/admin")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin Management API", description = "System administrator management operations including domain assignment, user management, and dashboard statistics")
@PreAuthorize(AdminController.PLATFORM_ADMIN_ONLY)
public class AdminController {

    /**
     * The whole console is platform-administration, so the guard sits on the class rather than being
     * repeated per handler.
     * <p>
     * This is deliberately the <em>global</em> admin domain, not an organisation-scoped admin role:
     * these endpoints assign domains, moderate organisations and verify instructors across every
     * tenant. Note that every handler below already documented a 403 "system admin required" that
     * could not fire — until this annotation existed, any authenticated caller could grant themselves
     * the global admin domain here and thereby satisfy every other check in the platform.
     */
    static final String PLATFORM_ADMIN_ONLY = "@domainSecurityService.isPlatformAdmin()";

    private final AdminService adminService;
    private final OrganisationService organisationService;
    private final OrganisationReviewService organisationReviewService;
    private final InstructorManagementService instructorManagementService;
    private final DomainApprovalService domainApprovalService;
    private final DomainSecurityService domainSecurityService;

    // ================================
    // REGISTRATION APPROVAL
    // ================================

    @Operation(operationId = "getRegistrationQueue", summary = "List domain requests awaiting review",
            description = "Self-registrations and domain applications by approval status, oldest first. "
                    + "`submitted=true` lists only applications whose onboarding was submitted for review, "
                    + "`submitted=false` only those still being filled in. "
                    + "Course creator and organisation requests are decided through their own profile review.")
    @GetMapping("/registrations")
    public ResponseEntity<ApiResponse<List<AdminDomainApplicationDTO>>> getRegistrationQueue(
            @RequestParam(defaultValue = "PENDING") DomainApprovalStatus status,
            @Parameter(description = "Optional domain filter, e.g. student")
            @RequestParam(required = false) String domain,
            @Parameter(description = "Optional: true for submitted onboarding only, false for not yet submitted")
            @RequestParam(required = false) Boolean submitted) {
        return ResponseEntity.ok(ApiResponse.success(
                domainApprovalService.queue(status, domain == null ? null : parseDomain(domain), submitted),
                "Registration queue retrieved successfully"));
    }

    @Operation(operationId = "moderateUserDomain", summary = "Approve, reject or revoke a user's domain",
            description = "For domains without a profile review (instructor; students and parents need no approval). Approval opens the "
                    + "domain's dashboard; reject and revoke keep the user on the pending-approval screen. For the instructor "
                    + "domain the instructor profile's admin_verified follows the decision.")
    @PostMapping("/users/{userUuid}/domains/{domain}/moderate")
    public ResponseEntity<ApiResponse<DomainApplicationDTO>> moderateUserDomain(
            @PathVariable UUID userUuid,
            @PathVariable String domain,
            @Parameter(schema = @Schema(allowableValues = {"approve", "reject", "revoke"}), required = true)
            @RequestParam("action") String action,
            @RequestParam(required = false) String reason) {
        DomainApplicationDTO decided = domainApprovalService.moderate(userUuid, parseDomain(domain), action, reason,
                domainSecurityService.getCurrentUserUuid());
        return ResponseEntity.ok(ApiResponse.success(decided, "Domain moderation completed successfully"));
    }

    private static apps.sarafrika.elimika.shared.utils.enums.UserDomain parseDomain(String domain) {
        try {
            return apps.sarafrika.elimika.shared.utils.enums.UserDomain.valueOf(domain.trim().toLowerCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown domain: " + domain);
        }
    }

    // ================================
    // ADMIN DOMAIN MANAGEMENT
    // ================================

    @Operation(
            summary = "Assign admin domain to user",
            description = "Assigns admin domain privileges to a user. This grants the user administrative access " +
                    "either globally (system admin) or within specific organisational contexts. " +
                    "Only existing system administrators can perform this operation."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Admin domain assigned successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid domain or user already has admin privileges")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User or domain not found")
    @PostMapping("/users/{uuid}/domains")
    public ResponseEntity<ApiResponse<UserDTO>> assignAdminDomain(
            @Parameter(description = "UUID of the user to assign admin domain to. User must exist in the system.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Admin domain assignment request containing domain type, reason, and effective date")
            @Valid @RequestBody AdminDomainAssignmentRequestDTO request) {

        log.info("Assigning admin domain {} to user {}", request.domainName(), uuid);
        UserDTO updatedUser = adminService.assignAdminDomain(uuid, request);
        return ResponseEntity.ok(ApiResponse.success(updatedUser, "Admin domain assigned successfully"));
    }

    @Operation(
            summary = "Remove admin domain from user",
            description = "Removes admin domain privileges from a user. This revokes the user's administrative access " +
                    "for the specified domain type. Only system administrators can perform this operation."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Admin domain removed successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "User does not have the specified admin domain")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User or domain not found")
    @DeleteMapping("/users/{uuid}/domains/{domain}")
    public ResponseEntity<ApiResponse<UserDTO>> removeAdminDomain(
            @Parameter(description = "UUID of the user to remove admin domain from",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Domain name to remove",
                    example = "admin", required = true,
                    schema = @Schema(allowableValues = {"admin", "organisation_user", "moderator"}))
            @PathVariable String domain,
            @Parameter(description = "Reason for removing admin privileges")
            @RequestParam(required = false) String reason) {

        log.info("Removing admin domain {} from user {} for reason: {}", domain, uuid, reason);
        UserDTO updatedUser = adminService.removeAdminDomain(uuid, domain, reason);
        return ResponseEntity.ok(ApiResponse.success(updatedUser, "Admin domain removed successfully"));
    }

    @Operation(
            summary = "Create a new admin user",
            description = "Creates a new admin user in Keycloak and the local database. If the email already exists in Keycloak, " +
                    "an error is returned so the client can instead promote the existing user using domain assignment."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Admin user created and activation email sent")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Email already exists; use existing user promotion flow")
    @PostMapping("/users/admins")
    public ResponseEntity<ApiResponse<UserDTO>> createAdminUser(
            @Valid @RequestBody AdminCreateUserRequestDTO request) {
        UserDTO created = adminService.createAdminUser(request);
        return ResponseEntity.status(201).body(ApiResponse.success(created, "Admin user created successfully"));
    }

    @Operation(
            summary = "Create a new organisation staff user with domain",
            description = "Creates a new user, provisions them in Keycloak, assigns them to the organisation with the specified domain " +
                    "and optional branch. If the email already exists in Keycloak or locally, an error is returned so the client can " +
                    "use the existing email to assign roles instead.\n\n" +
                    "**Staff domains only.** The 'student' domain is rejected: this path creates an account and an active " +
                    "affiliation outright, which would give an organisation access to a learner's work without that learner " +
                    "ever agreeing to it. Invite students instead via " +
                    "POST /api/v1/organisations/{organisationUuid}/invitations."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Organisation user created and activation email sent")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Email already exists, or the 'student' domain was requested; invite students instead")
    @PostMapping("/organisations/{uuid}/users")
    public ResponseEntity<ApiResponse<UserDTO>> createOrganisationUser(
            @Parameter(description = "UUID of the organisation to assign the user to", required = true)
            @PathVariable UUID uuid,
            @Valid @RequestBody OrganisationUserCreateRequestDTO request) {
        UserDTO created = adminService.createOrganisationUser(uuid, request);
        return ResponseEntity.status(201).body(ApiResponse.success(created, "Organisation user created successfully"));
    }

    @Operation(
            summary = "List organisation-supported user domains",
            description = "Returns the list of user domains allowed for organisation assignments."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation domains retrieved successfully")
    @GetMapping("/domains/organisation-supported")
    public ResponseEntity<ApiResponse<List<DomainDTO>>> getOrganisationSupportedDomains() {
        List<DomainDTO> domains = adminService.getOrganisationSupportedDomains();
        return ResponseEntity.ok(ApiResponse.success(domains, "Organisation domains retrieved successfully"));
    }

    // ================================
    // ADMIN USER MANAGEMENT
    // ================================

    @Operation(
            summary = "Get all admin users",
            description = "Retrieves a paginated list of all users with administrative privileges. " +
                    "Includes both system administrators and organisation administrators. " +
                    "Supports filtering by admin level, status, and other criteria."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Admin users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @GetMapping("/users/admins")
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getAdminUsers(
            @Parameter(
                    description = "Optional filters for admin user search",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
                    explode = Explode.TRUE
            )
            @RequestParam Map<String, String> filters,
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Getting admin users with filters: {}", filters);
        var adminUsers = adminService.getAdminUsers(filters, pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(adminUsers, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Admin users retrieved successfully"
        ));
    }

    @Operation(operationId = "getModeratorUsers", summary = "Get course moderators",
            description = "People appointed to review courses submitted for publishing. Platform admins only.")
    @GetMapping("/users/moderators")
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getModeratorUsers(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(adminService.getModeratorUsers(pageable), ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUriString()),
                "Moderators retrieved successfully"));
    }

    @Operation(
            summary = "Get system admin users",
            description = "Retrieves a paginated list of users with global system administrator privileges. " +
                    "These users have platform-wide administrative access."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "System admin users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @GetMapping("/users/system-admins")
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getSystemAdminUsers(
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Getting system admin users");
        var systemAdmins = adminService.getSystemAdminUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(systemAdmins, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "System admin users retrieved successfully"
        ));
    }

    @Operation(
            summary = "Get organisation admin users",
            description = "Retrieves a paginated list of users with organisation administrator privileges. " +
                    "These users have administrative access within specific organisational contexts."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation admin users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @GetMapping("/users/organisation-admins")
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getOrganizationAdminUsers(
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Getting organisation admin users");
        var orgAdmins = adminService.getOrganizationAdminUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(orgAdmins, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Organisation admin users retrieved successfully"
        ));
    }

    @Operation(
            summary = "Get users eligible for admin promotion",
            description = "Retrieves a paginated list of users who can be promoted to administrator roles. " +
                    "Excludes users who already have administrative privileges. Supports search by name or email: " +
                    "`search` is served only by the people search index (typo-tolerant, relevance-ordered); with " +
                    "search or the index's reads off, or the engine down, it answers 503 (\"Search is unavailable\"). " +
                    "Without `search` the full eligible list is paged from the database."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Eligible users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @GetMapping("/users/eligible")
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getAdminEligibleUsers(
            @Parameter(description = "Optional search term to filter users by name or email")
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {

        // Never log the term itself: it is typically a person's name or email address.
        log.debug("Getting admin eligible users (search length {})", search == null ? 0 : search.length());
        var eligibleUsers = adminService.getAdminEligibleUsers(search, pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(eligibleUsers, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Eligible users retrieved successfully"
        ));
    }

    // ================================
    // ADMIN DASHBOARD AND STATISTICS
    // ================================

    @Operation(
            summary = "Get admin dashboard statistics",
            description = "Retrieves comprehensive statistics for the admin dashboard including user metrics, " +
                    "organisation metrics, content metrics, system performance, and admin-specific data."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard statistics retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @GetMapping("/dashboard/statistics")
    public ResponseEntity<ApiResponse<AdminDashboardStatsDTO>> getDashboardStatistics() {
        log.debug("Getting admin dashboard statistics");
        AdminDashboardStatsDTO stats = adminService.getDashboardStatistics();
        return ResponseEntity.ok(ApiResponse.success(stats, "Dashboard statistics retrieved successfully"));
    }

    @Operation(
            summary = "Get admin dashboard activity feed",
            description = "Retrieves a paginated list of recent administrative actions captured by the request audit trail."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard activity retrieved successfully")
    @GetMapping("/dashboard/activity-feed")
    public ResponseEntity<ApiResponse<PagedDTO<AdminActivityEventDTO>>> getDashboardActivity(
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Getting admin dashboard activity feed with pagination: {}", pageable);
        Page<AdminActivityEventDTO> activity = adminService.getDashboardActivity(pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(activity, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Dashboard activity retrieved successfully"
        ));
    }

    @Operation(
            summary = "Get a user-specific admin activity feed",
            description = "Retrieves request audit events where the selected user was the actor, the target, or both. " +
                    "Target events are derived from user, profile, organisation, and branch UUIDs seen in request paths or query strings."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User activity retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    @GetMapping("/users/{uuid}/activity-feed")
    public ResponseEntity<ApiResponse<PagedDTO<AdminUserActivityEventDTO>>> getUserActivity(
            @Parameter(description = "UUID of the user dossier to inspect", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Audit scope to return", schema = @Schema(allowableValues = {"actor", "target", "all"}))
            @RequestParam(defaultValue = "all") String scope,
            @Parameter(description = "Optional endpoint category filter")
            @RequestParam(required = false) String category,
            @Parameter(description = "Optional comma-separated related profile UUIDs resolved by the caller")
            @RequestParam(name = "target_uuids", required = false) String targetUuids,
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Getting activity feed for user {} with scope {}, category {}, pagination {}", uuid, scope, category, pageable);
        Page<AdminUserActivityEventDTO> activity = adminService.getUserActivity(uuid, scope, category, targetUuids, pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(activity, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "User activity retrieved successfully"
        ));
    }

    // ================================
    // ADMIN USER VALIDATION
    // ================================

    @Operation(
            summary = "Check if user is admin",
            description = "Checks whether a specific user has any type of administrative privileges. " +
                    "Returns true if the user has either system admin or organisation admin roles."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Admin status check completed")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    @GetMapping("/users/{uuid}/is-admin")
    public ResponseEntity<ApiResponse<Boolean>> isUserAdmin(
            @Parameter(description = "UUID of the user to check for admin privileges",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {

        log.debug("Checking admin status for user: {}", uuid);
        boolean isAdmin = adminService.isAdmin(uuid);
        return ResponseEntity.ok(ApiResponse.success(isAdmin,
                isAdmin ? "User has admin privileges" : "User does not have admin privileges"));
    }

    @Operation(
            summary = "Check if user is system admin",
            description = "Checks whether a specific user has system administrator privileges. " +
                    "System admins have platform-wide administrative access."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "System admin status check completed")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    @GetMapping("/users/{uuid}/is-system-admin")
    public ResponseEntity<ApiResponse<Boolean>> isUserSystemAdmin(
            @Parameter(description = "UUID of the user to check for system admin privileges",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {

        log.debug("Checking system admin status for user: {}", uuid);
        boolean isSystemAdmin = adminService.isSystemAdmin(uuid);
        return ResponseEntity.ok(ApiResponse.success(isSystemAdmin,
                isSystemAdmin ? "User is a system admin" : "User is not a system admin"));
    }

    // ================================
    // ORGANIZATION VERIFICATION MANAGEMENT
    // ================================

    @Operation(
            summary = "Get pending organisation approvals",
            description = "Retrieves a paginated list of organisations that are awaiting admin verification. " +
                    "Results include organisations where the admin_verified flag is false or not yet set. " +
                    "`q` optionally narrows the queue: over name, slug, location and description, served only by " +
                    "the organisations search index (503 \"Search is unavailable\" when search cannot answer)."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Pending organisations retrieved successfully")
    @GetMapping("/organisations/pending")
    public ResponseEntity<ApiResponse<PagedDTO<OrganisationDTO>>> getPendingOrganisations(
            @Parameter(description = "Optional free-text search over the pending organisations")
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable) {

        log.debug("Fetching pending organisations for approval with pagination: {}", pageable);
        Page<OrganisationDTO> pendingOrganisations = organisationService.getUnverifiedOrganisations(q, pageable);
        return ResponseEntity.ok(ApiResponse.success(
                PagedDTO.from(pendingOrganisations, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Pending organisations retrieved successfully"
        ));
    }

    @Operation(
            summary = "Moderate organisation verification",
            description = "Handles organisation approval workflows using a single endpoint. " +
                    "Supports approving, rejecting, or revoking admin verification status."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation moderation completed successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid moderation action supplied")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @PostMapping("/organisations/{uuid}/moderate")
    public ResponseEntity<ApiResponse<OrganisationDTO>> moderateOrganisation(
            @Parameter(description = "UUID of the organisation to moderate. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Moderation action to perform",
                    schema = @Schema(allowableValues = {"approve", "reject", "revoke"}), required = true)
            @RequestParam("action") String action,
            @Parameter(description = "Optional reason for the chosen moderation action")
            @RequestParam(required = false) String reason) {

        String normalizedAction = action.toLowerCase();
        log.info("Admin moderating organisation {} with action '{}' and reason: {}", uuid, normalizedAction, reason);

        OrganisationDTO organisationDTO;
        String message;

        switch (normalizedAction) {
            case "approve" -> {
                organisationDTO = organisationService.verifyOrganisation(uuid, reason);
                message = "Organisation approved successfully";
            }
            case "reject" -> {
                organisationDTO = organisationService.unverifyOrganisation(uuid, reason);
                message = "Organisation rejected successfully";
            }
            case "revoke" -> {
                organisationDTO = organisationService.unverifyOrganisation(uuid, reason);
                message = "Organisation verification revoked";
            }
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported moderation action: " + action + ". Allowed values: approve, reject, revoke"
            );
        }

        return ResponseEntity.ok(ApiResponse.success(organisationDTO, message));
    }

    @Operation(
            summary = "Review an organisation application and its documents",
            operationId = "reviewOrganisation",
            description = "Records a decision per document (approve, reject or request_changes, with a note) and the "
                    + "overall decision in one call. approve: refused (409) while any document needs changes; pending "
                    + "documents are approved, the organisation is verified and its admins approved. reject: the "
                    + "admins' organisation_user application becomes REJECTED with the reason. request_changes: needs "
                    + "at least one document marked request_changes; the application becomes CHANGES_REQUESTED, and "
                    + "the organisation replaces the flagged documents (POST /api/v1/organisations/{uuid}/documents/"
                    + "{documentUuid}/replace) and resubmits (POST /api/v1/onboarding/organisation_user/submit). "
                    + "reject and request_changes need a reason and are refused (409) for an approved organisation; "
                    + "use moderate?action=revoke for that."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review recorded")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Missing reason or note, unknown document, or no document marked for changes")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a platform admin, or reviewing an organisation you belong to")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Approving while documents need changes, or rejecting an approved organisation")
    @PostMapping("/organisations/{uuid}/review")
    public ResponseEntity<ApiResponse<OrganisationReviewResultDTO>> reviewOrganisation(
            @Parameter(description = "UUID of the organisation to review", required = true)
            @PathVariable UUID uuid,
            @Valid @RequestBody OrganisationReviewRequestDTO request) {
        OrganisationReviewResultDTO result = organisationReviewService.review(uuid, request);
        return ResponseEntity.ok(ApiResponse.success(result, "Organisation review recorded"));
    }

    @Operation(
            summary = "Check if organisation is verified",
            description = "Checks whether a specific organisation has been verified by an admin. " +
                    "Returns true if the organisation has admin verification status."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Verification status check completed")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @GetMapping("/organisations/{uuid}/verification-status")
    public ResponseEntity<ApiResponse<Boolean>> isOrganisationVerified(
            @Parameter(description = "UUID of the organisation to check verification status for.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {

        log.debug("Checking verification status for organisation: {}", uuid);
        boolean isVerified = organisationService.isOrganisationVerified(uuid);
        return ResponseEntity.ok(ApiResponse.success(isVerified,
                isVerified ? "Organisation is verified" : "Organisation is not verified"));
    }

    // ================================
    // INSTRUCTOR VERIFICATION MANAGEMENT
    // ================================

    @Operation(
            summary = "Verify an instructor",
            description = "Verifies/approves an instructor by setting the admin_verified flag to true. " +
                    "Only system administrators can perform this operation. Verified instructors gain access to " +
                    "additional platform features and display verification badges."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Instructor verified successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Instructor not found")
    @PostMapping("/instructors/{uuid}/verify")
    public ResponseEntity<ApiResponse<InstructorDTO>> verifyInstructor(
            @Parameter(description = "UUID of the instructor to verify. Must be an existing instructor identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Optional reason for verification")
            @RequestParam(required = false) String reason) {

        log.info("Admin verifying instructor {} for reason: {}", uuid, reason);
        InstructorDTO verified = instructorManagementService.verifyInstructor(uuid, reason);
        return ResponseEntity.ok(ApiResponse.success(verified, "Instructor verified successfully"));
    }

    @Operation(
            summary = "Remove verification from an instructor",
            description = "Removes verification from an instructor by setting the admin_verified flag to false. " +
                    "Only system administrators can perform this operation. This may revoke access to certain platform features."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Instructor verification removed successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient privileges - system admin required")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Instructor not found")
    @PostMapping("/instructors/{uuid}/unverify")
    public ResponseEntity<ApiResponse<InstructorDTO>> unverifyInstructor(
            @Parameter(description = "UUID of the instructor to remove verification from. Must be an existing instructor identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Optional reason for removing verification")
            @RequestParam(required = false) String reason) {

        log.info("Admin removing verification from instructor {} for reason: {}", uuid, reason);
        InstructorDTO unverified = instructorManagementService.unverifyInstructor(uuid, reason);
        return ResponseEntity.ok(ApiResponse.success(unverified, "Instructor verification removed successfully"));
    }

    @Operation(
            summary = "Check if instructor is verified",
            description = "Checks whether a specific instructor has been verified by an admin. " +
                    "Returns true if the instructor has admin verification status."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Verification status check completed")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Instructor not found")
    @GetMapping("/instructors/{uuid}/verification-status")
    public ResponseEntity<ApiResponse<Boolean>> isInstructorVerified(
            @Parameter(description = "UUID of the instructor to check verification status for.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {

        log.debug("Checking verification status for instructor: {}", uuid);
        boolean isVerified = instructorManagementService.isInstructorVerified(uuid);
        return ResponseEntity.ok(ApiResponse.success(isVerified,
                isVerified ? "Instructor is verified" : "Instructor is not verified"));
    }
}
