package de.gruppe05.messenger.chat;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.chat.ChatDtos.ConversationDetailDto;
import de.gruppe05.messenger.chat.ChatDtos.ConversationSummaryDto;
import de.gruppe05.messenger.chat.ChatDtos.MessageDto;
import de.gruppe05.messenger.chat.ChatDtos.OpenDirectRequest;
import de.gruppe05.messenger.chat.ChatDtos.ReadRequest;
import de.gruppe05.messenger.chat.ChatDtos.SendMessageRequest;
import de.gruppe05.messenger.security.AuthUser;
import jakarta.validation.Valid;

/**
 * Chats (Direkt- und Gruppenchats) und Nachrichten.
 */
@RestController
@RequestMapping("/api/conversations")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /** Chatliste für den Home-Bereich. */
    @GetMapping
    public List<ConversationSummaryDto> list(@AuthenticationPrincipal AuthUser me) {
        return chatService.listConversations(me.id());
    }

    /** Direktchat mit einer Person öffnen/anlegen: {"userId": 5} */
    @PostMapping("/direct")
    public ConversationSummaryDto openDirect(@AuthenticationPrincipal AuthUser me,
                                             @Valid @RequestBody OpenDirectRequest request) {
        return chatService.openDirectConversation(me.id(), request.userId());
    }

    @GetMapping("/{id}")
    public ConversationDetailDto get(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return chatService.getConversation(me.id(), id);
    }

    /** GET /api/conversations/7/messages?after=120  bzw. ?before=80&limit=50 */
    @GetMapping("/{id}/messages")
    public List<MessageDto> messages(@AuthenticationPrincipal AuthUser me,
                                     @PathVariable Long id,
                                     @RequestParam(required = false) Long after,
                                     @RequestParam(required = false) Long before,
                                     @RequestParam(required = false) Integer limit) {
        return chatService.getMessages(me.id(), id, after, before, limit);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto send(@AuthenticationPrincipal AuthUser me,
                           @PathVariable Long id,
                           @Valid @RequestBody SendMessageRequest request) {
        return chatService.sendMessage(me.id(), id, request.content());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal AuthUser me,
                         @PathVariable Long id,
                         @Valid @RequestBody ReadRequest request) {
        chatService.markRead(me.id(), id, request.messageId());
    }
}
