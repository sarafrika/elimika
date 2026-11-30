package apps.sarafrika.elimika.tenancy.controller;

import apps.sarafrika.elimika.shared.dto.ApiResponse;
import apps.sarafrika.elimika.shared.dto.PagedDTO;
import apps.sarafrika.elimika.shared.storage.service.CredentialsDocumentUploadRequest;
import apps.sarafrika.elimika.shared.storage.service.MediaServeService;
import apps.sarafrika.elimika.shared.storage.service.ProfileDocumentUploadResult;
import apps.sarafrika.elimika.shared.storage.service.ProfileDocumentUploadService;
import apps.sarafrika.elimika.shared.storage.service.ProfileDocumentUploadService.ProfileDocumentOwner;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDashboardStatsDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDocumentDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationDTO;
import apps.sarafrika.elimika.tenancy.dto.SetOrganisationUserDomainRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.TrainingBranchDTO;
import apps.sarafrika.elimika.tenancy.dto.UserDTO;
import apps.sarafrika.elimika.tenancy.services.OrganisationDocumentService;
import apps.sarafrika.elimika.tenancy.services.OrganisationService;
import apps.sarafrika.elimika.tenancy.services.TrainingBranchService;
import apps.sarafrika.elimika.tenancy.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("api/v1/organisations")
@RequiredArgsConstructor
@Tag(name = "Organisations API", description = "Complete organisation management including users and training branches within organisational hierarchy")
class OrganisationController {

    /**
     * Everything under {@code /{uuid}} acts on one named organisation, so it is authorised against
     * that organisation and nothing else: a manager of organisation A must not be able to read or
     * change organisation B simply by putting B's UUID in the path.
     * <p>
     * Which of the two applies is decided by the payload, not by whether the verb reads or writes.
     * The routes that hand back {@link UserDTO} — the organisation roster and the branch rosters,
     * plain and domain-filtered — carry email, phone number, date of birth, username and Keycloak id
     * for every row, so they take {@link #MANAGE_ORGANISATION}. {@link #READ_ORGANISATION} is
     * satisfied by any membership mapping at all, active or not and of any domain, which on those
     * routes would let one student page every classmate's and every teacher's contact details; the
     * domain-filtered form would not even require knowing a UUID first. Nothing in the product loses
     * out: every caller of them is the organisation dashboard, which only a manager reaches.
     */
    private static final String READ_ORGANISATION = "@organisationSecurityService.canReadOrganisation(#uuid)";
    private static final String MANAGE_ORGANISATION = "@organisationSecurityService.canManageOrganisation(#uuid)";

    private final OrganisationService organisationService;
    private final UserService userService;
    private final TrainingBranchService trainingBranchService;
    private final OrganisationDocumentService organisationDocumentService;
    private final ProfileDocumentUploadService profileDocumentUploadService;
    private final MediaServeService mediaServeService;

    // ================================
    // CORE ORGANISATION MANAGEMENT
    // ================================

    @Operation(summary = "Create a new organisation")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Organisation created successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data")
    @PostMapping
    public ResponseEntity<ApiResponse<OrganisationDTO>> createOrganisation(
            @Valid @RequestBody OrganisationDTO organisationDTO) {
        OrganisationDTO created = organisationService.createOrganisation(organisationDTO);
        return ResponseEntity.status(201).body(ApiResponse.success(created, "Organisation created successfully"));
    }

