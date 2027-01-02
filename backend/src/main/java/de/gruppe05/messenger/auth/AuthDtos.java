package de.gruppe05.messenger.auth;

import java.util.Set;

import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Pattern(regexp = UserDtos.USERNAME_REGEX, message = UserDtos.USERNAME_MESSAGE) String username,
            @NotBlank @Size(min = 8, max = 100, message = "mindestens 8 Zeichen") String password,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, MeDto user) {
    }

    public record MessageResponse(String message) {
    }

    /** Der eingeloggte Benutzer inkl. seiner Berechtigungen (steuert die Oberfläche der App). */
    public record MeDto(Long id, String username, String firstName, String lastName,
                        String roleName, String roleDisplayName, Set<Permission> permissions) {

        public static MeDto of(User user) {
            return new MeDto(user.getId(), user.getUsername(), user.getFirstName(), user.getLastName(),
                    user.getRole() == null ? null : user.getRole().getName(),
                    user.getRole() == null ? null : user.getRole().getDisplayName(),
                    user.getRole() == null ? Set.of() : Set.copyOf(user.getRole().getPermissions()));
        }
    }
}
