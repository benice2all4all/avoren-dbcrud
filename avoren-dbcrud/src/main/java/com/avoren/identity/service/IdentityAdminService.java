package com.avoren.identity.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.avoren.metadata.AdGroupRoleMapping;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.IdentityAccessExplanation;
import com.avoren.metadata.IdentityDirectoryCounts;
import com.avoren.metadata.IdentityDirectoryGroupView;
import com.avoren.metadata.IdentityDirectoryMappingView;
import com.avoren.metadata.IdentityDirectoryRoleView;
import com.avoren.metadata.IdentityDirectorySnapshot;
import com.avoren.metadata.IdentityDirectoryUserView;
import com.avoren.metadata.IdentityRoleExplanation;
import com.avoren.metadata.IdentityRoleSourceEvidence;
import com.avoren.metadata.RoleDefinition;
import com.avoren.metadata.service.MetadataCatalogService;

@Service
public class IdentityAdminService {

    private final Map<String, DirectoryUser> users = new ConcurrentHashMap<>();
    private final Map<String, AdGroupRoleMapping> mappings = new ConcurrentHashMap<>();
    private final MetadataCatalogService metadataCatalogService;

    public IdentityAdminService(MetadataCatalogService metadataCatalogService) {
        this.metadataCatalogService = metadataCatalogService;
    }

