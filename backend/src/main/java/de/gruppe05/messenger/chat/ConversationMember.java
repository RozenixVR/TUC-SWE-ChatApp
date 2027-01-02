package de.gruppe05.messenger.chat;

import java.time.Instant;

import de.gruppe05.messenger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Mitgliedschaft eines Benutzers in einer Unterhaltung (inkl. Admin-Flag und Lesestatus).
 */
@Entity
@Table(name = "conversation_members",
        uniqueConstraints = @UniqueConstraint(columnNames = {"conversation_id", "user_id"}))
public class ConversationMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Gruppenadmin? (Bei Direktchats immer false) */
    @Column(nullable = false)
    private boolean admin;

    @Column(nullable = false)
    private Instant joinedAt = Instant.now();

    /** ID der zuletzt gelesenen Nachricht – daraus wird die Anzahl ungelesener Nachrichten berechnet. */
    private Long lastReadMessageId;

    protected ConversationMember() {
    }

    ConversationMember(Conversation conversation, User user, boolean admin) {
        this.conversation = conversation;
        this.user = user;
        this.admin = admin;
    }

    public void markRead(Long messageId) {
        if (messageId != null && (lastReadMessageId == null || messageId > lastReadMessageId)) {
            lastReadMessageId = messageId;
        }
    }

    public Long getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public User getUser() {
        return user;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(boolean admin) {
        this.admin = admin;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Long getLastReadMessageId() {
        return lastReadMessageId;
    }
}
