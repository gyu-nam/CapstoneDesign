package com.example.Cleanus.transaction;

import com.example.Cleanus.batch.Batch;
import com.example.Cleanus.batch.BatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class TransactionController {

    private final TransactionRepository txRepo;
    private final BatchRepository batchRepo;

    @GetMapping("/ledgers/{ledgerId}/transactions")
    public ResponseEntity<?> list(@PathVariable Long ledgerId) {
        var list = txRepo.findByLedgerIdAndTxAtBetween(ledgerId, Instant.EPOCH, Instant.now());

        var latestAnchored = batchRepo.findTopByLedgerIdOrderByToAtDesc(ledgerId).orElse(null);

        List<Map<String, Object>> items = new ArrayList<>();
        for (var t : list) {
            items.add(Map.of(
                    "id", t.getId(),
                    "providerTxId", t.getProviderTxId(),
                    "txAt", t.getTxAt(),
                    "shopName", t.getShopName(),
                    "amount", t.getAmount(),
                    "leafHash", t.getLeafHash()
            ));
        }

        Map<String, Object> anchorInfo = latestAnchored == null ? null : Map.of(
                "merkleRoot", latestAnchored.getMerkleRoot(),
                "txHash", latestAnchored.getOnchainTxHash(),
                "blockNumber", latestAnchored.getBlockNumber(),
                "status", latestAnchored.getStatus().name()
        );

        return ResponseEntity.ok(Map.of(
                "transactions", items,
                "anchor", anchorInfo
        ));
    }


    @GetMapping("/transactions/{txId}/proof")
    public ResponseEntity<?> proof(@PathVariable Long txId) {
        var tx = txRepo.findById(txId).orElseThrow();

        Batch batch = batchRepo
                .findTopByLedgerIdAndFromAtLessThanEqualAndToAtGreaterThanEqualOrderByToAtDesc(
                        tx.getLedger().getId(), tx.getTxAt(), tx.getTxAt())
                .orElse(null);

        if (batch == null) {
            return ResponseEntity.badRequest().body("해당 트랜잭션을 포함하는 배치를 찾을 수 없습니다.");
        }

        var txs = txRepo.findByLedgerIdAndTxAtBetween(tx.getLedger().getId()
                , batch.getFromAt(), batch.getToAt());
        txs.sort(Comparator
                .comparing(Transaction::getTxAt)
                .thenComparing(Transaction::getProviderTxId)
                .thenComparing(Transaction::getAmount, Comparator.nullsFirst(BigDecimal::compareTo)));

        List<String> leaves = new ArrayList<>();
        int targetIndex = -1;
        for (int i = 0; i < txs.size(); i++) {
            var it = txs.get(i);
            leaves.add(it.getLeafHash());
            if (Objects.equals(it.getId(), txId)) targetIndex = i;
        }
        if (targetIndex < 0) {
            return ResponseEntity.badRequest().body("배치 내 트랜잭션 정렬 중 대상이 누락되었습니다.");
        }

        List<String> level = new ArrayList<>(leaves);
        List<String> proof = new ArrayList<>();
        int idx = targetIndex;

        while (level.size() > 1) {
            List<String> next = new ArrayList<>();
            for (int i = 0; i < level.size(); i += 2) {
                String L = level.get(i);
                String R = (i + 1 < level.size()) ? level.get(i + 1) : L;
                if (i == idx || i + 1 == idx) {
                    boolean isRight = (i + 1 == idx);
                    String sibling = isRight ? L : R;
                    proof.add(sibling);
                    idx = i / 2;
                }
                next.add(merge(L, R));
            }
            level = next;
        }

        String merkleRoot = level.get(0);

        return ResponseEntity.ok(Map.of(
                "txId", txId,
                "leafHash", tx.getLeafHash(),
                "proof", proof,
                "merkleRoot", merkleRoot,
                "batchId", batch.getId(),
                "batchFrom", batch.getFromAt(),
                "batchTo", batch.getToAt()
        ));
    }

    private String merge(String l, String r) {
        return com.example.Cleanus.merkle.Merkle.nextLevel(List.of(l, r)).get(0);
    }
}