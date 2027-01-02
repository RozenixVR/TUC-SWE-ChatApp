package de.gruppe05.messenger.security;

import java.util.List;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import de.gruppe05.messenger.role.Permission;

/**
 * Der eingeloggte Benutzer, wie ihn Spring Security pro Anfrage kennt.
 * In Controllern per {@code @AuthenticationPrincipal AuthUser me} abrufbar.
 */
public record AuthUser(Long id, String username, String roleName, Set<Permission> permissions) {

    /** Berechtigungen werden als Spring-"Authorities" abgebildet, z.B. "USER_MANAGE". */
    public List<GrantedAuthority> authorities() {
        return permissions.stream()
                .map(p -> (GrantedAuthority) new SimpleGrantedAuthority(p.name()))
                .toList();
    }

    public boolean has(Permission permission) {
        return permissions.contains(permission);
    }
}
