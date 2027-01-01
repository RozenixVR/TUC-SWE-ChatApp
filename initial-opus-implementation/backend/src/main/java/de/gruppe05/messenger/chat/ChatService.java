package de.gruppe05.messenger.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.chat.ChatDtos.ConversationDetailDto;
import de.gruppe05.messenger.chat.ChatDtos.ConversationSummaryDto;
import de.gruppe05.messenger.chat.ChatDtos.MemberDto;
import de.gruppe05.messenger.chat.ChatDtos.MessageDto;
import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.communication.CommunicationPolicy;
import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserRepository;

/**
 * Unterhaltungen und Nachrichten: Chatliste, Direktchats, Nachrichten senden/lesen.
 */
@Service
@Transactional
public class ChatService {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 100;

    private final ConversationRepository conversationRepository;
    private final ConversationMemberRepository memberRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final CommunicationPolicy policy;
    private final int maxMessageLength;
    private final int maxGroupMembers;

    public ChatService(ConversationRepository conversationRepository,
                       ConversationMemberRepository memberRepository,
                       MessageRepository messageRepository,
                       UserRepository userRepository,
                       CommunicationPolicy policy,
                       @Value("${messenger.messages.max-length}") int maxMessageLength,
                       @Value("${messenger.groups.max-members}") int maxGroupMembers) {
        this.conversationRepository = conversationRepository;
        this.memberRepository = memberRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.policy = policy;
        this.maxMessageLength = maxMessageLength;
        this.maxGroupMembers = maxGroupMembers;
    }

    /** Alle Chats und Gruppen des Benutzers, neueste Aktivität zuerst (Home-Bereich). */
    @Transactional(readOnly = true)
    public List<ConversationSummaryDto> listConversations(Long userId) {
        return memberRepository.findByUserId(userId).stream()
                .map(this::toSummary)
                .sorted(Comparator.comparing(ConversationSummaryDto::lastActivityAt).reversed())
                .toList();
    }

    /** Öffnet den Direktchat mit einer Person – legt ihn an, falls er noch nicht existiert. */
    public ConversationSummaryDto openDirectConversation(Long userId, Long targetUserId) {
        User me = getUser(userId);
        User target = getUser(targetUserId);
        if (me.getRole() == null || !me.getRole().has(Permission.DIRECT_MESSAGE)) {
            throw ApiException.forbidden("Du darfst keine Direktnachrichten schreiben");
        }

        String key = Conversation.directKeyFor(me.getId(), target.getId());
        Optional<Conversation> existing = conversationRepository.findByDirectKey(key);
        if (existing.isPresent()) {
            return toSummary(existing.get().findMember(userId).orElseThrow());
        }
        if (!policy.canInitiate(me, target)) {
            throw ApiException.forbidden("Du darfst diese Person nicht anschreiben");
        }

        Conversation conversation = new Conversation(ConversationType.DIRECT, null, me);
        conversation.setDirectKey(key);
        ConversationMember myMembership = conversation.addMember(me, false);
        conversation.addMember(target, false);
        conversationRepository.save(conversation);
        return toSummary(myMembership);
    }

    @Transactional(readOnly = true)
    public ConversationDetailDto getConversation(Long userId, Long conversationId) {
        return toDetail(requireMember(conversationId, userId));
    }

    /**
     * Nachrichten laden:
     * - ohne Parameter: die neuesten {@code limit} Nachrichten
     * - {@code before}: ältere Nachrichten vor dieser ID
     * - {@code after}: neue Nachrichten nach dieser ID (für Polling)
     * Ergebnis ist immer aufsteigend (alt -> neu) sortiert.
     */
    @Transactional(readOnly = true)
    public List<MessageDto> getMessages(Long userId, Long conversationId, Long after, Long before, Integer limit) {
        requireMember(conversationId, userId);
        int size = limit == null ? DEFAULT_PAGE_SIZE : Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
        PageRequest page = PageRequest.of(0, size);

        if (after != null) {
            return messageRepository.findByConversationIdAndIdGreaterThanOrderByIdAsc(conversationId, after, page)
                    .stream().map(MessageDto::of).toList();
        }
        List<Message> newestFirst = before != null
                ? messageRepository.findByConversationIdAndIdLessThanOrderByIdDesc(conversationId, before, page)
                : messageRepository.findByConversationIdOrderByIdDesc(conversationId, page);
        List<MessageDto> result = new ArrayList<>(newestFirst.stream().map(MessageDto::of).toList());
        Collections.reverse(result);
        return result;
    }

