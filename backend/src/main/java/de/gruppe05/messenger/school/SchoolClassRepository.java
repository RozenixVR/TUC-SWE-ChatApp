package de.gruppe05.messenger.school;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<SchoolClass> findAllByOrderByNameAsc();
}
