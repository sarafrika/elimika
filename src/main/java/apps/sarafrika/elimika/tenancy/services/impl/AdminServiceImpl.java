package apps.sarafrika.elimika.tenancy.services.impl;

import apps.sarafrika.elimika.shared.utils.enums.DomainApprovalStatus;
import apps.sarafrika.elimika.tenancy.services.DomainApprovalService;
import apps.sarafrika.elimika.authentication.spi.KeycloakAdminEventService;
import apps.sarafrika.elimika.authentication.spi.KeycloakAdminEventSummary;
import apps.sarafrika.elimika.coursecreator.spi.CourseCreatorLookupService;
import apps.sarafrika.elimika.instructor.spi.InstructorLookupService;
import apps.sarafrika.elimika.shared.spi.analytics.CommerceAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.CommerceAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.spi.analytics.CourseAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.CourseAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.spi.analytics.CourseCreatorAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.CourseCreatorAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.spi.analytics.InstructorAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.InstructorAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.spi.analytics.NotificationAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.NotificationAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.spi.analytics.TimetablingAnalyticsService;
import apps.sarafrika.elimika.shared.spi.analytics.TimetablingAnalyticsSnapshot;
import apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import apps.sarafrika.elimika.instructor.spi.InstructorManagementService;
import apps.sarafrika.elimika.tenancy.dto.AdminActivityEventDTO;
import apps.sarafrika.elimika.tenancy.search.PeopleSearchService;
import apps.sarafrika.elimika.tenancy.dto.AdminDashboardStatsDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminDomainAssignmentRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminCreateUserRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.AdminUserActivityEventDTO;
import apps.sarafrika.elimika.tenancy.dto.OrganisationUserCreateRequestDTO;
import apps.sarafrika.elimika.tenancy.dto.UserDTO;
import apps.sarafrika.elimika.tenancy.dto.DomainDTO;
import apps.sarafrika.elimika.tenancy.entity.User;
import apps.sarafrika.elimika.tenancy.entity.UserDomain;
import apps.sarafrika.elimika.tenancy.entity.UserDomainMapping;
import apps.sarafrika.elimika.tenancy.entity.UserOrganisationDomainMapping;
import apps.sarafrika.elimika.tenancy.repository.OrganisationRepository;
import apps.sarafrika.elimika.tenancy.repository.UserDomainMappingRepository;
import apps.sarafrika.elimika.tenancy.repository.UserDomainRepository;
import apps.sarafrika.elimika.tenancy.repository.UserOrganisationDomainMappingRepository;
import apps.sarafrika.elimika.tenancy.repository.UserRepository;
import apps.sarafrika.elimika.tenancy.services.AdminService;
import apps.sarafrika.elimika.tenancy.services.UserNumberService;
import apps.sarafrika.elimika.tenancy.services.UserService;
import apps.sarafrika.elimika.authentication.spi.KeycloakUserService;
import apps.sarafrika.elimika.shared.event.user.UserCreationEvent;
import apps.sarafrika.elimika.shared.tracking.entity.RequestAuditLog;
import apps.sarafrika.elimika.shared.tracking.repository.RequestAuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import apps.sarafrika.elimika.tenancy.util.UserSpecificationBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Implementation of AdminService for admin-specific operations
 *
 * @author Wilfred Njuguna
 * @version 1.0
 * @since 2024-12-01
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminServiceImpl implements AdminService {

    private static final ExecutorService DASHBOARD_REMOTE_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private final UserRepository userRepository;
    private final UserSpecificationBuilder userSpecificationBuilder;
    private final UserDomainRepository userDomainRepository;
    private final UserDomainMappingRepository userDomainMappingRepository;
    private final DomainApprovalService domainApprovalService;
    private final UserOrganisationDomainMappingRepository userOrganisationDomainMappingRepository;
    private final OrganisationRepository organisationRepository;
    private final UserService userService;
    private final UserNumberService userNumberService;
    private final InstructorManagementService instructorManagementService;
    private final InstructorLookupService instructorLookupService;
    private final CourseCreatorLookupService courseCreatorLookupService;
    private final CourseAnalyticsService courseAnalyticsService;
    private final TimetablingAnalyticsService timetablingAnalyticsService;
    private final CommerceAnalyticsService commerceAnalyticsService;
    private final NotificationAnalyticsService notificationAnalyticsService;
    private final InstructorAnalyticsService instructorAnalyticsService;
    private final CourseCreatorAnalyticsService courseCreatorAnalyticsService;
    private final KeycloakAdminEventService keycloakAdminEventService;
    private final RequestAuditLogRepository requestAuditLogRepository;
    private final MeterRegistry meterRegistry;
    private final KeycloakUserService keycloakUserService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final PeopleSearchService peopleSearchService;

    @Value("${app.keycloak.realm}")
    private String keycloakRealm;

    @Override
    @Transactional
    public UserDTO assignAdminDomain(UUID userUuid, AdminDomainAssignmentRequestDTO request) {
        log.info("Assigning admin domain {} to user {}", request.domainName(), userUuid);

        User user = findUserOrThrow(userUuid);
        UserDomain adminDomain = findDomainByNameOrThrow(request.domainName());

        // Validate domain is admin-type
        validateAdminDomain(request.domainName());

        // Check if user already has this domain
        boolean hasGlobalDomain = userDomainMappingRepository
                .existsByUserUuidAndUserDomainUuid(userUuid, adminDomain.getUuid());

        if (hasGlobalDomain) {
            throw new IllegalStateException("User already has " + request.domainName() + " domain assigned");
        }

        // A platform admin assigning the domain is itself the approval. A moderator is granted as a
        // moderator, never as an admin.
        domainApprovalService.grant(userUuid, "moderator".equals(request.domainName())
                ? apps.sarafrika.elimika.shared.utils.enums.UserDomain.moderator
                : apps.sarafrika.elimika.shared.utils.enums.UserDomain.admin);

        log.info("Successfully assigned {} domain to user {} for reason: {}",
                request.domainName(), userUuid, request.reason());

        return userService.getUserByUuid(userUuid);
    }

    @Override
    @Transactional
    public UserDTO removeAdminDomain(UUID userUuid, String domainName, String reason) {
        log.info("Removing admin domain {} from user {} for reason: {}", domainName, userUuid, reason);

        findUserOrThrow(userUuid); // Validate user exists
        UserDomain adminDomain = findDomainByNameOrThrow(domainName);

        // Validate domain is admin-type
        validateAdminDomain(domainName);

        // Find and remove global domain mapping
        List<UserDomainMapping> mappings = userDomainMappingRepository
                .findByUserUuidAndUserDomainUuid(userUuid, adminDomain.getUuid());

        if (mappings.isEmpty()) {
            throw new IllegalStateException("User does not have " + domainName + " domain assigned");
        }

        userDomainMappingRepository.deleteAll(mappings);

        log.info("Successfully removed {} domain from user {}", domainName, userUuid);
        return userService.getUserByUuid(userUuid);
    }

    @Override
    @Transactional
    public UserDTO createAdminUser(AdminCreateUserRequestDTO request) {
        String normalizedEmail = normalizeEmail(request.email());
        log.info("Creating admin user for email {}", normalizedEmail);

        ensureEmailAvailable(normalizedEmail, "Admin");

        User user = createLocalUser(
                request.firstName(),
                request.middleName(),
                request.lastName(),
                normalizedEmail,
                request.phoneNumber()
        );

        publishKeycloakCreation(user, request.firstName(), request.lastName(), normalizedEmail);
        AdminDomainAssignmentRequestDTO domainRequest = new AdminDomainAssignmentRequestDTO(
                "admin",
                "global",
                "Created via admin onboarding",
                null
        );
        assignAdminDomain(user.getUuid(), domainRequest);

        log.info("Successfully created admin user {} with UUID {}", normalizedEmail, user.getUuid());
        return userService.getUserByUuid(user.getUuid());
    }

    @Override
    @Transactional
    public UserDTO createOrganisationUser(UUID organisationUuid, OrganisationUserCreateRequestDTO request) {
        String normalizedEmail = normalizeEmail(request.email());
        log.info("Creating organisation user for email {} in organisation {}", normalizedEmail, organisationUuid);

        // Validate organisation exists
        organisationRepository.findByUuid(organisationUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found with UUID: " + organisationUuid));

        rejectDirectStudentCreation(request.domainName());
        UserDomain domain = findOrgSupportedDomain(request.domainName());

        ensureEmailAvailable(normalizedEmail, "Organisation user");
        User user = createLocalUser(
                request.firstName(),
                request.middleName(),
                request.lastName(),
                normalizedEmail,
                request.phoneNumber()
        );

        publishKeycloakCreation(user, request.firstName(), request.lastName(), normalizedEmail);

        // Assign organisation role (and optional branch)
        userService.assignUserToOrganisation(user.getUuid(), organisationUuid, domain.getDomainName(), request.branchUuid());

        log.info("Successfully created organisation user {} with UUID {} in organisation {}", normalizedEmail, user.getUuid(), organisationUuid);
        return userService.getUserByUuid(user.getUuid());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainDTO> getOrganisationSupportedDomains() {
        return userDomainRepository.findByOrgSupportedTrue().stream()
                .map(domain -> new DomainDTO(domain.getUuid(), domain.getDomainName()))
                .toList();
    }

    /**
     * Students may only ever arrive through an invitation they accept.
     * <p>
     * This path creates a Keycloak account and an active organisation affiliation
     * outright, which is a reasonable way to onboard staff an organisation employs but
     * not a learner: it would hand an organisation access to a person's learning without
     * that person ever agreeing to it. Staff domains are unaffected.
     */
    private void rejectDirectStudentCreation(String domainName) {
        if (domainName != null && "student".equalsIgnoreCase(domainName.trim())) {
            throw new IllegalArgumentException(
                    "Students cannot be created directly. Send them an invitation instead - "
                            + "POST /api/v1/organisations/{organisationUuid}/invitations - so they "
                            + "consent before any account or affiliation exists.");
        }
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void ensureEmailAvailable(String normalizedEmail, String context) {
        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(user -> {
            throw new IllegalStateException("User already exists locally. Provide the existing email to " + context.toLowerCase() + ".");
        });

        if (keycloakUserService.getUserByUsername(normalizedEmail, keycloakRealm).isPresent()) {
            throw new IllegalStateException("User already exists in Keycloak. Provide the existing email to " + context.toLowerCase() + ".");
        }
    }

    private User createLocalUser(String firstName, String middleName, String lastName, String email, String phoneNumber) {
        User user = new User();
        user.setFirstName(firstName);
        user.setMiddleName(middleName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setUsername(email);
        user.setUserNo(userNumberService.nextUserNo());
        user.setPhoneNumber(phoneNumber);
        user.setActive(true);
        return userRepository.save(user);
    }

    private void publishKeycloakCreation(User user, String firstName, String lastName, String email) {
        UserCreationEvent creationEvent = new UserCreationEvent(
                email,
                firstName,
                lastName,
                email,
                true,
                null,
                keycloakRealm,
                user.getUuid()
        );
        applicationEventPublisher.publishEvent(creationEvent);
    }

    private UserDomain findOrgSupportedDomain(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Domain name is required");
        }

        Optional<UserDomain> domain;
        try {
            UUID domainUuid = UUID.fromString(identifier);
            domain = userDomainRepository.findByUuidAndOrgSupportedTrue(domainUuid);
        } catch (IllegalArgumentException e) {
            domain = userDomainRepository.findByDomainNameAndOrgSupportedTrue(identifier);
        }

        return domain.orElseThrow(() -> new IllegalArgumentException("Unsupported organisation domain: " + identifier));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getAdminUsers(Map<String, String> filters, Pageable pageable) {
        log.debug("Getting admin users with filters: {}", filters);

        // Get all users with admin domain mappings
        List<UUID> adminUserUuids = new ArrayList<>();

        // Get global admin users
        List<UserDomainMapping> adminMappings = userDomainMappingRepository
                .findByUserDomainUuid(findDomainByNameOrThrow("admin").getUuid());
        adminMappings.forEach(mapping -> adminUserUuids.add(mapping.getUserUuid()));

        // Get organization admin users
        List<UserOrganisationDomainMapping> orgAdminMappings = userOrganisationDomainMappingRepository
                .findActiveByDomainName("organisation_user");
        orgAdminMappings.forEach(mapping -> adminUserUuids.add(mapping.getUserUuid()));

        return pageUsers(new LinkedHashSet<>(adminUserUuids), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getSystemAdminUsers(Pageable pageable) {
        log.debug("Getting system admin users");

        UserDomain adminDomain = findDomainByNameOrThrow("admin");
        List<UserDomainMapping> adminMappings = userDomainMappingRepository
                .findByUserDomainUuid(adminDomain.getUuid());

        Set<UUID> userUuids = adminMappings.stream()
                .map(UserDomainMapping::getUserUuid)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return pageUsers(userUuids, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getModeratorUsers(Pageable pageable) {
        UserDomain moderatorDomain = findDomainByNameOrThrow("moderator");
        Set<UUID> userUuids = userDomainMappingRepository.findByUserDomainUuid(moderatorDomain.getUuid()).stream()
                .map(UserDomainMapping::getUserUuid)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return pageUsers(userUuids, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getOrganizationAdminUsers(Pageable pageable) {
        log.debug("Getting organization admin users");

        List<UserOrganisationDomainMapping> orgAdminMappings = userOrganisationDomainMappingRepository
                .findActiveByDomainName("organisation_user");

        Set<UUID> userUuids = orgAdminMappings.stream()
                .map(UserOrganisationDomainMapping::getUserUuid)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return pageUsers(userUuids, pageable);
    }

    /**
     * Pages the given users in the database, ordered by the request's (allow-listed) sort or by id.
     */
    private Page<UserDTO> pageUsers(Set<UUID> userUuids, Pageable pageable) {
        if (userUuids.isEmpty()) {
            return Page.empty(pageable);
        }
        return userRepository.findByUuidIn(userUuids, withStableSort(pageable))
                .map(userService::toUserDTO);
    }

    private Pageable withStableSort(Pageable pageable) {
        if (pageable.isUnpaged()) {
            return pageable;
        }
        userSpecificationBuilder.validateSortProperties(pageable);
        return pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAdmin(UUID userUuid) {
        return isSystemAdmin(userUuid) || hasOrganizationAdminRole(userUuid);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSystemAdmin(UUID userUuid) {
        UserDomain adminDomain = userDomainRepository.findByDomainName("admin")
                .orElse(null);
        if (adminDomain == null) {
            return false;
        }

        return userDomainMappingRepository
                .existsByUserUuidAndUserDomainUuid(userUuid, adminDomain.getUuid());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStatsDTO getDashboardStatistics() {
        log.debug("Generating admin dashboard statistics");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime twentyFourHoursAgo = now.minusHours(24);
        LocalDateTime sevenDaysAgo = now.minusDays(7);

        // The Keycloak read is a remote HTTP call; overlap it with the database counts below.
        CompletableFuture<KeycloakAdminEventSummary> keycloakSummaryFuture = CompletableFuture.supplyAsync(
                keycloakAdminEventService::getAdminEventSummary, DASHBOARD_REMOTE_EXECUTOR);

        // Cross-module snapshots
        CourseAnalyticsSnapshot courseAnalytics = courseAnalyticsService.captureSnapshot();
        TimetablingAnalyticsSnapshot timetablingAnalytics = timetablingAnalyticsService.captureSnapshot();
        CommerceAnalyticsSnapshot commerceAnalytics = commerceAnalyticsService.captureSnapshot();
        NotificationAnalyticsSnapshot notificationAnalytics = notificationAnalyticsService.captureSnapshot();
        InstructorAnalyticsSnapshot instructorAnalytics = instructorAnalyticsService.captureSnapshot();
        CourseCreatorAnalyticsSnapshot courseCreatorAnalytics = courseCreatorAnalyticsService.captureSnapshot();

        // User metrics
        long totalUsers = userRepository.count();
        long suspendedUsers = userRepository.countByActiveFalse();
        long activeUsers24h = userRepository.countByLastModifiedDateAfter(twentyFourHoursAgo);
        long newRegistrations7d = userRepository.countByCreatedDateAfter(sevenDaysAgo);

        // Organization metrics
        long totalOrganizations = organisationRepository.countByDeletedFalse();
        long pendingApprovals = organisationRepository.countPendingApproval();
        long activeOrganizations = organisationRepository.countByActiveTrueAndDeletedFalse();
        long suspendedOrganizations = organisationRepository.countByActiveFalseAndDeletedFalse();

        // Admin metrics
        UserDomain adminDomain = userDomainRepository.findByDomainName("admin").orElse(null);
        long systemAdmins = adminDomain != null ?
                userDomainMappingRepository.countByUserDomainUuid(adminDomain.getUuid()) : 0;

        long organizationAdmins = userOrganisationDomainMappingRepository
                .countActiveByDomainName("organisation_user");

        long totalAdmins = systemAdmins + organizationAdmins;

        AdminDashboardStatsDTO.SystemPerformance systemPerformance = buildSystemPerformance();
        KeycloakAdminEventSummary keycloakAdminEventSummary = keycloakSummaryFuture.join();

        return new AdminDashboardStatsDTO(
                now,
                "HEALTHY",
                new AdminDashboardStatsDTO.UserMetrics(
                        totalUsers,
                        activeUsers24h,
                        newRegistrations7d,
                        suspendedUsers,
                        domainApprovalService.countWithStatus(DomainApprovalStatus.PENDING)
                ),
                new AdminDashboardStatsDTO.OrganizationMetrics(
                        totalOrganizations,
                        pendingApprovals,
                        activeOrganizations,
                        suspendedOrganizations
                ),
                new AdminDashboardStatsDTO.ContentMetrics(
                        courseAnalytics.totalCourses(),
                        courseAnalytics.inReviewCourses(),
                        0,
                        courseAnalytics.averageCourseProgress()
                ),
                systemPerformance,
                new AdminDashboardStatsDTO.AdminMetrics(
                        totalAdmins,
                        0, // activeAdminSessions - would need session tracking
                        keycloakAdminEventSummary.eventsLast24Hours(),
                        systemAdmins,
                        organizationAdmins
                ),
                new AdminDashboardStatsDTO.KeycloakAdminEventMetrics(
                        keycloakAdminEventSummary.eventsLast24Hours(),
                        keycloakAdminEventSummary.eventsLast7Days(),
                        keycloakAdminEventSummary.operationsLast24Hours(),
                        keycloakAdminEventSummary.resourceTypesLast24Hours()
                ),
                new AdminDashboardStatsDTO.LearningMetrics(
                        courseAnalytics.totalCourses(),
                        courseAnalytics.publishedCourses(),
                        courseAnalytics.inReviewCourses(),
                        courseAnalytics.draftCourses(),
                        courseAnalytics.archivedCourses(),
                        courseAnalytics.totalCourseEnrollments(),
                        courseAnalytics.activeCourseEnrollments(),
                        courseAnalytics.newCourseEnrollments7d(),
                        courseAnalytics.completedCourseEnrollments30d(),
                        courseAnalytics.averageCourseProgress(),
                        courseAnalytics.totalTrainingPrograms(),
                        courseAnalytics.publishedTrainingPrograms(),
                        courseAnalytics.activeTrainingPrograms(),
                        courseAnalytics.programEnrollments(),
                        courseAnalytics.completedProgramEnrollments30d()
                ),
                new AdminDashboardStatsDTO.TimetablingMetrics(
                        timetablingAnalytics.sessionsNext7Days(),
                        timetablingAnalytics.sessionsLast30Days(),
                        timetablingAnalytics.sessionsCompletedLast30Days(),
                        timetablingAnalytics.sessionsCancelledLast30Days(),
                        timetablingAnalytics.attendedEnrollmentsLast30Days(),
                        timetablingAnalytics.absentEnrollmentsLast30Days()
                ),
                new AdminDashboardStatsDTO.CommerceMetrics(
                        commerceAnalytics.totalOrders(),
                        commerceAnalytics.ordersLast30Days(),
                        commerceAnalytics.capturedOrders(),
                        commerceAnalytics.uniqueCustomers(),
                        commerceAnalytics.newCustomersLast30Days(),
                        commerceAnalytics.coursePurchasesLast30Days(),
                        commerceAnalytics.classPurchasesLast30Days()
                ),
                new AdminDashboardStatsDTO.CommunicationMetrics(
                        notificationAnalytics.notificationsCreated7d(),
                        notificationAnalytics.notificationsDelivered7d(),
                        notificationAnalytics.notificationsFailed7d(),
                        notificationAnalytics.pendingNotifications()
                ),
                new AdminDashboardStatsDTO.ComplianceMetrics(
                        instructorAnalytics.verifiedInstructors(),
                        instructorAnalytics.pendingInstructors(),
                        instructorAnalytics.documentsPendingVerification(),
                        instructorAnalytics.documentsExpiring30d(),
                        courseCreatorAnalytics.totalCourseCreators(),
                        courseCreatorAnalytics.verifiedCourseCreators(),
                        courseCreatorAnalytics.pendingCourseCreators()
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminActivityEventDTO> getDashboardActivity(Pageable pageable) {
        log.debug("Fetching admin activity feed with pageable: {}", pageable);

        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.DESC, "createdDate");

        PageRequest pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        List<RequestAuditLog> rows = requestAuditLogRepository.findAdminActivity(200, 399, pageRequest);
        Page<RequestAuditLog> auditLogs = PageableExecutionUtils.getPage(rows, pageRequest,
                () -> requestAuditLogRepository.countAdminActivity(200, 399));

        return auditLogs.map(this::toAdminActivityEventDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminUserActivityEventDTO> getUserActivity(UUID userUuid,
                                                          String scope,
                                                          String category,
                                                          String targetUuids,
                                                          Pageable pageable) {
        log.debug("Fetching user activity feed for user {} with scope {}, category {}, pageable {}",
                userUuid, scope, category, pageable);

        findUserOrThrow(userUuid);

        UserActivityTarget target = buildUserActivityTarget(userUuid, targetUuids);
        String normalizedScope = normalizeActivityScope(scope);
        String normalizedCategory = normalizeActivityCategory(category);
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.DESC, "createdDate");
        PageRequest pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        Specification<RequestAuditLog> specification = buildUserActivitySpecification(
                userUuid,
                target,
                normalizedScope,
                normalizedCategory
        );

        return requestAuditLogRepository.findAll(specification, pageRequest)
                .map(log -> toAdminUserActivityEventDTO(log, userUuid, target));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getAdminEligibleUsers(String searchTerm, Pageable pageable) {
        // A term is served only by the people index (503 when search cannot answer); without one,
        // the paged SQL listing of every eligible user.
        if (searchTerm != null && !searchTerm.isBlank()) {
            return peopleSearchService.searchAdminEligible(searchTerm.trim(), pageable).map(userService::toUserDTO);
        }
        return userRepository.findAdminEligibleUsers(withStableSort(pageable))
                .map(userService::toUserDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canManageAdmins(UUID currentUserUuid) {
        return isSystemAdmin(currentUserUuid);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAdminDomainHistory(UUID userUuid) {
        // This would require an audit log implementation
        // For now, return current domains
        List<String> currentDomains = userService.getUserDomains(userUuid);
        return currentDomains.stream()
                .filter(domain -> "admin".equals(domain) || "organisation_user".equals(domain))
                .toList();
    }

    // Helper methods

    private AdminActivityEventDTO toAdminActivityEventDTO(RequestAuditLog log) {
        return new AdminActivityEventDTO(
                log.getUuid(),
                log.getCreatedDate(),
                deriveSummary(log),
                log.getHttpMethod(),
                log.getRequestUri(),
                log.getQueryString(),
                log.getResponseStatus(),
                log.getProcessingTimeMs(),
                log.getUserFullName(),
                log.getUserEmail(),
                log.getUserUuid(),
                log.getUserDomains(),
                log.getRequestId()
        );
    }

    private AdminUserActivityEventDTO toAdminUserActivityEventDTO(RequestAuditLog log,
                                                                  UUID userUuid,
                                                                  UserActivityTarget target) {
        boolean actorMatch = userUuid.equals(log.getUserUuid());
        TargetMatch targetMatch = resolveTargetMatch(log, target);
        String scope = actorMatch && targetMatch.matched()
                ? "actor_target"
                : actorMatch ? "actor" : "target";

        return new AdminUserActivityEventDTO(
                log.getUuid(),
                log.getCreatedDate(),
                deriveSummary(log),
                deriveActivityCategory(log),
                scope,
                log.getHttpMethod(),
                log.getRequestUri(),
                log.getQueryString(),
                log.getResponseStatus(),
                log.getProcessingTimeMs(),
                log.getUserFullName(),
                log.getUserEmail(),
                log.getUserUuid(),
                log.getUserDomains(),
                userUuid,
                targetMatch.entityType(),
                targetMatch.entityUuid(),
                log.getRequestId()
        );
    }

    private String deriveSummary(RequestAuditLog log) {
        String method = log.getHttpMethod() == null ? "" : log.getHttpMethod().toUpperCase();
        String uri = log.getRequestUri() == null ? "" : log.getRequestUri();

        if (uri.contains("/organisations") && uri.contains("/moderate")) {
            String action = extractQueryParam(log.getQueryString(), "action");
            return switch (action != null ? action.toLowerCase() : "moderate") {
                case "approve" -> "Approved organisation";
                case "reject" -> "Rejected organisation";
                case "revoke" -> "Revoked organisation verification";
                default -> "Moderated organisation";
            };
        }

        if (uri.contains("/admin/courses") && uri.contains("/moderate")) {
            String action = extractQueryParam(log.getQueryString(), "action");
            return switch (action != null ? action.toLowerCase() : "moderate") {
                case "approve" -> "Approved course";
                case "reject" -> "Rejected course";
                case "revoke" -> "Revoked course approval";
                default -> "Moderated course approval";
            };
        }

        if (uri.contains("/admin/programs") && uri.contains("/moderate")) {
            String action = extractQueryParam(log.getQueryString(), "action");
            return switch (action != null ? action.toLowerCase() : "moderate") {
                case "approve" -> "Approved training program";
                case "reject" -> "Rejected training program";
                case "revoke" -> "Revoked training program approval";
                default -> "Moderated training program approval";
            };
        }

        if (uri.contains("/users") && uri.endsWith("/domains") && "POST".equals(method)) {
            return "Assigned admin domain";
        }

        if (uri.contains("/users") && uri.contains("/domains/" ) && "DELETE".equals(method)) {
            return "Removed admin domain";
        }

        if (uri.contains("/dashboard/statistics")) {
            return "Viewed dashboard statistics";
        }

        if (uri.contains("/dashboard/activity-feed")) {
            return "Viewed dashboard activity";
        }

        if (uri.contains("/activity-feed")) {
            return "Viewed user audit trail";
        }

        if (uri.contains("/instructors") && uri.contains("/verify")) {
            return "Verified instructor";
        }

        if (uri.contains("/instructors") && uri.contains("/unverify")) {
            return "Unverified instructor";
        }

        if (uri.contains("/classes/jobs") && uri.contains("/applications")) {
            return "Reviewed marketplace class application";
        }

        if (uri.contains("/training-applications")) {
            return "Reviewed training application";
        }

        return (method + " " + uri).trim();
    }

    private UserActivityTarget buildUserActivityTarget(UUID userUuid, String targetUuids) {
        Map<UUID, String> tokens = new LinkedHashMap<>();
        tokens.put(userUuid, "user");

        instructorLookupService.findInstructorUuidByUserUuid(userUuid)
                .ifPresent(uuid -> tokens.put(uuid, "instructor"));
        courseCreatorLookupService.findCourseCreatorUuidByUserUuid(userUuid)
                .ifPresent(uuid -> tokens.put(uuid, "course_creator"));

        for (UserOrganisationDomainMapping mapping : userOrganisationDomainMappingRepository.findByUserUuid(userUuid)) {
            if (mapping.getOrganisationUuid() != null) {
                tokens.put(mapping.getOrganisationUuid(), "organisation");
            }
            if (mapping.getBranchUuid() != null) {
                tokens.put(mapping.getBranchUuid(), "branch");
            }
        }

        for (UUID relatedUuid : parseTargetUuids(targetUuids)) {
            tokens.putIfAbsent(relatedUuid, "related");
        }

        return new UserActivityTarget(tokens);
    }

    private List<UUID> parseTargetUuids(String targetUuids) {
        if (targetUuids == null || targetUuids.isBlank()) {
            return List.of();
        }
        List<UUID> uuids = new ArrayList<>();
        for (String token : targetUuids.split(",")) {
            if (token == null || token.isBlank()) {
                continue;
            }
            try {
                uuids.add(UUID.fromString(token.trim()));
            } catch (IllegalArgumentException ex) {
                log.warn("Ignoring invalid target_uuids token '{}'", token);
            }
        }
        return uuids;
    }

    private Specification<RequestAuditLog> buildUserActivitySpecification(UUID userUuid,
                                                                          UserActivityTarget target,
                                                                          String scope,
                                                                          String category) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            Predicate successStatus = criteriaBuilder.or(
                    criteriaBuilder.isNull(root.get("responseStatus")),
                    criteriaBuilder.between(root.get("responseStatus"), 200, 499)
            );
            predicates.add(successStatus);

            Predicate actorPredicate = criteriaBuilder.equal(root.get("userUuid"), userUuid);
            Predicate targetPredicate = buildTargetPredicate(target, root, criteriaBuilder);

            predicates.add(switch (scope) {
                case "actor" -> actorPredicate;
                case "target" -> targetPredicate;
                default -> criteriaBuilder.or(actorPredicate, targetPredicate);
            });

            Predicate categoryPredicate = buildCategoryPredicate(category, root, criteriaBuilder);
            if (categoryPredicate != null) {
                predicates.add(categoryPredicate);
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Predicate buildTargetPredicate(UserActivityTarget target,
                                           jakarta.persistence.criteria.Root<RequestAuditLog> root,
                                           jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder) {
        List<Predicate> predicates = new ArrayList<>();
        for (UUID token : target.entityTypes().keySet()) {
            String value = token.toString();
            predicates.add(criteriaBuilder.like(root.get("requestUri"), "%" + value + "%"));
            predicates.add(criteriaBuilder.like(root.get("queryString"), "%" + value + "%"));
        }
        if (predicates.isEmpty()) {
            return criteriaBuilder.disjunction();
        }
        return criteriaBuilder.or(predicates.toArray(Predicate[]::new));
    }

    private Predicate buildCategoryPredicate(String category,
                                             jakarta.persistence.criteria.Root<RequestAuditLog> root,
                                             jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder) {
        if (category == null) {
            return null;
        }
        String[] needles = switch (category) {
            case "credentials" -> new String[]{"/documents", "/education", "/experience", "/memberships", "/skills", "/certifications", "/verify", "/unverify"};
            case "content" -> new String[]{"/courses", "/programs", "/admin/courses", "/admin/programs"};
            case "training" -> new String[]{"/classes", "/bookings", "/training-applications"};
            case "learning" -> new String[]{"/enrollments", "/certificates", "/assignments", "/submissions"};
            case "organisation" -> new String[]{"/organisations", "/training-branches"};
            case "commerce" -> new String[]{"/wallets", "/commerce"};
            case "security" -> new String[]{"/admin/users", "/users"};
            case "admin" -> new String[]{"/api/v1/admin"};
            default -> new String[0];
        };
        if (needles.length == 0) {
            return null;
        }
        List<Predicate> predicates = new ArrayList<>();
        for (String needle : needles) {
            predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("requestUri")), "%" + needle.toLowerCase(Locale.ROOT) + "%"));
        }
        return criteriaBuilder.or(predicates.toArray(Predicate[]::new));
    }

    private TargetMatch resolveTargetMatch(RequestAuditLog log, UserActivityTarget target) {
        String requestText = ((log.getRequestUri() == null ? "" : log.getRequestUri()) + "?" +
                (log.getQueryString() == null ? "" : log.getQueryString()));

        for (Map.Entry<UUID, String> entry : target.entityTypes().entrySet()) {
            if (requestText.contains(entry.getKey().toString())) {
                return new TargetMatch(true, entry.getValue(), entry.getKey());
            }
        }

        return new TargetMatch(false, null, null);
    }

    private String deriveActivityCategory(RequestAuditLog log) {
        String uri = log.getRequestUri() == null ? "" : log.getRequestUri().toLowerCase(Locale.ROOT);
        if (uri.contains("/documents") || uri.contains("/education") || uri.contains("/experience")
                || uri.contains("/memberships") || uri.contains("/skills") || uri.contains("/certifications")
                || uri.contains("/verify") || uri.contains("/unverify")) {
            return "credentials";
        }
        if (uri.contains("/admin/courses") || uri.contains("/admin/programs")
                || uri.contains("/courses") || uri.contains("/programs")) {
            return "content";
        }
        if (uri.contains("/classes") || uri.contains("/bookings") || uri.contains("/training-applications")) {
            return "training";
        }
        if (uri.contains("/enrollments") || uri.contains("/certificates")
                || uri.contains("/assignments") || uri.contains("/submissions")) {
            return "learning";
        }
        if (uri.contains("/organisations") || uri.contains("/training-branches")) {
            return "organisation";
        }
        if (uri.contains("/wallets") || uri.contains("/commerce")) {
            return "commerce";
        }
        if (uri.contains("/admin/users") || uri.contains("/users")) {
            return "security";
        }
        if (uri.contains("/api/v1/admin")) {
            return "admin";
        }
        return "system";
    }

    private String normalizeActivityScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return "all";
        }
        String normalized = scope.toLowerCase(Locale.ROOT);
        if ("actor".equals(normalized) || "target".equals(normalized) || "all".equals(normalized)) {
            return normalized;
        }
        return "all";
    }

    private String normalizeActivityCategory(String category) {
        if (category == null || category.isBlank() || "all".equalsIgnoreCase(category)) {
            return null;
        }
        return category.toLowerCase(Locale.ROOT);
    }

    private String extractQueryParam(String query, String key) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx < 0) {
                if (pair.equalsIgnoreCase(key)) {
                    return "";
                }
                continue;
            }
            String paramKey = pair.substring(0, idx);
            if (paramKey.equalsIgnoreCase(key)) {
                String value = pair.substring(idx + 1);
                return URLDecoder.decode(value, StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private User findUserOrThrow(UUID userUuid) {
        return userRepository.findByUuid(userUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userUuid));
    }

    private UserDomain findDomainByNameOrThrow(String domainName) {
        return userDomainRepository.findByDomainName(domainName)
                .orElseThrow(() -> new ResourceNotFoundException("Domain not found: " + domainName));
    }

    private record UserActivityTarget(Map<UUID, String> entityTypes) {
    }

    private record TargetMatch(boolean matched, String entityType, UUID entityUuid) {
    }

    private void validateAdminDomain(String domainName) {
        if (!"admin".equals(domainName) && !"organisation_user".equals(domainName) && !"moderator".equals(domainName)) {
            throw new IllegalArgumentException("Invalid admin domain: " + domainName);
        }
    }

    private boolean hasOrganizationAdminRole(UUID userUuid) {
        List<UserOrganisationDomainMapping> mappings = userOrganisationDomainMappingRepository
                .findActiveByUser(userUuid);
        return mappings.stream()
                .anyMatch(mapping -> {
                    UserDomain domain = userDomainRepository.findByUuid(mapping.getDomainUuid())
                            .orElse(null);
                    return domain != null && "organisation_user".equals(domain.getDomainName());
                });
    }

    private AdminDashboardStatsDTO.SystemPerformance buildSystemPerformance() {
        String uptime = resolveUptime();
        String averageResponseTime = resolveAverageResponseTime();
        String errorRate = resolveErrorRate();
        String storageUsage = resolveStorageUsage();
        return new AdminDashboardStatsDTO.SystemPerformance(
                uptime,
                averageResponseTime,
                errorRate,
                storageUsage
        );
    }

    private String resolveUptime() {
        Double uptimeSeconds = getFirstGaugeValue("process.uptime");
        if (uptimeSeconds == null || uptimeSeconds < 0) {
            return "unknown";
        }
        Duration duration = Duration.ofMillis(Math.round(uptimeSeconds * 1000));
        long days = duration.toDays();
        long hours = duration.minusDays(days).toHours();
        long minutes = duration.minusDays(days).minusHours(hours).toMinutes();

        if (days > 0) {
            return String.format(Locale.ROOT, "%dd %dh %dm", days, hours, minutes);
        }
        if (hours > 0) {
            return String.format(Locale.ROOT, "%dh %dm", hours, minutes);
        }
        return String.format(Locale.ROOT, "%dm", minutes);
    }

    private String resolveStorageUsage() {
        Double total = getFirstGaugeValue("disk.total");
        Double free = getFirstGaugeValue("disk.free");

        if (total == null || free == null || total <= 0) {
            return "unknown";
        }
        double used = total - free;
        double percent = used <= 0 ? 0 : (used / total) * 100;
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }

    private String resolveAverageResponseTime() {
        Collection<Timer> timers = meterRegistry.find("http.server.requests").timers();
        if (timers.isEmpty()) {
            return "unknown";
        }

        double totalTimeMs = 0;
        long count = 0;

        for (Timer timer : timers) {
            totalTimeMs += timer.totalTime(TimeUnit.MILLISECONDS);
            count += timer.count();
        }

        if (count == 0) {
            return "unknown";
        }

        double averageMs = totalTimeMs / count;
        if (averageMs >= 1000) {
            return String.format(Locale.ROOT, "%.2fs", averageMs / 1000);
        }
        return String.format(Locale.ROOT, "%.0fms", averageMs);
    }

    private String resolveErrorRate() {
        Collection<Timer> timers = meterRegistry.find("http.server.requests").timers();
        if (timers.isEmpty()) {
            return "unknown";
        }

        long totalCount = 0;
        long errorCount = 0;

        for (Timer timer : timers) {
            long count = timer.count();
            totalCount += count;
            String status = timer.getId().getTag("status");
            if (status != null && status.startsWith("5")) {
                errorCount += count;
            }
        }

        if (totalCount == 0) {
            return "unknown";
        }

        double rate = ((double) errorCount / totalCount) * 100;
        return String.format(Locale.ROOT, "%.2f%%", rate);
    }

    private Double getFirstGaugeValue(String metricName) {
        return meterRegistry.find(metricName)
                .gauges()
                .stream()
                .findFirst()
                .map(Gauge::value)
                .filter(value -> !Double.isNaN(value))
                .orElse(null);
    }
}
