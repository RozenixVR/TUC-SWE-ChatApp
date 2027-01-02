package de.gruppe05.messenger.school;

import java.util.List;

import de.gruppe05.messenger.user.UserDtos.UserSummary;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class SchoolDtos {

    private SchoolDtos() {
    }

    public record SchoolClassDto(Long id, String name, List<UserSummary> members) {

        public static SchoolClassDto of(SchoolClass schoolClass) {
            return new SchoolClassDto(schoolClass.getId(), schoolClass.getName(),
                    schoolClass.getMembers().stream()
                            .map(UserSummary::of)
                            .sorted(UserSummary.BY_NAME)
                            .toList());
        }
    }

    public record ClassRequest(@NotBlank @Size(max = 50) String name) {
    }

    public record IdsRequest(@NotNull List<Long> ids) {
    }
}
