package de.gruppe05.messenger.security;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserRepository;
import de.gruppe05.messenger.user.UserStatus;

/**
 * Laedt zu einem gültigen Token den aktuellen Benutzer inkl. Rolle und Berechtigungen.
 * Rollen-/Rechteänderungen durch den Admin wirken dadurch sofort.
 */
@Service
public class AuthUserService {

    private final UserRepository userRepository;

    public AuthUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Optional<AuthUser> load(JwtService.TokenData token) {
        return userRepository.findById(token.userId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .filter(user -> user.getTokenVersion() == token.tokenVersion())
                .map(AuthUserService::toAuthUser);
    }

    static AuthUser toAuthUser(User user) {
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        String roleName = null;
        if (user.getRole() != null) {
            permissions.addAll(user.getRole().getPermissions());
            roleName = user.getRole().getName();
        }
        return new AuthUser(user.getId(), user.getUsername(), roleName, Set.copyOf(permissions));
    }
}
