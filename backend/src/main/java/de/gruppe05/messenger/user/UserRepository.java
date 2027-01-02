package de.gruppe05.messenger.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    long countByRoleId(Long roleId);

    List<User> findAllByOrderByLastNameAscFirstNameAsc();

    List<User> findByStatusOrderByLastNameAscFirstNameAsc(UserStatus status);
}
