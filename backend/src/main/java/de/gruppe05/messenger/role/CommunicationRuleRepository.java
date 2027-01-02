package de.gruppe05.messenger.role;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunicationRuleRepository extends JpaRepository<CommunicationRule, Long> {

    Optional<CommunicationRule> findByFromRoleIdAndToRoleId(Long fromRoleId, Long toRoleId);

    List<CommunicationRule> findByFromRoleId(Long fromRoleId);

    void deleteByFromRoleIdOrToRoleId(Long fromRoleId, Long toRoleId);
}
