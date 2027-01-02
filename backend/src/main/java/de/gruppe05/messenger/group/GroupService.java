package de.gruppe05.messenger.group;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.chat.ChatDtos.ConversationDetailDto;
import de.gruppe05.messenger.chat.ChatService;
import de.gruppe05.messenger.chat.Conversation;
import de.gruppe05.messenger.chat.ConversationMember;
import de.gruppe05.messenger.chat.ConversationRepository;
import de.gruppe05.messenger.chat.ConversationType;
import de.gruppe05.messenger.chat.MessageRepository;
import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.communication.CommunicationPolicy;
import de.gruppe05.messenger.group.GroupDtos.CreateGroupRequest;
import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserRepository;

/**
 * Gruppenverwaltung: Gruppen/Kanäle erstellen, Mitglieder hinzufügen/entfernen, Admins festlegen.
 *
 * Regeln:
 * - Der Ersteller ist automatisch Gruppenadmin.
 * - Admins können weitere Admins festlegen; es muss immer mindestens ein Admin in der Gruppe sein.
 * - Maximale Gruppengröße: messenger.groups.max-members (Standard 30).
 * - Hinzufügen nur von Personen, die der Admin laut Kommunikationsregeln anschreiben darf.
 */
@Service
@Transactional
public class GroupService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final CommunicationPolicy policy;
    private final ChatService chatService;
    private final int maxMembers;

    public GroupService(ConversationRepository conversationRepository,
                        MessageRepository messageRepository,
                        UserRepository userRepository,
                        CommunicationPolicy policy,
                        ChatService chatService,
                        @Value("${messenger.groups.max-members}") int maxMembers) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.policy = policy;
        this.chatService = chatService;
        this.maxMembers = maxMembers;
    }

    public ConversationDetailDto createGroup(Long userId, CreateGroupRequest request) {
        User creator = getUser(userId);
        ConversationType type = request.type() == null ? ConversationType.GROUP : request.type();
        if (type == ConversationType.DIRECT) {
            throw ApiException.badRequest("Ungültiger Gruppentyp");
        }
        Permission needed = type == ConversationType.CHANNEL ? Permission.CHANNEL_CREATE : Permission.GROUP_CREATE;
        if (creator.getRole() == null || !creator.getRole().has(needed)) {
            throw ApiException.forbidden(type == ConversationType.CHANNEL
                    ? "Du darfst keine Kanäle erstellen"
                    : "Du darfst keine Gruppen erstellen");
        }

        Set<Long> memberIds = new LinkedHashSet<>(request.memberIds() == null ? List.of() : request.memberIds());
        memberIds.remove(userId);
        if (memberIds.size() + 1 > maxMembers) {
            throw ApiException.badRequest("Eine Gruppe darf höchstens " + maxMembers + " Mitglieder haben");
        }

        Conversation group = new Conversation(type, request.name().trim(), creator);
        ConversationMember creatorMembership = group.addMember(creator, true);
        for (Long memberId : memberIds) {
            User member = getUser(memberId);
            requireMayAdd(creator, member);
            group.addMember(member, false);
        }
        conversationRepository.save(group);
        return chatService.toDetail(creatorMembership);
    }

    public ConversationDetailDto renameGroup(Long userId, Long groupId, String name) {
        ConversationMember admin = requireGroupAdmin(groupId, userId);
        admin.getConversation().setName(name.trim());
        return chatService.toDetail(admin);
    }

    public void deleteGroup(Long userId, Long groupId) {
        ConversationMember admin = requireGroupAdmin(groupId, userId);
        deleteConversation(admin.getConversation());
    }

    public ConversationDetailDto addMembers(Long userId, Long groupId, List<Long> userIds) {
        ConversationMember actor = requireGroupAdmin(groupId, userId);
        Conversation group = actor.getConversation();

        List<User> toAdd = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(userIds)) {
            if (group.findMember(id).isPresent()) {
                continue; // schon Mitglied
            }
            User user = getUser(id);
            requireMayAdd(actor.getUser(), user);
            toAdd.add(user);
        }
        if (group.getMembers().size() + toAdd.size() > maxMembers) {
            throw ApiException.badRequest("Eine Gruppe darf höchstens " + maxMembers + " Mitglieder haben");
        }
        toAdd.forEach(user -> group.addMember(user, false));
        return chatService.toDetail(actor);
    }

    /**
     * Mitglied entfernen (nur Admins) oder selbst austreten (memberUserId == eigene ID).
     * @return aktualisierte Gruppe oder leer, wenn man selbst ausgetreten ist / die Gruppe gelöscht wurde
     */
    public Optional<ConversationDetailDto> removeMember(Long userId, Long groupId, Long memberUserId) {
        ConversationMember actor = chatService.requireMember(groupId, userId);
        Conversation group = actor.getConversation();
        requireGroup(group);

        boolean leaving = userId.equals(memberUserId);
        if (!leaving && !actor.isAdmin()) {
            throw ApiException.forbidden("Nur Gruppenadmins können Mitglieder entfernen");
        }
        ConversationMember target = group.findMember(memberUserId)
                .orElseThrow(() -> ApiException.notFound("Mitglied nicht gefunden"));

        if (group.getMembers().size() == 1) {
            // Letztes Mitglied tritt aus -> Gruppe wird gelöscht
            deleteConversation(group);
            return Optional.empty();
        }
        if (target.isAdmin() && group.adminCount() == 1) {
            throw ApiException.conflict(
                    "Mindestens ein Admin muss in der Gruppe bleiben. Bitte zuerst ein anderes Mitglied zum Admin machen.");
        }
        group.removeMember(target);
        return leaving ? Optional.empty() : Optional.of(chatService.toDetail(actor));
    }

    public ConversationDetailDto setAdmin(Long userId, Long groupId, Long memberUserId, boolean admin) {
        ConversationMember actor = requireGroupAdmin(groupId, userId);
        Conversation group = actor.getConversation();
        ConversationMember target = group.findMember(memberUserId)
                .orElseThrow(() -> ApiException.notFound("Mitglied nicht gefunden"));
        if (!admin && target.isAdmin() && group.adminCount() == 1) {
            throw ApiException.conflict("Mindestens ein Admin muss in der Gruppe bleiben");
        }
        target.setAdmin(admin);
        return chatService.toDetail(actor);
    }

    // ---------- intern ----------

    private ConversationMember requireGroupAdmin(Long groupId, Long userId) {
        ConversationMember member = chatService.requireMember(groupId, userId);
        requireGroup(member.getConversation());
        if (!member.isAdmin()) {
            throw ApiException.forbidden("Nur Gruppenadmins dürfen das");
        }
        return member;
    }

    private void requireGroup(Conversation conversation) {
        if (!conversation.isGroup()) {
            throw ApiException.badRequest("Das ist kein Gruppenchat");
        }
    }

    private void requireMayAdd(User actor, User user) {
        if (!user.isActive()) {
            throw ApiException.badRequest(user.getFullName() + " hat kein aktives Konto");
        }
        if (!policy.canInitiate(actor, user)) {
            throw ApiException.forbidden("Du darfst " + user.getFullName()
                    + " laut Kommunikationsregeln nicht hinzufügen");
        }
    }

    private void deleteConversation(Conversation conversation) {
        messageRepository.deleteAllInConversation(conversation.getId());
        conversationRepository.delete(conversation);
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
    }
}
