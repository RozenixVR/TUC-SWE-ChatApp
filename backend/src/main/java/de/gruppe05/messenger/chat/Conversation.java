package de.gruppe05.messenger.chat;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import de.gruppe05.messenger.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Eine Unterhaltung: Direktchat, Gruppenchat oder Kanal.
 */
@Entity
@Table(name = "conversations")
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversationType type;

    /** Name der Gruppe/des Kanals (bei Direktchats leer). */
    @Column(length = 100)
    private String name;

    /** Nur bei Direktchats: "kleinereId_groessereId" – verhindert doppelte Chats. */
    @Column(unique = true, length = 50)
    private String directKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant lastMessageAt;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ConversationMember> members = new HashSet<>();

    protected Conversation() {
    }

    public Conversation(ConversationType type, String name, User createdBy) {
        this.type = type;
        this.name = name;
        this.createdBy = createdBy;
    }

    public static String directKeyFor(Long userA, Long userB) {
        return Math.min(userA, userB) + "_" + Math.max(userA, userB);
    }

    public ConversationMember addMember(User user, boolean admin) {
        ConversationMember member = new ConversationMember(this, user, admin);
        members.add(member);
        return member;
    }

    public void removeMember(ConversationMember member) {
        members.remove(member);
    }

    public Optional<ConversationMember> findMember(Long userId) {
        return members.stream().filter(m -> m.getUser().getId().equals(userId)).findFirst();
    }

    public long adminCount() {
        return members.stream().filter(ConversationMember::isAdmin).count();
    }

    public boolean isGroup() {
        return type == ConversationType.GROUP || type == ConversationType.CHANNEL;
    }

    public Long getId() {
        return id;
    }

    public ConversationType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDirectKey() {
        return directKey;
    }

    public void setDirectKey(String directKey) {
        this.directKey = directKey;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(Instant lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }

    /** Zeitpunkt der letzten Aktivität – für die Sortierung im Home-Bereich. */
    public Instant getLastActivityAt() {
        return lastMessageAt != null ? lastMessageAt : createdAt;
    }

    public Set<ConversationMember> getMembers() {
        return members;
    }
}