    public MessageDto sendMessage(Long userId, Long conversationId, String content) {
        ConversationMember member = requireMember(conversationId, userId);
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) {
            throw ApiException.badRequest("Nachricht darf nicht leer sein");
        }
        if (text.length() > maxMessageLength) {
            throw ApiException.badRequest("Nachricht ist zu lang (max. " + maxMessageLength + " Zeichen)");
        }
        String reason = whyCannotWrite(member);
        if (reason != null) {
            throw ApiException.forbidden(reason);
        }

        Conversation conversation = member.getConversation();
        Message message = messageRepository.save(
                new Message(conversation, member.getUser(), MessageType.TEXT, text));
        conversation.setLastMessageAt(message.getSentAt());
        member.markRead(message.getId());
        return MessageDto.of(message);
    }

    /** Lesestatus setzen (alle Nachrichten bis einschließlich messageId gelesen). */
    public void markRead(Long userId, Long conversationId, Long messageId) {
        requireMember(conversationId, userId).markRead(messageId);
    }

    // ---------- auch vom Gruppen-Modul genutzt ----------

    /** Liefert die Mitgliedschaft oder 404 – Nicht-Mitglieder sehen die Unterhaltung nicht. */
    public ConversationMember requireMember(Long conversationId, Long userId) {
        return memberRepository.findByConversationIdAndUserId(conversationId, userId)
                .orElseThrow(() -> ApiException.notFound("Unterhaltung nicht gefunden"));
    }

    public ConversationDetailDto toDetail(ConversationMember me) {
        Conversation conversation = me.getConversation();
        List<MemberDto> members = conversation.getMembers().stream()
                .map(MemberDto::of)
                .sorted(Comparator.comparing(MemberDto::admin).reversed()
                        .thenComparing(MemberDto::lastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(MemberDto::firstName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new ConversationDetailDto(conversation.getId(), conversation.getType(),
                titleFor(conversation, me.getUser()), conversation.getName(), members,
                me.isAdmin(), whyCannotWrite(me) == null, maxGroupMembers);
    }

    // ---------- intern ----------

    /** null = darf schreiben, sonst Begründung. */
    private String whyCannotWrite(ConversationMember member) {
        Conversation conversation = member.getConversation();
        User sender = member.getUser();
        return switch (conversation.getType()) {
            case DIRECT -> {
                if (sender.getRole() == null || !sender.getRole().has(Permission.DIRECT_MESSAGE)) {
                    yield "Du darfst keine Direktnachrichten schreiben";
                }
                User other = otherMember(conversation, sender);
                if (other == null || !policy.canCommunicate(sender, other)) {
                    yield "Ihr dürft aktuell nicht miteinander schreiben";
                }
                yield null;
            }
            case GROUP -> null;
            case CHANNEL -> member.isAdmin() ? null : "In Kanälen können nur Admins schreiben";
        };
    }

    private ConversationSummaryDto toSummary(ConversationMember member) {
        Conversation conversation = member.getConversation();
        MessageDto last = messageRepository.findFirstByConversationIdOrderByIdDesc(conversation.getId())
                .map(MessageDto::of)
                .orElse(null);
        long lastRead = member.getLastReadMessageId() == null ? 0L : member.getLastReadMessageId();
        long unread = messageRepository.countByConversationIdAndIdGreaterThanAndSenderIdNot(
                conversation.getId(), lastRead, member.getUser().getId());
        return new ConversationSummaryDto(conversation.getId(), conversation.getType(),
                titleFor(conversation, member.getUser()), last, unread,
                conversation.getMembers().size(), conversation.getLastActivityAt());
    }

    private String titleFor(Conversation conversation, User viewer) {
        if (conversation.getType() != ConversationType.DIRECT) {
            return conversation.getName();
        }
        User other = otherMember(conversation, viewer);
        return other == null ? "Unbekannt" : other.getFullName();
    }

    private User otherMember(Conversation conversation, User me) {
        return conversation.getMembers().stream()
                .map(ConversationMember::getUser)
                .filter(u -> !u.getId().equals(me.getId()))
                .findFirst()
                .orElse(null);
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
    }
}
