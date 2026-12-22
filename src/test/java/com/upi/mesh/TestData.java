package com.upi.mesh;

import com.upi.mesh.model.Account;
import com.upi.mesh.model.Transaction;
import com.upi.mesh.model.TransactionStatus;

import java.time.Instant;

public final class TestData {

    private TestData() {
    }

    // Valid account (balance >= 0)
    public static Account account(String upiId, long balancePaise) {
        return new Account(upiId, "Holder " + upiId, balancePaise);
    }

    // Valid transaction: test sirf ek cheez todega
    public static Transaction tx(String packetHash, Account sender, Account receiver,
                                 long amountPaise, String nonce) {
        return new Transaction(packetHash, sender, receiver, amountPaise, nonce,
                TransactionStatus.PROCESSING, "bridge-1", Instant.now());
    }

    // 64 hex chars (CHAR(64) ke liye), n ke hisaab se alag-alag
    public static String hash(int n) {
        return String.format("%064x", n);
    }
}