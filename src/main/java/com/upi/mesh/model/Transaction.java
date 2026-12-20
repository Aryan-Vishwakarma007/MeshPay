package com.upi.mesh.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "packet_hash", nullable = false, length = 64, updatable = false)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String packetHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_account_id", nullable = false, updatable = false)
    private Account sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_account_id", nullable = false, updatable = false)
    private Account receiver;

    @Column(name = "amount_paise", nullable = false, updatable = false)
    private long amountPaise;

    @Column(name = "nonce", nullable = false, length = 64, updatable = false)
    private String nonce;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TransactionStatus status;

    @Column(name = "reject_reason", length = 200)
    private String rejectReason;

    @Column(name = "bridge_id", length = 64, updatable = false)
    private String bridgeId;

    @Column(name = "signed_at", nullable = false, updatable = false)
    private Instant signedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    // JPA/proxy ke liye
    protected Transaction() {
    }

    public Transaction(String packetHash, Account sender, Account receiver,
                       long amountPaise, String nonce, TransactionStatus status,
                       String bridgeId, Instant signedAt) {
        this.packetHash = packetHash;
        this.sender = sender;
        this.receiver = receiver;
        this.amountPaise = amountPaise;
        this.nonce = nonce;
        this.status = status;
        this.bridgeId = bridgeId;
        this.signedAt = signedAt;
        this.createdAt = Instant.now();
    }

    // Ledger insert-only hai. Sirf status-flow (PROCESSING -> SETTLED/REJECTED) allowed.
    public void markSettled(Instant when) {
        requireProcessing();
        this.status = TransactionStatus.SETTLED;
        this.settledAt = when;
    }

    public void markRejected(String reason, Instant when) {
        requireProcessing();
        this.status = TransactionStatus.REJECTED;
        this.rejectReason = reason;
        this.settledAt = when;
    }

    private void requireProcessing() {
        if (status != TransactionStatus.PROCESSING) {
            throw new IllegalStateException("Transaction already " + status);
        }
    }

    public Long getId() { return id; }
    public String getPacketHash() { return packetHash; }
    public Account getSender() { return sender; }
    public Account getReceiver() { return receiver; }
    public long getAmountPaise() { return amountPaise; }
    public String getNonce() { return nonce; }
    public TransactionStatus getStatus() { return status; }
    public String getRejectReason() { return rejectReason; }
    public String getBridgeId() { return bridgeId; }
    public Instant getSignedAt() { return signedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSettledAt() { return settledAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction other)) return false;
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Transaction{id=" + id + ", amountPaise=" + amountPaise + ", status=" + status + "}";
    }
}
