package apps.sarafrika.elimika.tenancy.spi;

import apps.sarafrika.elimika.shared.enums.Gender;
import apps.sarafrika.elimika.shared.utils.enums.UserDomain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * User Lookup Service Provider Interface
 * <p>
 * Provides read-only access to user and domain information for other modules.
 * This interface exposes essential user data needed by other modules
 * without giving direct access to User entities or repositories.
 *
 * @author Wilfred Njuguna
 * @version 1.0
 * @since 2025-10-23
 */
public interface UserLookupService {

    /**
     * Finds a user by their Keycloak subject ID.
     *
     * @param keycloakId The Keycloak subject ID
     * @return Optional containing the user UUID, or empty if not found
     */
    Optional<UUID> findUserUuidByKeycloakId(String keycloakId);

    /**
     * Finds a user by their email address.
     *
     * @param email The email address
     * @return Optional containing the user UUID, or empty if not found
     */
    Optional<UUID> findUserUuidByEmail(String email);

    /**
     * Checks if a user exists.
     *
     * @param userUuid The UUID of the user
     * @return true if the user exists, false otherwise
     */
    boolean userExists(UUID userUuid);

    /**
     * Gets the email address of a user.
     *
     * @param userUuid The UUID of the user
     * @return Optional containing the email, or empty if user not found
     */
    Optional<String> getUserEmail(UUID userUuid);

    /** The phone number on the user's profile, as entered. */
    default Optional<String> getUserPhoneNumber(UUID userUuid) {
        return Optional.empty();
    }

    /** The gender on the user's profile, if they gave one. */
    default Optional<Gender> getUserGender(UUID userUuid) {
        return Optional.empty();
    }

    /**
     * Gets the full name of a user.
     *
     * @param userUuid The UUID of the user
     * @return Optional containing the full name, or empty if user not found
     */
    Optional<String> getUserFullName(UUID userUuid);

    /**
     * Gets the date of birth sourced from the profile (Keycloak/user record).
     *
     * @param userUuid User identifier
     * @return Optional date of birth
     */
    Optional<LocalDate> getUserDateOfBirth(UUID userUuid);

    /**
     * The subset of {@code userUuids} born strictly after {@code cutoff}, in one query. Users with no
     * date of birth on record are never returned. Callers pass {@code today.minusYears(age)} to learn
     * who is younger than {@code age} without reading anyone's date of birth.
     *
     * @param userUuids users to test
     * @param cutoff    exclusive lower bound on the date of birth
     * @return matching user UUIDs (empty when none match)
     */
    Set<UUID> findUserUuidsBornAfter(Collection<UUID> userUuids, LocalDate cutoff);

    /**
     * The user's age in whole years on {@code asOf}, computed here so the date of birth never leaves
     * tenancy. Empty when the user is unknown or has no date of birth on record.
     *
     * @param userUuid user identifier
     * @param asOf     the day to measure the age on (UTC)
     * @return the age, or empty
     */
    java.util.OptionalInt findUserAgeInYears(UUID userUuid, LocalDate asOf);

    /**
     * Checks if a user has a specific domain.
     *
     * @param userUuid The UUID of the user
     * @param domain The domain to check
     * @return true if the user has the domain, false otherwise
     */
    boolean userHasDomain(UUID userUuid, UserDomain domain);

    /**
     * Checks if a user holds a domain at the GLOBAL (platform) level only,
     * ignoring org-scoped role mappings. Use this to keep platform-admin-only
     * endpoints distinct from org-scoped admins.
     *
     * @param userUuid The UUID of the user
     * @param domain The domain to check
     * @return true if the user has the global domain, false otherwise
     */
    boolean userHasGlobalDomain(UUID userUuid, UserDomain domain);

    /** Whether the user holds a domain still awaiting a platform admin's approval. */
    boolean hasPendingDomainApproval(UUID userUuid);

    /**
     * Gets all domains for a user.
     *
     * @param userUuid The UUID of the user
     * @return List of domains (empty if user not found or has no domains)
     */
    List<UserDomain> getUserDomains(UUID userUuid);

    /**
     * Checks if a user has any of the specified domains.
     *
     * @param userUuid The UUID of the user
     * @param domains The domains to check
     * @return true if the user has any of the domains, false otherwise
     */
    boolean userHasAnyDomain(UUID userUuid, UserDomain... domains);

    /**
     * Returns every domain the user effectively holds — global mappings plus active organisation
     * scoped roles — as a set supporting O(1) membership tests.
     * <p>
     * Prefer this over repeated {@link #userHasDomain(UUID, UserDomain)} calls when testing more
     * than one domain: that method costs two queries <em>per domain</em>, whereas this costs two in
     * total regardless of how many are then checked.
     *
     * @param userUuid The UUID of the user
     * @return the user's effective domains, never null
     */
    Set<UserDomain> getEffectiveUserDomains(UUID userUuid);

    /**
     * Gets the organization UUIDs for a user.
     *
     * @param userUuid The UUID of the user
     * @return List of organization UUIDs (empty if user not found or not in any organization)
     */
    List<UUID> getUserOrganizations(UUID userUuid);

    /**
     * Gets the organisation UUIDs a user <em>currently</em> belongs to — mappings that are still
     * active and not soft-deleted.
     * <p>
     * {@link #getUserOrganizations(UUID)} answers from every mapping row ever written, and removing
     * a member is a soft delete ({@code active = false, deleted = true}), so it keeps naming
     * organisations the user has already left. Any authorization decision keyed on "we share an
     * organisation" must use this method, otherwise a removed member stays reachable to their former
     * organisation forever.
     *
     * @param userUuid The UUID of the user
     * @return List of organisation UUIDs with a live membership (empty if none)
     */
    List<UUID> getActiveUserOrganizations(UUID userUuid);

    /**
     * Gets the user UUIDs of every current member of an organisation, whatever organisation-scoped
     * domain they hold there. Lets a caller resolve one organisation's people in a single query
     * instead of testing membership per row, and without reaching into tenancy's membership table.
     *
     * @param organizationUuid The UUID of the organization
     * @return distinct user UUIDs (empty if the organization has no current members)
     */
    List<UUID> getOrganizationMemberUserUuids(UUID organizationUuid);

    /**
     * Checks if a user belongs to a specific organization.
     *
     * @param userUuid The UUID of the user
     * @param organizationUuid The UUID of the organization
     * @return true if the user belongs to the organization, false otherwise
     */
    boolean userBelongsToOrganization(UUID userUuid, UUID organizationUuid);

    /**
     * Checks if a user belongs to a specific organization with a specific organization-scoped domain.
     *
     * @param userUuid The UUID of the user
     * @param organizationUuid The UUID of the organization
     * @param domain The organization-scoped domain to check
     * @return true if the user belongs to the organization with the requested domain
     */
    boolean userBelongsToOrganizationWithDomain(UUID userUuid, UUID organizationUuid, UserDomain domain);

    /**
     * Checks if a user exists by their Keycloak ID.
     *
     * @param keycloakId The Keycloak subject ID
     * @return true if the user exists, false otherwise
     */
    boolean existsByKeycloakId(String keycloakId);
}
