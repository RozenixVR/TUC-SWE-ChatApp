package de.gruppe05.messenger.role;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.role.RoleDtos.CreateRoleRequest;
import de.gruppe05.messenger.role.RoleDtos.RoleDto;
import de.gruppe05.messenger.role.RoleDtos.RuleDto;
import de.gruppe05.messenger.role.RoleDtos.RuleRequest;
import de.gruppe05.messenger.role.RoleDtos.UpdateRoleRequest;
import jakarta.validation.Valid;

/**
 * REST-API für Rollen, Berechtigungen und Kommunikationsregeln.
 */
@RestController
@RequestMapping("/api")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    /** Alle Rollen (z.B. für Auswahllisten in der Benutzerverwaltung). */
    @GetMapping("/roles")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE', 'ROLE_MANAGE')")
    public List<RoleDto> listRoles() {
        return roleService.listRoles();
    }

    /** Alle verfügbaren Berechtigungen. */
    @GetMapping("/roles/permissions")
    public List<Permission> permissions() {
        return List.of(Permission.values());
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public RoleDto createRole(@Valid @RequestBody CreateRoleRequest request) {
        return roleService.createRole(request);
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public RoleDto updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request) {
        return roleService.updateRole(id, request);
    }

    @DeleteMapping("/roles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public void deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
    }

    // ---------- Kommunikationsregeln ("Wer darf wen anschreiben?") ----------

    @GetMapping("/communication-rules")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public List<RuleDto> listRules() {
        return roleService.listRules();
    }

    /** Alle möglichen Einschränkungen (ANY, SAME_CLASS, OWN_CHILDREN, ...). */
    @GetMapping("/communication-rules/scopes")
    public List<CommunicationScope> scopes() {
        return List.of(CommunicationScope.values());
    }

    /** Regel anlegen oder bestehende Regel (gleiche Von-/Zu-Rolle) ändern. */
    @PutMapping("/communication-rules")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public RuleDto saveRule(@Valid @RequestBody RuleRequest request) {
        return roleService.saveRule(request);
    }

    @DeleteMapping("/communication-rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public void deleteRule(@PathVariable Long id) {
        roleService.deleteRule(id);
    }
}
