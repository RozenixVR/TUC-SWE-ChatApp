package de.gruppe05.messenger.chat;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMemberRepository extends JpaRepository<ConversationMember, Long> {

    /** Alle Mitgliedschaften eines Benutzers -> Chatliste im Home-Bereich. */
    List<ConversationMember> findByUserId(Long userId);

    Optional<ConversationMember> findByConversationIdAndUserId(Long conversationId, Long userId);
}