    @Operation(summary = "Get an organisation by UUID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @GetMapping("/{uuid}")
    public ResponseEntity<ApiResponse<OrganisationDTO>> getOrganisationByUuid(
            @Parameter(description = "UUID of the organisation to retrieve. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {
        OrganisationDTO organisation = organisationService.getOrganisationByUuid(uuid);
        return ResponseEntity.ok(ApiResponse.success(organisation, "Organisation retrieved successfully"));
    }

    @Operation(summary = "Get all organisations")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisations retrieved successfully")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedDTO<OrganisationDTO>>> getAllOrganisations(Pageable pageable) {
        Page<OrganisationDTO> organisations = organisationService.getAllOrganisations(pageable);
        return ResponseEntity.ok(ApiResponse.success(PagedDTO.from(organisations, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Organisations retrieved successfully"));
    }

    @Operation(summary = "Update an organisation by UUID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation updated successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data")
    @PutMapping("/{uuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<OrganisationDTO>> updateOrganisation(
            @Parameter(description = "UUID of the organisation to update. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Valid @RequestBody OrganisationDTO organisationDTO) {
        OrganisationDTO updated = organisationService.updateOrganisation(uuid, organisationDTO);
        return ResponseEntity.ok(ApiResponse.success(updated, "Organisation updated successfully"));
    }

    // ================================
    // ORGANISATION VERIFICATION
    // ================================

    @Operation(summary = "Submit an organisation for admin verification",
            description = "Called by the organisation itself. Records the verification request timestamp so the " +
                    "organisation can show an 'awaiting review' state and admins get a request queue. " +
                    "No-op when the organisation is already verified.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Verification requested successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @PostMapping("/{uuid}/request-verification")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<OrganisationDTO>> requestOrganisationVerification(
            @Parameter(description = "UUID of the organisation submitting itself for verification.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {
        OrganisationDTO organisation = organisationService.requestOrganisationVerification(uuid);
        return ResponseEntity.ok(ApiResponse.success(organisation, "Organisation submitted for verification"));
    }

    // Admin approve/reject/revoke is intentionally NOT duplicated here: use the consolidated
    // POST /api/v1/admin/organisations/{uuid}/moderate?action=approve|reject|revoke (AdminController).

    @Operation(summary = "Delete an organisation by UUID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation deleted successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @DeleteMapping("/{uuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<Void>> deleteOrganisation(
            @Parameter(description = "UUID of the organisation to delete. This will soft-delete the organisation and all user relationships.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {
        organisationService.deleteOrganisation(uuid);
        return ResponseEntity.ok(ApiResponse.success(null, "Organisation deleted successfully"));
    }

    @Operation(summary = "Search organisations",
            description = "Fetches a paginated list of organisations based on optional filters. " +
                    "Supports pagination and sorting. Available filters include:\n" +
                    "- `name` - Filter by organisation name (exact match; use `q` for text search)\n" +
                    "- `active` - Filter by active status (true/false)\n" +
                    "- `admin_verified` - Filter by verification status (true/false)\n" +
                    "- `country` - Filter by country\n" +
                    "- `location` - Filter by location\n\n" +
                    "Examples:\n" +
                    "- `/search?admin_verified=true` - Get verified organisations\n" +
                    "- `/search?admin_verified=false` - Get unverified organisations\n" +
                    "- `/search?active=true&admin_verified=true` - Get active verified organisations\n\n" +
                    "`q` - optional free-text search over name, slug, location and description (typo-tolerant, " +
                    "relevance-ordered), served only by the organisations search index: with search or the " +
                    "index's reads off, or the engine down, `q` answers 503 (\"Search is unavailable\"). With `q`, callers other than platform " +
                    "administrators only find active, verified organisations, and the other parameters filter " +
                    "on `active`, `admin_verified`, `country`, `uuid` and `created_at`; `sort` accepts `name` " +
                    "and `created_at`. Without `q` the endpoint behaves exactly as before.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "Paginated list of organisations matching the search criteria")
    @GetMapping("search")
    public ResponseEntity<ApiResponse<PagedDTO<OrganisationDTO>>> search(
            @Parameter(
                    description = "Optional search parameters for filtering",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
                    explode = Explode.TRUE
            )
            @RequestParam() Map<String, String> searchParams,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PagedDTO.from(organisationService.search(searchParams, pageable), ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Organisations search successful"));
    }

    // ================================
    // ORGANISATION USERS MANAGEMENT
    // ================================

    @Operation(summary = "Get users by organisation ID",
            description = "Pages the organisation's active members. `q` optionally narrows them: " +
                    "organisation managers match on full, first and last name and email (a `q` containing `@` " +
                    "matches one address exactly, case-insensitively); platform administrators may also match " +
                    "username and user number. `q` is served only by the " +
                    "people search index: typo-tolerant and relevance-ordered, and `sort` accepts `full_name` " +
                    "and `created_at`; with search or the index's reads off, or the engine down, it answers 503 " +
                    "(\"Search is unavailable\"). Without `q` the members are paged from the database.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Users retrieved successfully")
    @GetMapping("/{uuid}/users")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<PagedDTO<UserDTO>>> getUsersByOrganisation(
            @Parameter(description = "UUID of the organisation to get users for. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Optional free-text name search over the organisation's members")
            @RequestParam(required = false) String q,
            Pageable pageable) {
        Page<UserDTO> users = userService.getUsersByOrganisation(uuid, q, pageable);
        return ResponseEntity.ok(ApiResponse.success(PagedDTO.from(users, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Users retrieved successfully"));
    }

    @Operation(
            summary = "Get users by organisation and domain",
            description = "Retrieves all users in the organisation filtered by their role/domain. " +
                    "This endpoint is useful for getting all instructors, students, or admins within an organisation."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Filtered users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid domain name")
    @GetMapping("/{uuid}/users/domain/{domainName}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<List<UserDTO>>> getUsersByOrganisationAndDomain(
            @Parameter(description = "UUID of the organisation to get users for. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Domain name to filter users by. Valid values: 'student', 'instructor', 'admin', 'organisation_user'",
                    example = "instructor", required = true)
            @PathVariable String domainName) {
        List<UserDTO> users = userService.getUsersByOrganisationAndDomain(uuid, domainName);
        return ResponseEntity.ok(ApiResponse.success(users, "Users retrieved successfully"));
    }

    /**
     * Org-scoped domains a member may be assigned via this endpoint.
     * Deliberately excludes platform-only domains such as {@code course_creator} and {@code parent}.
     */
    private static final Set<String> ORG_SCOPED_DOMAINS =
            Set.of("organisation_user", "admin", "instructor", "student");

    @Operation(
            summary = "Set/replace an organisation member's org-scoped domain (role)",
            description = "Upserts the member's org-scoped domain mapping for this organisation. " +
                    "If the user already has an active mapping in the organisation, their role/branch is updated; " +
                    "otherwise a new mapping is created. Valid domains: " +
                    "'organisation_user', 'admin', 'instructor', 'student'."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Member domain updated successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid domain name")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation or user not found")
    @PutMapping("/{uuid}/users/{userUuid}/domain")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<UserDTO>> setOrganisationUserDomain(
            @Parameter(description = "UUID of the organisation the member belongs to. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the member whose org-scoped domain is being set. Must be an existing user.",
                    example = "550e8400-e29b-41d4-a716-446655440003", required = true)
            @PathVariable UUID userUuid,
            @Valid @RequestBody SetOrganisationUserDomainRequestDTO request) {

        String domainName = request.domainName() == null ? null : request.domainName().trim();
        if (domainName == null || !ORG_SCOPED_DOMAINS.contains(domainName)) {
            throw new IllegalArgumentException(
                    "Invalid domain_name. Must be one of: organisation_user, admin, instructor, student");
        }

        UserDTO updated = userService.assignUserToOrganisation(userUuid, uuid, domainName, request.branchUuid());
        return ResponseEntity.ok(ApiResponse.success(updated, "Member domain updated successfully"));
    }

    // ================================
    // TRAINING BRANCHES MANAGEMENT
    // ================================

    @Operation(summary = "Create a new training branch within organisation")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Training branch created successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data")
    @PostMapping("/{uuid}/training-branches")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<TrainingBranchDTO>> createTrainingBranch(
            @Parameter(description = "UUID of the organisation to create the training branch in. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Valid @RequestBody TrainingBranchDTO trainingBranchDTO) {
        TrainingBranchDTO branchWithOrgUuid = new TrainingBranchDTO(
                trainingBranchDTO.uuid(),
                uuid,
                trainingBranchDTO.branchName(),
                trainingBranchDTO.address(),
                trainingBranchDTO.latitude(),
                trainingBranchDTO.longitude(),
                trainingBranchDTO.pocName(),
                trainingBranchDTO.pocEmail(),
                trainingBranchDTO.pocTelephone(),
                trainingBranchDTO.active(),
                null, null
        );
        TrainingBranchDTO created = trainingBranchService.createTrainingBranch(branchWithOrgUuid);
        return ResponseEntity.status(201).body(ApiResponse.success(created, "Training branch created successfully"));
    }

    @Operation(summary = "Get organisation-scoped dashboard statistics",
            description = "Returns statistics limited strictly to the given organisation — its members, " +
                    "students, instructors, administrators and training branches. Never platform-wide.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Organisation statistics retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @GetMapping("/{uuid}/statistics")
    @PreAuthorize(READ_ORGANISATION)
    public ResponseEntity<ApiResponse<OrganisationDashboardStatsDTO>> getOrganisationStatistics(
            @Parameter(description = "UUID of the organisation to get statistics for. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid) {
        // Validate the organisation exists (throws 404 if not).
        organisationService.getOrganisationByUuid(uuid);

        long totalMembers = userService.getUsersByOrganisation(uuid, Pageable.ofSize(1)).getTotalElements();
        long totalStudents = userService.getUsersByOrganisationAndDomain(uuid, "student").size();
        long totalInstructors = userService.getUsersByOrganisationAndDomain(uuid, "instructor").size();
        long totalAdmins = userService.getUsersByOrganisationAndDomain(uuid, "organisation_user").size();
        long totalBranches = trainingBranchService.getTrainingBranchesByOrganisation(uuid, Pageable.ofSize(1)).getTotalElements();

        OrganisationDashboardStatsDTO stats = new OrganisationDashboardStatsDTO(
                java.time.LocalDateTime.now(),
                uuid,
                totalMembers,
                totalStudents,
                totalInstructors,
                totalAdmins,
                totalBranches
        );
        return ResponseEntity.ok(ApiResponse.success(stats, "Organisation statistics retrieved successfully"));
    }

    @Operation(summary = "Get training branches by organisation UUID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Training branches retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Organisation not found")
    @GetMapping("/{uuid}/training-branches")
    @PreAuthorize(READ_ORGANISATION)
    public ResponseEntity<ApiResponse<PagedDTO<TrainingBranchDTO>>> getTrainingBranchesByOrganisation(
            @Parameter(description = "UUID of the organisation to get training branches for. Must be an existing organisation identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            Pageable pageable) {
        Page<TrainingBranchDTO> trainingBranches = trainingBranchService.getTrainingBranchesByOrganisation(uuid, pageable);
        return ResponseEntity.ok(ApiResponse.success(PagedDTO.from(trainingBranches, ServletUriComponentsBuilder
                        .fromCurrentRequestUri()
                        .build()
                        .toUriString()),
                "Training branches retrieved successfully"));
    }

    @Operation(summary = "Get a training branch by UUID within organisation")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Training branch retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch not found")
    @GetMapping("/{uuid}/training-branches/{branchUuid}")
    @PreAuthorize(READ_ORGANISATION)
    public ResponseEntity<ApiResponse<TrainingBranchDTO>> getTrainingBranchByUuid(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to retrieve. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        TrainingBranchDTO trainingBranch = trainingBranchService.getTrainingBranchByUuid(branchUuid);
        return ResponseEntity.ok(ApiResponse.success(trainingBranch, "Training branch retrieved successfully"));
    }

    @Operation(summary = "Update a training branch by UUID within organisation")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Training branch updated successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data")
    @PutMapping("/{uuid}/training-branches/{branchUuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<TrainingBranchDTO>> updateTrainingBranch(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to update. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid,
            @Valid @RequestBody TrainingBranchDTO trainingBranchDTO) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        TrainingBranchDTO updated = trainingBranchService.updateTrainingBranch(branchUuid, trainingBranchDTO);
        return ResponseEntity.ok(ApiResponse.success(updated, "Training branch updated successfully"));
    }

    @Operation(summary = "Delete a training branch by UUID within organisation")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Training branch deleted successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch not found")
    @DeleteMapping("/{uuid}/training-branches/{branchUuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<Void>> deleteTrainingBranch(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to delete. This will soft-delete the branch and remove all user assignments.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        trainingBranchService.deleteTrainingBranch(branchUuid);
        return ResponseEntity.ok(ApiResponse.success(null, "Training branch deleted successfully"));
    }

    @Operation(
            summary = "Get users assigned to training branch",
            description = "Retrieves all users that are assigned to a specific training branch within the organisation. " +
                    "This includes users with any role/domain within the branch."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Branch users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch not found")
    @GetMapping("/{uuid}/training-branches/{branchUuid}/users")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<List<UserDTO>>> getBranchUsers(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to get users for. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        List<UserDTO> users = trainingBranchService.getBranchUsers(branchUuid);
        return ResponseEntity.ok(ApiResponse.success(users, "Branch users retrieved successfully"));
    }

    @Operation(
            summary = "Get users by training branch and domain",
            description = "Retrieves all users in the training branch filtered by their role/domain. " +
                    "This endpoint is useful for getting all instructors, students, or admins within a specific branch."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Filtered branch users retrieved successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid domain name")
    @GetMapping("/{uuid}/training-branches/{branchUuid}/users/domain/{domainName}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<List<UserDTO>>> getBranchUsersByDomain(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to get users for. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid,
            @Parameter(description = "Domain name to filter users by. Valid values: 'student', 'instructor', 'admin', 'organisation_user'",
                    example = "student", required = true)
            @PathVariable String domainName) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        List<UserDTO> users = trainingBranchService.getBranchUsersByDomain(branchUuid, domainName);
        return ResponseEntity.ok(ApiResponse.success(users, "Branch users retrieved successfully"));
    }

    @Operation(
            summary = "Assign user to training branch",
            description = "Assigns a user to a specific training branch with a defined role. " +
                    "If the user is not already in the parent organisation, creates organisation membership first. " +
                    "If the user is already in the organisation, updates their branch assignment."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User assigned to branch successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch or user not found")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid domain name")
    @PostMapping("/{uuid}/training-branches/{branchUuid}/users/{userUuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<Void>> assignUserToBranch(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to assign the user to. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid,
            @Parameter(description = "UUID of the user to assign to the training branch. Must be an existing user.",
                    example = "550e8400-e29b-41d4-a716-446655440003", required = true)
            @PathVariable UUID userUuid,
            @Parameter(description = "Role/domain name for the user in this branch. Valid values: 'student', 'instructor', 'admin', 'organisation_user'",
                    example = "student", required = true)
            @RequestParam("domain_name") String domainName) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        trainingBranchService.assignUserToBranch(branchUuid, userUuid, domainName);
        return ResponseEntity.ok(ApiResponse.success(null, "User assigned to branch successfully"));
    }

    @Operation(
            summary = "Remove user from training branch",
            description = "Removes a user from a training branch. " +
                    "The user remains in the parent organisation but loses branch-specific assignment."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User removed from branch successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Training branch or user not found, or user not assigned to branch")
    @DeleteMapping("/{uuid}/training-branches/{branchUuid}/users/{userUuid}")
    @PreAuthorize(MANAGE_ORGANISATION)
    public ResponseEntity<ApiResponse<Void>> removeUserFromBranch(
            @Parameter(description = "UUID of the organisation that owns the training branch. Must be an existing organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440001", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the training branch to remove the user from. Must be a branch within the specified organisation.",
                    example = "550e8400-e29b-41d4-a716-446655440002", required = true)
            @PathVariable UUID branchUuid,
            @Parameter(description = "UUID of the user to remove from the training branch. Must be currently assigned to the branch.",
                    example = "550e8400-e29b-41d4-a716-446655440003", required = true)
            @PathVariable UUID userUuid) {
        trainingBranchService.requireBranchInOrganisation(uuid, branchUuid);
        trainingBranchService.removeUserFromBranch(branchUuid, userUuid);
        return ResponseEntity.ok(ApiResponse.success(null, "User removed from branch successfully"));
    }

    // ================================
    // VALIDATION DOCUMENTS
    // ================================

    @Operation(summary = "Upload an organisation validation document",
            description = "Stores a registration certificate, licence or authorising letter against the "
                    + "organisation and queues it for review. Document types come from "
                    + "GET /api/v1/document-types?applies_to=ORGANISATION.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Document uploaded successfully")
    @PreAuthorize(MANAGE_ORGANISATION)
    @PostMapping(value = "/{uuid}/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<OrganisationDocumentDTO>> uploadOrganisationDocument(
            @Parameter(description = "UUID of the organisation the document belongs to", required = true)
            @PathVariable UUID uuid,
            @RequestParam("file") MultipartFile file,
            @RequestParam("document_type_uuid") UUID documentTypeUuid,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "expiry_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate) {

        ProfileDocumentUploadResult upload = profileDocumentUploadService.upload(
                new CredentialsDocumentUploadRequest(
                        ProfileDocumentOwner.ORGANISATION,
                        uuid,
                        file,
                        documentTypeUuid,
                        title,
                        description,
                        null,
                        null,
                        null,
                        expiryDate
                )
        );

        OrganisationDocumentDTO requestDto = new OrganisationDocumentDTO(
                null,
                upload.ownerUuid(),
                upload.documentTypeUuid(),
                upload.originalFilename(),
                upload.storedFilename(),
                upload.filePath(),
                upload.fileSizeBytes(),
                upload.mimeType(),
                upload.resolvedTitle(),
                upload.description(),
                null,
                null,
                null,
                upload.expiryDate(),
                null,
                null,
                null,
                null,
                null,
                null
        );

        OrganisationDocumentDTO created = organisationDocumentService.createOrganisationDocument(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Document uploaded successfully"));
    }

    @Operation(summary = "List organisation validation documents",
            description = "Oldest first, each with its review status (PENDING, APPROVED, REJECTED, CHANGES_REQUESTED), "
                    + "the reviewer's review_note and reviewed_at. Documents replaced by a re-upload (SUPERSEDED) are "
                    + "left out unless include_superseded=true.")
    @PreAuthorize(MANAGE_ORGANISATION)
    @GetMapping("/{uuid}/documents")
    public ResponseEntity<ApiResponse<List<OrganisationDocumentDTO>>> getOrganisationDocuments(
            @Parameter(description = "UUID of the organisation", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "Include documents replaced by a re-upload")
            @RequestParam(value = "include_superseded", defaultValue = "false") boolean includeSuperseded) {
        List<OrganisationDocumentDTO> documents = organisationDocumentService.getOrganisationDocuments(uuid, includeSuperseded);
        return ResponseEntity.ok(ApiResponse.success(documents, "Organisation documents retrieved successfully"));
    }

    @Operation(summary = "View an organisation validation document",
            description = "Streams the file inline so a browser shows a PDF or image instead of downloading it. "
                    + "For the organisation's managers and platform admins; works for any status, including "
                    + "SUPERSEDED. Each listed document carries this as view_url.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The file")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document or its file not found")
    @PreAuthorize(MANAGE_ORGANISATION)
    @GetMapping("/{uuid}/documents/{documentUuid}/view")
    public ResponseEntity<Resource> viewOrganisationDocument(
            @Parameter(description = "UUID of the organisation", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the document", required = true)
            @PathVariable UUID documentUuid) {
        return mediaServeService.serve(organisationDocumentService.requireDocumentFile(uuid, documentUuid));
    }

    @Operation(summary = "Re-upload a document the reviewer asked to change",
            description = "Only for a document with status CHANGES_REQUESTED, while the organisation is not yet "
                    + "approved (409 otherwise). The new file keeps the document's type, starts PENDING and records "
                    + "replaces_document_uuid; the flagged one becomes SUPERSEDED. Once no document needs changes, "
                    + "resubmit with POST /api/v1/onboarding/organisation_user/submit.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Replacement uploaded")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Document not flagged for changes, or organisation already approved")
    @PreAuthorize(MANAGE_ORGANISATION)
    @PostMapping(value = "/{uuid}/documents/{documentUuid}/replace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<OrganisationDocumentDTO>> replaceOrganisationDocument(
            @Parameter(description = "UUID of the organisation", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the document flagged for changes", required = true)
            @PathVariable UUID documentUuid,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "expiry_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate) {

        // Checked before the file is stored, so a refused replacement leaves no orphan file.
        UUID documentTypeUuid = organisationDocumentService.requireReplaceable(uuid, documentUuid);
        ProfileDocumentUploadResult upload = profileDocumentUploadService.upload(
                new CredentialsDocumentUploadRequest(ProfileDocumentOwner.ORGANISATION, uuid, file, documentTypeUuid,
                        title, description, null, null, null, expiryDate));

        OrganisationDocumentDTO replacement = new OrganisationDocumentDTO(null, upload.ownerUuid(),
                upload.documentTypeUuid(), upload.originalFilename(), upload.storedFilename(), upload.filePath(),
                upload.fileSizeBytes(), upload.mimeType(), upload.resolvedTitle(), upload.description(), null, null,
                null, upload.expiryDate(), null, null, null, null, null, null);
        OrganisationDocumentDTO created = organisationDocumentService.replaceOrganisationDocument(uuid, documentUuid, replacement);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Document replaced successfully"));
    }

    @Operation(summary = "Remove an organisation validation document")
    @PreAuthorize(MANAGE_ORGANISATION)
    @DeleteMapping("/{uuid}/documents/{documentUuid}")
    public ResponseEntity<ApiResponse<Void>> deleteOrganisationDocument(
            @Parameter(description = "UUID of the organisation", required = true)
            @PathVariable UUID uuid,
            @Parameter(description = "UUID of the document to remove", required = true)
            @PathVariable UUID documentUuid) {
        organisationDocumentService.deleteOrganisationDocument(uuid, documentUuid);
        return ResponseEntity.ok(ApiResponse.success(null, "Organisation document removed successfully"));
    }

}
