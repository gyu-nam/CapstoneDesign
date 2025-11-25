package com.example.Cleanus.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface LedgerRepository extends JpaRepository<Ledger, Long> {
    boolean existsByGroup_Id(Long groupId);

    Optional<Ledger> findByGroup_OwnerUserId(Long ownerUserId);
    List<Ledger> findAll();
}
