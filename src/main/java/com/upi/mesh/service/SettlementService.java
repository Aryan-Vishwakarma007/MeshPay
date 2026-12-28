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

    public SettlementService(AccountRepository accounts, TransactionRepository transactions, Clock clock) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Transactional(rollbackFor = Exception.class)
    public SettlementResult settle(SettlementCommand cmd) {
        if (cmd.amountPaise() <= 0 || cmd.senderUpiId().equalsIgnoreCase(cmd.receiverUpiId())) {
            return SettlementResult.rejected(SettlementOutcome.REJECTED_INVALID_REQUEST, null,
                    "Invalid amount or self-transfer");
        }

        // hamesha same order mein lock, taaki deadlock na ho
        boolean senderFirst = cmd.senderUpiId().compareToIgnoreCase(cmd.receiverUpiId()) < 0;
        Account first = accounts.findForUpdate(senderFirst ? cmd.senderUpiId() : cmd.receiverUpiId()).orElse(null);
        Account second = accounts.findForUpdate(senderFirst ? cmd.receiverUpiId() : cmd.senderUpiId()).orElse(null);
        Account sender = senderFirst ? first : second;
        Account receiver = senderFirst ? second : first;

        if (sender == null || receiver == null
                || sender.getStatus() != AccountStatus.ACTIVE
                || receiver.getStatus() != AccountStatus.ACTIVE) {
            return SettlementResult.rejected(SettlementOutcome.REJECTED_INVALID_ACCOUNT, null,
                    "Account missing or inactive");
        }

        Transaction row = new Transaction(cmd.packetHash(), sender, receiver, cmd.amountPaise(),
                cmd.nonce(), TransactionStatus.PROCESSING, cmd.bridgeId(), cmd.signedAt());

        if (sender.getBalancePaise() < cmd.amountPaise()) {
            row.markRejected("Insufficient funds", clock.instant());
            transactions.saveAndFlush(row);
            return SettlementResult.rejected(SettlementOutcome.REJECTED_INSUFFICIENT_FUNDS,
                    row.getId(), "Insufficient funds");
        }

        sender.setBalancePaise(Math.subtractExact(sender.getBalancePaise(), cmd.amountPaise()));
        receiver.setBalancePaise(Math.addExact(receiver.getBalancePaise(), cmd.amountPaise()));

        row.markSettled(clock.instant());
        transactions.saveAndFlush(row);
        return SettlementResult.settled(row.getId());
    }
}
