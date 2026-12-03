package apps.sarafrika.elimika.tenancy.services.impl;

import apps.sarafrika.elimika.shared.enums.Gender;
import apps.sarafrika.elimika.shared.utils.enums.DomainApprovalStatus;
import apps.sarafrika.elimika.shared.utils.enums.UserDomain;
import apps.sarafrika.elimika.tenancy.entity.User;
import apps.sarafrika.elimika.tenancy.entity.UserDomainMapping;
import apps.sarafrika.elimika.tenancy.entity.UserOrganisationDomainMapping;
import apps.sarafrika.elimika.tenancy.repository.UserDomainMappingRepository;
import apps.sarafrika.elimika.tenancy.repository.UserOrganisationDomainMappingRepository;
import apps.sarafrika.elimika.tenancy.repository.UserRepository;
import apps.sarafrika.elimika.tenancy.spi.UserLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of User Lookup Service
 * <p>
 * Provides read-only access to user and domain information.
 *
 * @author Wilfred Njuguna
 * @version 1.0
 * @since 2025-10-23
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserLookupServiceImpl implements UserLookupService {

    private final UserRepository userRepository;
    private final UserDomainMappingRepository userDomainMappingRepository;
    private final UserOrganisationDomainMappingRepository userOrganisationDomainMappingRepository;

    @Override
    public Optional<UUID> findUserUuidByKeycloakId(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .map(User::getUuid);
    }

    @Override
    public Optional<UUID> findUserUuidByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(User::getUuid);
    }

    @Override
    public boolean userExists(UUID userUuid) {
        return userRepository.existsByUuid(userUuid);
    }

    @Override
    public Optional<String> getUserEmail(UUID userUuid) {
        return userRepository.findByUuid(userUuid)
                .map(User::getEmail);
    }

    @Override
    public Optional<String> getUserPhoneNumber(UUID userUuid) {
        return userRepository.findByUuid(userUuid).map(User::getPhoneNumber);
    }

    @Override
    public Optional<Gender> getUserGender(UUID userUuid) {
        return userRepository.findByUuid(userUuid).map(User::getGender);
    }

    @Override
    public Optional<String> getUserFullName(UUID userUuid) {
        return userRepository.findByUuid(userUuid)
                .map(user -> user.getFirstName() + " " + user.getLastName());
    }

    @Override
    public Optional<LocalDate> getUserDateOfBirth(UUID userUuid) {
        return userRepository.findByUuid(userUuid)
                .map(User::getDob);
    }

    @Override
    public java.util.OptionalInt findUserAgeInYears(UUID userUuid, LocalDate asOf) {
        if (userUuid == null || asOf == null) {
            return java.util.OptionalInt.empty();
        }
        return userRepository.findByUuid(userUuid)
                .map(User::getDob)
                .filter(dob -> !dob.isAfter(asOf))
                .map(dob -> java.util.OptionalInt.of(java.time.Period.between(dob, asOf).getYears()))
                .orElse(java.util.OptionalInt.empty());
    }

    @Override
    public Set<UUID> findUserUuidsBornAfter(java.util.Collection<UUID> userUuids, LocalDate cutoff) {
        if (userUuids == null || userUuids.isEmpty() || cutoff == null) {
            return Set.of();
        }
        return new java.util.HashSet<>(userRepository.findUuidsBornAfter(userUuids, cutoff));
    }

    @Override
    public boolean userHasDomain(UUID userUuid, UserDomain domain) {
        // Global (platform-level) domain mappings.
        if (userHasGlobalDomain(userUuid, domain)) {
            return true;
        }
        // Org-scoped roles are the authoritative role of an org member; a user's
        // real role inside an organisation lives in user_organisation_domain_mapping
        // while globally they only carry the organisation_user umbrella. Count an
        // active org-scoped role toward the domain check so e.g. an org instructor
        // passes instructor guards and an org admin passes admin guards.
        return userOrganisationDomainMappingRepository
                .findByUserUuidAndActiveTrueAndDeletedFalse(userUuid)
                .stream()
                .anyMatch(mapping -> matchesDomain(mapping.getDomain().getDomainName(), domain));
    }

    @Override
    public boolean userHasGlobalDomain(UUID userUuid, UserDomain domain) {
        return approvedMappings(userUuid).stream()
                .anyMatch(mapping -> matchesDomain(mapping.getUserDomain().getDomainName(), domain));
    }

    @Override
    public boolean hasPendingDomainApproval(UUID userUuid) {
        return userUuid != null
                // Changes requested is still awaiting approval: the applicant fixes and resubmits.
                && userDomainMappingRepository.existsByUserUuidAndStatusIn(userUuid,
                        java.util.EnumSet.of(DomainApprovalStatus.PENDING, DomainApprovalStatus.CHANGES_REQUESTED));
    }

    private boolean matchesDomain(String domainName, UserDomain domain) {
        try {
            return domain == UserDomain.valueOf(domainName);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public List<UserDomain> getUserDomains(UUID userUuid) {
        List<UserDomainMapping> mappings = approvedMappings(userUuid);
        return mappings.stream()
                .map(mapping -> {
                    String domainName = mapping.getUserDomain().getDomainName();
                    try {
                        return UserDomain.valueOf(domainName);
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(domain -> domain != null)
                .collect(Collectors.toList());
    }

    @Override
    public boolean userHasAnyDomain(UUID userUuid, UserDomain... domains) {
        if (domains == null || domains.length == 0) {
            return false;
        }
        // One set load beats one lookup per domain: userHasDomain costs two queries each.
        Set<UserDomain> effective = getEffectiveUserDomains(userUuid);
        for (UserDomain domain : domains) {
            if (effective.contains(domain)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Set<UserDomain> getEffectiveUserDomains(UUID userUuid) {
        Set<UserDomain> domains = EnumSet.noneOf(UserDomain.class);

        for (UserDomainMapping mapping : approvedMappings(userUuid)) {
            addIfKnown(domains, mapping.getUserDomain().getDomainName());
        }
        // Org members carry only the organisation_user umbrella globally; their real role lives in
        // the org-scoped mapping, so it counts toward the effective set.
        for (UserOrganisationDomainMapping mapping :
                userOrganisationDomainMappingRepository.findByUserUuidAndActiveTrueAndDeletedFalse(userUuid)) {
            addIfKnown(domains, mapping.getDomain().getDomainName());
        }
        return domains;
    }

    /** Global domains that grant access: approved mappings only. */
    private List<UserDomainMapping> approvedMappings(UUID userUuid) {
        return userDomainMappingRepository.findByUserUuidAndStatus(userUuid, DomainApprovalStatus.APPROVED);
    }

    private void addIfKnown(Set<UserDomain> domains, String domainName) {
        try {
            domains.add(UserDomain.valueOf(domainName));
        } catch (IllegalArgumentException e) {
            // Unknown domain names are ignored rather than failing the whole lookup.
        }
    }

    @Override
    public List<UUID> getUserOrganizations(UUID userUuid) {
        List<UserOrganisationDomainMapping> mappings =
                userOrganisationDomainMappingRepository.findByUserUuid(userUuid);
        return mappings.stream()
                .map(UserOrganisationDomainMapping::getOrganisationUuid)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public boolean userBelongsToOrganization(UUID userUuid, UUID organizationUuid) {
        return userOrganisationDomainMappingRepository
                .existsByUserUuidAndOrganisationUuid(userUuid, organizationUuid);
    }

    @Override
    public boolean userBelongsToOrganizationWithDomain(UUID userUuid, UUID organizationUuid, UserDomain domain) {
        if (domain == null) {
            return false;
        }

        return userOrganisationDomainMappingRepository.existsActiveByUserOrganisationAndDomainName(
                userUuid,
                organizationUuid,
                domain.name()
        );
    }

    @Override
    public boolean existsByKeycloakId(String keycloakId) {
        return userRepository.existsByKeycloakId(keycloakId);
    }

    @Override
    public List<UUID> getActiveUserOrganizations(UUID userUuid) {
        if (userUuid == null) {
            return List.of();
        }
        return userOrganisationDomainMappingRepository.findDistinctOrganisationUuidsByUser(userUuid);
    }

    @Override
    public List<UUID> getOrganizationMemberUserUuids(UUID organizationUuid) {
        if (organizationUuid == null) {
            return List.of();
        }
        return userOrganisationDomainMappingRepository.findDistinctUserUuidsByOrganisation(organizationUuid);
    }
}
