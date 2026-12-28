package com.upi.mesh.controller;

import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

import org.springframework.web.bind.annotation.*;

import com.upi.mesh.crypto.CryptoService;
import com.upi.mesh.model.*;
import com.upi.mesh.repository.AccountRepository;
import com.upi.mesh.repository.TransactionRepository;
import com.upi.mesh.service.IdempotencyService;
import com.upi.mesh.service.IngestionService;
import com.upi.mesh.service.MeshSimulator;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api")
public class ApiController {

    public record SendRequest(@NotBlank String senderUpiId, @NotBlank String receiverUpiId,
                              @Positive long amountPaise) {
    }

    public record TransactionView(Long id, String sender, String receiver, long amountPaise,
                                  TransactionStatus status, String rejectReason,
                                  String bridgeId, Instant settledAt) {
    }

    private final CryptoService crypto;
    private final MeshSimulator mesh;
    private final IngestionService ingestion;
    private final IdempotencyService idempotency;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final Clock clock;

    public ApiController(CryptoService crypto, MeshSimulator mesh, IngestionService ingestion,
            IdempotencyService idempotency, AccountRepository accounts,
            TransactionRepository transactions, Clock clock) {
        this.crypto = crypto;
        this.mesh = mesh;
        this.ingestion = ingestion;
        this.idempotency = idempotency;
        this.accounts = accounts;
        this.transactions = transactions;
        this.clock = clock;
    }

    @PostMapping("/demo/send")
    public MeshPacket send(@Valid @RequestBody SendRequest r) throws GeneralSecurityException {
        long now = clock.millis();
        String ciphertext = crypto.encrypt(new PaymentInstruction(r.senderUpiId(),
                r.receiverUpiId(), r.amountPaise(), UUID.randomUUID().toString(), now));
        MeshPacket packet = new MeshPacket(UUID.randomUUID().toString(), 5, now, ciphertext);
        mesh.inject(packet);
        return packet;
    }

    @PostMapping("/mesh/gossip")
    public Map<String, Object> gossip() {
        return Map.of("transfers", mesh.gossip(), "devices", mesh.state());
    }

    @GetMapping("/mesh/state")
    public Map<String, Integer> state() {
        return mesh.state();
    }

    @PostMapping("/mesh/flush")
    public List<IngestionService.IngestResult> flush() {
        return mesh.bridgeUploads().parallelStream()
                .map(u -> ingestion.ingest(u.packet(), u.bridgeId()))
                .toList();
    }

    @PostMapping("/mesh/reset")
    public Map<String, Integer> reset() {
        mesh.reset();
        idempotency.clear();
        return mesh.state();
    }

    @PostMapping("/bridge/ingest")
    public IngestionService.IngestResult ingest(@Valid @RequestBody MeshPacket packet,
            @RequestHeader(value = "X-Bridge-Node-Id", defaultValue = "unknown") String bridgeId) {
        return ingestion.ingest(packet, bridgeId);
    }

    @GetMapping("/accounts")
    public List<Account> accounts() {
        return accounts.findAll();
    }

    @GetMapping("/transactions")
    public List<TransactionView> transactions() {
        return transactions.findAllWithAccounts().stream()
                .sorted(Comparator.comparing(Transaction::getId).reversed())
                .limit(20)
                .map(t -> new TransactionView(t.getId(), t.getSender().getUpiId(),
                        t.getReceiver().getUpiId(), t.getAmountPaise(), t.getStatus(),
                        t.getRejectReason(), t.getBridgeId(), t.getSettledAt()))
                .toList();
    }
}
