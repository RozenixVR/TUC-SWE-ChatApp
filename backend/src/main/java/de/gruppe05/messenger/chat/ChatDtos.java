package de.gruppe05.messenger.chat;

import java.time.Instant;
import java.util.List;

import de.gruppe05.messenger.user.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record MessageDto(Long id, Long conversationId, Long senderId, String senderName,
                             MessageType type, String content, Instant sentAt) {

        public static MessageDto of(Message message) {
            User sender = message.getSender();
            return new MessageDto(message.getId(), message.getConversation().getId(),
                    sender == null ? null : sender.getId(),
                    sender == null ? "Unbekannt" : sender.getFullName(),
                    message.getType(), message.getContent(), message.getSentAt());
        }
    }

    /** Ein Eintrag in der Chatliste im Home-Bereich. */
    public record ConversationSummaryDto(Long id, ConversationType type, String title,
                                         MessageDto lastMessage, long unreadCount, int memberCount,
                                         Instant lastActivityAt) {
    }

    public record MemberDto(Long userId, String firstName, String lastName, String roleDisplayName, boolean admin) {

        public static MemberDto of(ConversationMember member) {
            User user = member.getUser();
            return new MemberDto(user.getId(), user.getFirstName(), user.getLastName(),
                    user.getRole() == null ? null : user.getRole().getDisplayName(), member.isAdmin());
        }
    }

    /** Details einer Unterhaltung inkl. Mitglieder und was der aktuelle Benutzer darf. */
    public record ConversationDetailDto(Long id, ConversationType type, String title, String name,
                                        List<MemberDto> members, boolean currentUserIsAdmin,
                                        boolean canWrite, int maxMembers) {
    }

    public record OpenDirectRequest(@NotNull Long userId) {
    }

    public record SendMessageRequest(@NotBlank @Size(max = 4000) String content) {
    }

    public record ReadRequest(@NotNull Long messageId) {
    }
}
