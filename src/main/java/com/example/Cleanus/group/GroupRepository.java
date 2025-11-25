package com.example.Cleanus.group;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupRepository extends JpaRepository<Group, Long> {
    boolean existsByName(String name);
    Optional<Group> findByOwnerUserId(Long ownerUserId);
    List<Group> findByNameContainingIgnoreCase(String namePart);
}
