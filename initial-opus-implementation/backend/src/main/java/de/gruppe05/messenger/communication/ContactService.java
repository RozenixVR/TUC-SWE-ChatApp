package de.gruppe05.messenger.communication;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserDtos.UserSummary;
import de.gruppe05.messenger.user.UserRepository;
import de.gruppe05.messenger.user.UserStatus;

@Service
@Transactional(readOnly = true)
public class ContactService {

    private final UserRepository userRepository;
    private final CommunicationPolicy policy;

    public ContactService(UserRepository userRepository, CommunicationPolicy policy) {
        this.userRepository = userRepository;
        this.policy = policy;
    }

    public List<UserSummary> contactsOf(Long userId) {
        User me = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
        // MVP: Filterung in Java. Bei sehr vielen Nutzern später per SQL-Abfrage optimieren.
        return userRepository.findByStatusOrderByLastNameAscFirstNameAsc(UserStatus.ACTIVE).stream()
                .filter(other -> policy.canInitiate(me, other))
                .map(UserSummary::of)
                .toList();
    }
}
