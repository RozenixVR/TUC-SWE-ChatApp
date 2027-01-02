package de.gruppe05.messenger.role;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datenobjekte (DTOs) für die Rollen-API. */
public final class RoleDtos {

    private RoleDtos() {
    }

    public record RoleDto(Long id, String name, String displayName, Set<Permission> permissions, long userCount) {
    }

    public record CreateRoleRequest(
            @NotBlank @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$",
                    message = "nur Großbuchstaben, Ziffern und _ (z.B. SOZIALARBEIT)") String name,
            @NotBlank @Size(max = 100) String displayName,
            @NotNull Set<Permission> permissions) {
    }

    public record UpdateRoleRequest(
            @NotBlank @Size(max = 100) String displayName,
            @NotNull Set<Permission> permissions) {
    }

    public record RuleDto(Long id, Long fromRoleId, String fromRoleName,
                          Long toRoleId, String toRoleName, CommunicationScope scope) {

        static RuleDto of(CommunicationRule rule) {
            return new RuleDto(rule.getId(),
                    rule.getFromRole().getId(), rule.getFromRole().getDisplayName(),
                    rule.getToRole().getId(), rule.getToRole().getDisplayName(),
                    rule.getScope());
        }
    }

    public record RuleRequest(@NotNull Long fromRoleId, @NotNull Long toRoleId, @NotNull CommunicationScope scope) {
    }
}