    public List<DirectoryUser> users() {
        return users.values().stream()
            .sorted(Comparator.comparing(DirectoryUser::username, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public DirectoryUser saveUser(DirectoryUser user) {
        users.put(user.id(), user);
        return user;
    }

    public DirectoryUser findByUsername(String username) {
        return users.values().stream()
            .filter(user -> user.username() != null && user.username().equalsIgnoreCase(username))
            .findFirst()
            .orElse(null);
    }

    public List<AdGroupRoleMapping> mappings() {
        return mappings.values().stream()
            .sorted(Comparator.comparing(AdGroupRoleMapping::adGroup, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(AdGroupRoleMapping::roleId, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public AdGroupRoleMapping saveMapping(AdGroupRoleMapping mapping) {
        mappings.put(mapping.id(), mapping);
        return mapping;
    }

    public IdentityDirectorySnapshot directorySnapshot() {
        List<DirectoryUser> users = users();
        List<AdGroupRoleMapping> mappings = mappings();
        List<RoleDefinition> roles = metadataCatalogService.roles();

        List<IdentityDirectoryUserView> userViews = users.stream()
            .map(user -> toUserView(user, mappings, roles))
            .toList();

        List<IdentityDirectoryGroupView> groupViews = buildGroupViews(users, mappings, roles);
        List<IdentityDirectoryMappingView> mappingViews = mappings.stream()
            .map(mapping -> toMappingView(mapping, users, roles))
            .toList();
        List<IdentityDirectoryRoleView> roleViews = roles.stream()
            .map(role -> toRoleView(role, users, mappings))
            .toList();

        int activeUsers = (int) users.stream().filter(DirectoryUser::enabled).count();
        int effectiveAssignments = userViews.stream()
            .map(IdentityDirectoryUserView::effectiveRoles)
            .mapToInt(List::size)
            .sum();

        IdentityDirectoryCounts counts = new IdentityDirectoryCounts(
            users.size(),
            activeUsers,
            groupViews.size(),
            mappings.size(),
            roles.size(),
            effectiveAssignments
        );

        return new IdentityDirectorySnapshot(counts, userViews, groupViews, mappingViews, roleViews);
    }

    public IdentityAccessExplanation explainAccess(String username) {
        DirectoryUser user = findByUsername(username);
        if (user == null) {
            return null;
        }

        List<AdGroupRoleMapping> mappings = mappings();
        List<RoleDefinition> roles = metadataCatalogService.roles();
        List<String> adGroups = sortedStrings(safeList(user.adGroups()));
        List<String> effectiveRoles = toUserView(user, mappings, roles).effectiveRoles();
        Map<String, RoleDefinition> rolesById = new LinkedHashMap<>();
        roles.forEach(role -> rolesById.put(normalizeRole(role.id()), role));

        List<IdentityRoleExplanation> roleExplanations = effectiveRoles.stream()
            .map(roleId -> buildRoleExplanation(roleId, user, adGroups, mappings, rolesById))
            .sorted(Comparator.comparing(IdentityRoleExplanation::roleId, String.CASE_INSENSITIVE_ORDER))
            .toList();

        int localRoleCount = normalizeSorted(safeList(user.localRoles())).size();
        int mappingMatchCount = (int) mappings.stream()
            .filter(AdGroupRoleMapping::enabled)
            .filter(mapping -> adGroups.stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup())))
            .count();
        int metadataRoleMatchCount = (int) roles.stream()
            .filter(role -> safeList(role.externalGroupNames()).stream()
                .anyMatch(group -> adGroups.stream().anyMatch(userGroup -> equalsIgnoreCase(userGroup, group))))
            .count();

        return new IdentityAccessExplanation(
            user.id(),
            user.username(),
            user.displayName(),
            user.email(),
            user.enabled(),
            adGroups,
            effectiveRoles,
            roleExplanations,
            localRoleCount,
            mappingMatchCount,
            metadataRoleMatchCount
        );
    }

    private IdentityRoleExplanation buildRoleExplanation(
        String normalizedRoleId,
        DirectoryUser user,
        List<String> adGroups,
        List<AdGroupRoleMapping> mappings,
        Map<String, RoleDefinition> rolesById
    ) {
        RoleDefinition role = rolesById.get(normalizedRoleId);
        List<IdentityRoleSourceEvidence> evidence = new ArrayList<>();

        if (safeList(user.localRoles()).stream().map(this::normalizeRole).anyMatch(normalizedRoleId::equals)) {
            evidence.add(new IdentityRoleSourceEvidence(
                "LOCAL_ROLE",
                normalizedRoleId,
                user.id(),
                user.username(),
                "Direct local role assigned on the directory user record.",
                List.of(),
                user.enabled()
            ));
        }

        mappings.stream()
            .filter(AdGroupRoleMapping::enabled)
            .filter(mapping -> normalizedRoleId.equals(normalizeRole(mapping.roleId())))
            .filter(mapping -> adGroups.stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup())))
            .map(mapping -> new IdentityRoleSourceEvidence(
                "AD_GROUP_MAPPING",
                normalizedRoleId,
                mapping.id(),
                mapping.adGroup(),
                mapping.notes(),
                List.of(mapping.adGroup()),
                mapping.enabled()
            ))
            .forEach(evidence::add);

        if (role != null) {
            List<String> matchedGroups = safeList(role.externalGroupNames()).stream()
                .filter(group -> adGroups.stream().anyMatch(userGroup -> equalsIgnoreCase(userGroup, group)))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
            if (!matchedGroups.isEmpty()) {
                evidence.add(new IdentityRoleSourceEvidence(
                    "METADATA_ROLE_EXTERNAL_GROUP",
                    normalizedRoleId,
                    role.id(),
                    role.name(),
                    "Role metadata declares external groups that match the user's AD groups.",
                    matchedGroups,
                    true
                ));
            }
        }

        return new IdentityRoleExplanation(
            normalizedRoleId,
            role == null ? normalizedRoleId : role.name(),
            role == null ? null : role.description(),
            role == null ? null : role.sourceType(),
            role == null ? List.of() : sortedStrings(safeList(role.externalGroupNames())),
            List.copyOf(evidence),
            evidence.size()
        );
    }

    private IdentityDirectoryUserView toUserView(
        DirectoryUser user,
        List<AdGroupRoleMapping> mappings,
        List<RoleDefinition> roles
    ) {
        List<String> adGroups = safeList(user.adGroups());
        List<String> localRoles = normalizeSorted(safeList(user.localRoles()));
        List<String> mappedRoles = mappings.stream()
            .filter(AdGroupRoleMapping::enabled)
            .filter(mapping -> adGroups.stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup())))
            .map(AdGroupRoleMapping::roleId)
            .map(this::normalizeRole)
            .distinct()
            .sorted()
            .toList();
        List<String> externalGroupRoles = roles.stream()
            .filter(role -> safeList(role.externalGroupNames()).stream()
                .anyMatch(group -> adGroups.stream().anyMatch(userGroup -> equalsIgnoreCase(userGroup, group))))
            .map(RoleDefinition::id)
            .map(this::normalizeRole)
            .distinct()
            .sorted()
            .toList();

        Set<String> effectiveRoles = new LinkedHashSet<>();
        effectiveRoles.addAll(localRoles);
        effectiveRoles.addAll(mappedRoles);
        effectiveRoles.addAll(externalGroupRoles);

        return new IdentityDirectoryUserView(
            user.id(),
            user.username(),
            user.displayName(),
            user.email(),
            sortedStrings(adGroups),
            localRoles,
            mappedRoles,
            externalGroupRoles,
            List.copyOf(effectiveRoles),
            user.enabled()
        );
    }

    private List<IdentityDirectoryGroupView> buildGroupViews(
        List<DirectoryUser> users,
        List<AdGroupRoleMapping> mappings,
        List<RoleDefinition> roles
    ) {
        Set<String> groupNames = new LinkedHashSet<>();
        users.stream().flatMap(user -> safeList(user.adGroups()).stream()).forEach(groupNames::add);
        mappings.stream().map(AdGroupRoleMapping::adGroup).filter(value -> value != null && !value.isBlank()).forEach(groupNames::add);
        roles.stream().flatMap(role -> safeList(role.externalGroupNames()).stream()).forEach(groupNames::add);

        return groupNames.stream()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .map(groupName -> {
                List<String> members = users.stream()
                    .filter(user -> safeList(user.adGroups()).stream().anyMatch(group -> equalsIgnoreCase(group, groupName)))
                    .map(DirectoryUser::username)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
                List<String> mappedRoleIds = mappings.stream()
                    .filter(AdGroupRoleMapping::enabled)
                    .filter(mapping -> equalsIgnoreCase(mapping.adGroup(), groupName))
                    .map(AdGroupRoleMapping::roleId)
                    .map(this::normalizeRole)
                    .distinct()
                    .sorted()
                    .toList();
                List<String> externalRoleIds = roles.stream()
                    .filter(role -> safeList(role.externalGroupNames()).stream().anyMatch(group -> equalsIgnoreCase(group, groupName)))
                    .map(RoleDefinition::id)
                    .map(this::normalizeRole)
                    .distinct()
                    .sorted()
                    .toList();

                return new IdentityDirectoryGroupView(
                    groupName,
                    members,
                    mappedRoleIds,
                    externalRoleIds,
                    members.size(),
                    mappedRoleIds.size() + externalRoleIds.size()
                );
            })
            .toList();
    }

    private IdentityDirectoryMappingView toMappingView(
        AdGroupRoleMapping mapping,
        List<DirectoryUser> users,
        List<RoleDefinition> roles
    ) {
        int matchedUserCount = (int) users.stream()
            .filter(user -> safeList(user.adGroups()).stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup())))
            .count();
        String roleName = roles.stream()
            .filter(role -> equalsIgnoreCase(role.id(), mapping.roleId()))
            .map(RoleDefinition::name)
            .findFirst()
            .orElse(mapping.roleId());

