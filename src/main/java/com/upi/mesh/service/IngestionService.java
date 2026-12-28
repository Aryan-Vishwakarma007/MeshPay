package com.upi.mesh.service;

import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.upi.mesh.crypto.CryptoService;
import com.upi.mesh.model.MeshPacket;
import com.upi.mesh.model.PaymentInstruction;
import com.upi.mesh.repository.TransactionRepository;

// hash -> claim -> decrypt -> freshness -> settle
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    public record IngestResult(String outcome, String reason, Long transactionId) {
    }

    private final CryptoService crypto;
    private final IdempotencyService idempotency;
    private final SettlementService settlement;
    private final TransactionRepository transactions;
    private final Clock clock;

    public IngestionService(CryptoService crypto, IdempotencyService idempotency,
            SettlementService settlement, TransactionRepository transactions, Clock clock) {
        this.crypto = crypto;
        this.idempotency = idempotency;
        this.settlement = settlement;
        this.transactions = transactions;
        this.clock = clock;
    }

    public IngestResult ingest(MeshPacket packet, String bridgeId) {
        String hash = null;
        boolean claimed = false;
        try {
            byte[] bytes = Base64.getDecoder().decode(packet.ciphertext());
            hash = crypto.hash(bytes);
            claimed = idempotency.claim(hash);
            if (!claimed) {
                return new IngestResult("DUPLICATE_DROPPED", null, null);
            }

            PaymentInstruction p = crypto.decrypt(bytes);
            if (blank(p.senderUpiId()) || blank(p.receiverUpiId())
                    || blank(p.nonce()) || p.nonce().length() > 64) {
                return invalid("bad_instruction");
            }

            Instant signedAt = Instant.ofEpochMilli(p.signedAt());
            Instant now = clock.instant();
            if (signedAt.isBefore(now.minusSeconds(86_400))) {
                return invalid("stale_packet");
            }
            if (signedAt.isAfter(now.plusSeconds(300))) {
                return invalid("future_dated");
            }

            String bridge = bridgeId.length() > 64 ? bridgeId.substring(0, 64) : bridgeId;
            SettlementResult result = settlement.settle(new SettlementCommand(hash, p.nonce(),
                    p.senderUpiId(), p.receiverUpiId(), p.amountPaise(), signedAt, bridge));
            return new IngestResult(result.outcome().name(), result.reason(), result.transactionId());

        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return invalid("decryption_failed");
        } catch (DataIntegrityViolationException e) {
            // restart/reset ke baad DB constraint duplicate pakadta hai
            return transactions.existsByPacketHash(hash)
                    ? new IngestResult("DUPLICATE_DROPPED", null, null)
                    : invalid("constraint_violation");
        } catch (RuntimeException e) {
            if (claimed) {
                idempotency.release(hash);   // retry allowed
            }
            log.error("Ingestion failed", e);
            return new IngestResult("ERROR", "retry_later", null);
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static IngestResult invalid(String reason) {
        return new IngestResult("INVALID", reason, null);
    }
}
