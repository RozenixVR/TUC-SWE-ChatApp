package de.gruppe05.messenger.user;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.role.Role;
import de.gruppe05.messenger.role.RoleRepository;
import de.gruppe05.messenger.user.UserDtos.CreateUserRequest;
import de.gruppe05.messenger.user.UserDtos.UpdateUserRequest;
import de.gruppe05.messenger.user.UserDtos.UserDto;

/**
 * Benutzerverwaltung durch den Schuladmin (Recht USER_MANAGE).
 */
@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserDto> listUsers(UserStatus status) {
        List<User> users = status == null
                ? userRepository.findAllByOrderByLastNameAscFirstNameAsc()
                : userRepository.findByStatusOrderByLastNameAscFirstNameAsc(status);
        return users.stream().map(UserDto::of).toList();
    }

    @Transactional(readOnly = true)
    public UserDto getUserDto(Long id) {
        return UserDto.of(getUser(id));
    }

    /** Admin legt ein Konto an – es ist sofort aktiv. */
    public UserDto createUser(CreateUserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw ApiException.conflict("Benutzername ist bereits vergeben");
        }
        User user = new User(request.username().trim(),
                passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim(),
                getRole(request.roleId()), UserStatus.ACTIVE);
        return UserDto.of(userRepository.save(user));
    }

    /** Name, Rolle und Status ändern (z.B. registrierte Konten freischalten oder sperren). */
    public UserDto updateUser(Long actingUserId, Long id, UpdateUserRequest request) {
        User user = getUser(id);
        Role newRole = request.roleId() == null ? null : getRole(request.roleId());

        if (request.status() == UserStatus.ACTIVE && newRole == null) {
            throw ApiException.badRequest("Bitte vor dem Freischalten eine Rolle zuweisen");
        }
        if (user.getId().equals(actingUserId)) {
            boolean keepsAdminRights = newRole != null && newRole.has(Permission.USER_MANAGE);
            if (request.status() != UserStatus.ACTIVE || !keepsAdminRights) {
                throw ApiException.badRequest("Du kannst dich nicht selbst sperren oder deine Admin-Rechte entfernen");
            }
        }

        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setRole(newRole);
        if (user.getStatus() != request.status() && request.status() != UserStatus.ACTIVE) {
            user.invalidateTokens(); // gesperrte Konten werden sofort abgemeldet
        }
        user.setStatus(request.status());
        return UserDto.of(user);
    }

    /** Passwort durch den Admin zurücksetzen. Bestehende Logins werden beendet. */
    public void setPassword(Long id, String password) {
        User user = getUser(id);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.invalidateTokens();
    }

    @Transactional(readOnly = true)
    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
    }

    private Role getRole(Long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> ApiException.badRequest("Rolle existiert nicht"));
    }
}
