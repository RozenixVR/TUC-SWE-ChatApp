package de.gruppe05.messenger.role;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.role.RoleDtos.CreateRoleRequest;
import de.gruppe05.messenger.role.RoleDtos.RoleDto;
import de.gruppe05.messenger.role.RoleDtos.RuleDto;
import de.gruppe05.messenger.role.RoleDtos.RuleRequest;
import de.gruppe05.messenger.role.RoleDtos.UpdateRoleRequest;
import de.gruppe05.messenger.user.UserRepository;

/**
 * Verwaltung von Rollen, deren Berechtigungen und den Kommunikationsregeln.
 */
@Service
@Transactional
public class RoleService {

    /** Diese Rechte behält die ADMIN-Rolle immer, damit man sich nicht aussperrt. */
    private static final Set<Permission> ADMIN_REQUIRED = EnumSet.of(Permission.USER_MANAGE, Permission.ROLE_MANAGE);

    private final RoleRepository roleRepository;
    private final CommunicationRuleRepository ruleRepository;
    private final UserRepository userRepository;

    public RoleService(RoleRepository roleRepository,
                       CommunicationRuleRepository ruleRepository,
                       UserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.ruleRepository = ruleRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<RoleDto> listRoles() {
        return roleRepository.findAll().stream()
                .sorted(Comparator.comparing(Role::getId))
                .map(this::toDto)
                .toList();
    }

    public RoleDto createRole(CreateRoleRequest request) {
        if (roleRepository.existsByName(request.name())) {
            throw ApiException.conflict("Rolle " + request.name() + " existiert bereits");
        }
        Role role = new Role(request.name(), request.displayName().trim(), request.permissions());
        return toDto(roleRepository.save(role));
    }

    public RoleDto updateRole(Long id, UpdateRoleRequest request) {
        Role role = getRole(id);
        Set<Permission> permissions = request.permissions().isEmpty()
                ? EnumSet.noneOf(Permission.class)
                : EnumSet.copyOf(request.permissions());
        if (Role.ADMIN.equals(role.getName())) {
            permissions.addAll(ADMIN_REQUIRED);
        }
        role.setDisplayName(request.displayName().trim());
        role.setPermissions(permissions);
        return toDto(role);
    }

    public void deleteRole(Long id) {
        Role role = getRole(id);
        if (Role.ADMIN.equals(role.getName())) {
            throw ApiException.badRequest("Die Admin-Rolle kann nicht gelöscht werden");
        }
        if (userRepository.countByRoleId(id) > 0) {
            throw ApiException.conflict("Rolle ist noch Benutzern zugewiesen");
        }
        ruleRepository.deleteByFromRoleIdOrToRoleId(id, id);
        roleRepository.delete(role);
    }

    // ---------- Kommunikationsregeln ----------

    @Transactional(readOnly = true)
    public List<RuleDto> listRules() {
        return ruleRepository.findAll().stream()
                .sorted(Comparator.comparing((CommunicationRule r) -> r.getFromRole().getId())
                        .thenComparing(r -> r.getToRole().getId()))
                .map(RuleDto::of)
                .toList();
    }

    /** Legt eine Regel an oder aendert den Scope einer bestehenden Regel. */
    public RuleDto saveRule(RuleRequest request) {
        Role from = getRole(request.fromRoleId());
        Role to = getRole(request.toRoleId());
        CommunicationRule rule = ruleRepository.findByFromRoleIdAndToRoleId(from.getId(), to.getId())
                .orElseGet(() -> new CommunicationRule(from, to, request.scope()));
        rule.setScope(request.scope());
        return RuleDto.of(ruleRepository.save(rule));
    }

    public void deleteRule(Long ruleId) {
        if (!ruleRepository.existsById(ruleId)) {
            throw ApiException.notFound("Regel nicht gefunden");
        }
        ruleRepository.deleteById(ruleId);
    }

    // ---------- Hilfsmethoden ----------

    @Transactional(readOnly = true)
    public Role getRole(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Rolle nicht gefunden"));
    }

    private RoleDto toDto(Role role) {
        return new RoleDto(role.getId(), role.getName(), role.getDisplayName(),
                Set.copyOf(role.getPermissions()), userRepository.countByRoleId(role.getId()));
    }
}