        return new IdentityDirectoryMappingView(
            mapping.id(),
            mapping.adGroup(),
            mapping.roleId(),
            roleName,
            mapping.enabled(),
            mapping.notes(),
            matchedUserCount
        );
    }

    private IdentityDirectoryRoleView toRoleView(
        RoleDefinition role,
        List<DirectoryUser> users,
        List<AdGroupRoleMapping> mappings
    ) {
        String normalizedRoleId = normalizeRole(role.id());
        int directUserCount = (int) users.stream()
            .filter(user -> safeList(user.localRoles()).stream().map(this::normalizeRole).anyMatch(normalizedRoleId::equals))
            .count();
        int mappedUserCount = (int) users.stream()
            .filter(user -> mappings.stream()
                .filter(AdGroupRoleMapping::enabled)
                .filter(mapping -> normalizedRoleId.equals(normalizeRole(mapping.roleId())))
                .anyMatch(mapping -> safeList(user.adGroups()).stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup()))))
            .count();
        int externalGroupUserCount = (int) users.stream()
            .filter(user -> safeList(role.externalGroupNames()).stream()
                .anyMatch(group -> safeList(user.adGroups()).stream().anyMatch(userGroup -> equalsIgnoreCase(userGroup, group))))
            .count();
        int totalUserCount = (int) users.stream()
            .filter(user -> toUserView(user, mappings, List.of(role)).effectiveRoles().contains(normalizedRoleId))
            .count();

        return new IdentityDirectoryRoleView(
            role.id(),
            role.name(),
            role.description(),
            role.sourceType(),
            sortedStrings(safeList(role.externalGroupNames())),
            safeList(role.permissionRules()).size(),
            directUserCount,
            mappedUserCount,
            externalGroupUserCount,
            totalUserCount
        );
    }

    private List<String> normalizeSorted(List<String> values) {
        return values.stream()
            .map(this::normalizeRole)
            .filter(value -> !value.isBlank())
            .distinct()
            .sorted()
            .toList();
    }

    private List<String> sortedStrings(List<String> values) {
        List<String> sorted = new ArrayList<>(values);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        return List.copyOf(sorted);
    }

    private String normalizeRole(String role) {
        return role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
    }

    private boolean equalsIgnoreCase(String left, String right) {
        return left != null && right != null && left.equalsIgnoreCase(right);
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }
}
