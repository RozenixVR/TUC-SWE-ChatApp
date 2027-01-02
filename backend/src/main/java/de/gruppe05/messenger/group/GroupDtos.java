package de.gruppe05.messenger.group;

import java.util.List;

import de.gruppe05.messenger.chat.ConversationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class GroupDtos {

    private GroupDtos() {
    }

    /** type: GROUP (Gruppenchat) oder CHANNEL (Nachrichtenkanal). */
    public record CreateGroupRequest(@NotBlank @Size(max = 100) String name,
                                     ConversationType type,
                                     List<Long> memberIds) {
    }

    public record RenameGroupRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record AddMembersRequest(@NotNull List<Long> userIds) {
    }

    public record AdminRequest(boolean admin) {
    }
}
