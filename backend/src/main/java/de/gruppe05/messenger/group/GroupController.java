package de.gruppe05.messenger.group;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.chat.ChatDtos.ConversationDetailDto;
import de.gruppe05.messenger.group.GroupDtos.AddMembersRequest;
import de.gruppe05.messenger.group.GroupDtos.AdminRequest;
import de.gruppe05.messenger.group.GroupDtos.CreateGroupRequest;
import de.gruppe05.messenger.group.GroupDtos.RenameGroupRequest;
import de.gruppe05.messenger.security.AuthUser;
import jakarta.validation.Valid;

/**
 * Gruppenverwaltung. Gruppen lesen/Nachrichten schreiben läuft über /api/conversations.
 */
@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationDetailDto create(@AuthenticationPrincipal AuthUser me,
                                        @Valid @RequestBody CreateGroupRequest request) {
        return groupService.createGroup(me.id(), request);
    }

    @PutMapping("/{id}")
    public ConversationDetailDto rename(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                        @Valid @RequestBody RenameGroupRequest request) {
        return groupService.renameGroup(me.id(), id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        groupService.deleteGroup(me.id(), id);
    }

    /** Mitglieder hinzufügen ("einladen"): {"userIds": [4, 9]} */
    @PostMapping("/{id}/members")
    public ConversationDetailDto addMembers(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                            @Valid @RequestBody AddMembersRequest request) {
        return groupService.addMembers(me.id(), id, request.userIds());
    }

    /** Mitglied entfernen – mit der eigenen ID = Gruppe verlassen. */
    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<ConversationDetailDto> removeMember(@AuthenticationPrincipal AuthUser me,
                                                              @PathVariable Long id,
                                                              @PathVariable Long userId) {
        return groupService.removeMember(me.id(), id, userId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** Admin-Rechte vergeben/entziehen: {"admin": true} */
    @PutMapping("/{id}/members/{userId}/admin")
    public ConversationDetailDto setAdmin(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                          @PathVariable Long userId, @RequestBody AdminRequest request) {
        return groupService.setAdmin(me.id(), id, userId, request.admin());
    }
}
