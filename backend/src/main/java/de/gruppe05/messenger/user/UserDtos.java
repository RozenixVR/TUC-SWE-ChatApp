package de.gruppe05.messenger.user;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import de.gruppe05.messenger.school.SchoolClass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datenobjekte (DTOs) für die Benutzer-API. Entities werden nie direkt ausgegeben. */
public final class UserDtos {

    public static final String USERNAME_REGEX = "^[a-zA-Z0-9._-]{3,50}$";
    public static final String USERNAME_MESSAGE = "3-50 Zeichen: Buchstaben, Ziffern, . _ -";

    private UserDtos() {
    }

    /** Vollstaendige Sicht für die Benutzerverwaltung (Admin). */
    public record UserDto(Long id, String username, String firstName, String lastName,
                          UserStatus status, Long roleId, String roleName, String roleDisplayName,
                          List<Long> classIds, List<Long> childIds, List<Long> parentIds,
                          Instant createdAt) {

        public static UserDto of(User user) {
            return new UserDto(user.getId(), user.getUsername(), user.getFirstName(), user.getLastName(),
                    user.getStatus(),
                    user.getRole() == null ? null : user.getRole().getId(),
                    user.getRole() == null ? null : user.getRole().getName(),
                    user.getRole() == null ? null : user.getRole().getDisplayName(),
                    user.getSchoolClasses().stream().map(SchoolClass::getId).sorted().toList(),
                    user.getChildren().stream().map(User::getId).sorted().toList(),
                    user.getParents().stream().map(User::getId).sorted().toList(),
                    user.getCreatedAt());
        }
    }

    /** Kurzform für Kontaktlisten und Gruppenmitglieder (ohne sensible Daten). */
    public record UserSummary(Long id, String firstName, String lastName, String roleDisplayName) {

        public static UserSummary of(User user) {
            return new UserSummary(user.getId(), user.getFirstName(), user.getLastName(),
                    user.getRole() == null ? null : user.getRole().getDisplayName());
        }

        public static final Comparator<UserSummary> BY_NAME =
                Comparator.comparing(UserSummary::lastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(UserSummary::firstName, String.CASE_INSENSITIVE_ORDER);
    }

    public record CreateUserRequest(
            @NotBlank @Pattern(regexp = USERNAME_REGEX, message = USERNAME_MESSAGE) String username,
            @NotBlank @Size(min = 8, max = 100, message = "mindestens 8 Zeichen") String password,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotNull Long roleId) {
    }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            Long roleId,
            @NotNull UserStatus status) {
    }

    public record PasswordRequest(@NotBlank @Size(min = 8, max = 100, message = "mindestens 8 Zeichen") String password) {
    }
}
