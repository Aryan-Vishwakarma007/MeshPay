package com.upi.mesh.service;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.upi.mesh.model.Account;
import com.upi.mesh.model.AccountStatus;
import com.upi.mesh.model.Transaction;
import com.upi.mesh.model.TransactionStatus;
import com.upi.mesh.repository.AccountRepository;
import com.upi.mesh.repository.TransactionRepository;

@Service
public class SettlementService {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final Clock clock;

    public SettlementService(AccountRepository accounts, TransactionRepository transactions,Clock clock) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.clock = clock;
    }

    // NOT concurrency-safe: fixed in M5
    @Transactional(rollbackFor = Exception.class)
    public SettlementResult settle(SettlementCommand cmd) {
        // input check
        if (cmd.amountPaise() <= 0 || cmd.senderUpiId().equalsIgnoreCase(cmd.receiverUpiId())) {
            SettlementResult rejected = SettlementResult.rejected(SettlementOutcome.REJECTED_INVALID_REQUEST, null,"Invalid amount or self-transfer");
            return rejected;
        }

        // accounts lao
        Account sender = accounts.findByUpiId(cmd.senderUpiId()).orElse(null);
        Account receiver = accounts.findByUpiId(cmd.receiverUpiId()).orElse(null);
        
        //agar acc_id invalid hove
        if (sender == null || receiver == null
                || sender.getStatus() != AccountStatus.ACTIVE
                || receiver.getStatus() != AccountStatus.ACTIVE) {
            SettlementResult rejected = SettlementResult.rejected(
                            SettlementOutcome.REJECTED_INVALID_ACCOUNT, null,
                            "Account missing or inactive");
            return rejected;
        }

        //  ledger row, shuru mein PROCESSING
        Transaction row = new Transaction(cmd.packetHash(), sender, receiver, cmd.amountPaise(), cmd.nonce(),TransactionStatus.PROCESSING, cmd.bridgeId(), cmd.signedAt());

        // balance kam hai to REJECTED row save karo
        if (sender.getBalancePaise() < cmd.amountPaise()) {
            row.markRejected("Insufficient funds", clock.instant());
            transactions.saveAndFlush(row);
            return SettlementResult.rejected(
                    SettlementOutcome.REJECTED_INSUFFICIENT_FUNDS, row.getId(),
                    "Insufficient funds");
        }

        //  paisa move karo
        sender.setBalancePaise(Math.subtractExact(sender.getBalancePaise(), cmd.amountPaise()));
        receiver.setBalancePaise(Math.addExact(receiver.getBalancePaise(), cmd.amountPaise()));

        //  SETTLED row save karo
        row.markSettled(clock.instant());
        transactions.saveAndFlush(row);
        return SettlementResult.settled(row.getId());
    }
}
