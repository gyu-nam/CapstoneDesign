package com.example.Cleanus.transaction;

import com.example.Cleanus.account.Account;
import com.example.Cleanus.ledger.Ledger;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "transactions",
        indexes = {
                @Index(name = "idx_tx_ledger_dt", columnList = "ledger_id, tx_at"),
                @Index(name = "idx_tx_provider",  columnList = "provider_tx_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_tx_account_provider", columnNames = {"account_id", "provider_tx_id"})
        }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tx_account"))
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tx_ledger"))
    private Ledger ledger;

    @Column(name = "provider_tx_id", nullable = false, length = 100)
    private String providerTxId;

    @Column(name = "tx_at", nullable = false)
    private Instant txAt;

    @Column(name = "shop_name", nullable = false, length = 200)
    private String shopName;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /** keccak-256 leaf (0x + 64hex) */
    @Column(name = "leaf_hash", length = 66)
    private String leafHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (ledger == null && account != null) {
            ledger = account.getLedger();
        }
    }
}