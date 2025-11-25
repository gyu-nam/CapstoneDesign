package com.example.Cleanus.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction,Long> {
    // Mock API로 부터 받아온 이 거래(providerTxId)가 이미 Ledger안에 저장되어 있는지 확인. (멱등성 체크)
    boolean existsByAccountIdAndProviderTxId(Long accountId, String providerTxId);

    // Batch 봉인(Seal)에 사용. (특정 기간 동안 발생한 거래를 모은다.)
    List<Transaction> findByLedgerIdAndTxAtBetween(Long ledgerId, Instant from, Instant to);
    List<Transaction> findAllByLedgerIdAndProviderTxIdIn(Long ledgerId, Collection<String> providerTxIds);
}
