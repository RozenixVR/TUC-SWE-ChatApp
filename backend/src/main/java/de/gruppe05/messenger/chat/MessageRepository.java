package de.gruppe05.messenger.chat;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** Neueste Nachrichten (absteigend) – beim Öffnen eines Chats. */
    List<Message> findByConversationIdOrderByIdDesc(Long conversationId, Pageable pageable);

    /** Ältere Nachrichten nachladen (Scrollen nach oben). */
    List<Message> findByConversationIdAndIdLessThanOrderByIdDesc(Long conversationId, Long beforeId, Pageable pageable);

    /** Neue Nachrichten seit der letzten bekannten ID (Polling). */
    List<Message> findByConversationIdAndIdGreaterThanOrderByIdAsc(Long conversationId, Long afterId, Pageable pageable);

    Optional<Message> findFirstByConversationIdOrderByIdDesc(Long conversationId);

    /** Ungelesene Nachrichten anderer Mitglieder. */
    long countByConversationIdAndIdGreaterThanAndSenderIdNot(Long conversationId, Long afterId, Long senderId);

    @Modifying
    @Query("delete from Message m where m.conversation.id = :conversationId")
    void deleteAllInConversation(@Param("conversationId") Long conversationId);
}
