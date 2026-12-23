package com.upi.mesh.service;

public record SettlementResult(
        SettlementOutcome outcome,
        Long transactionId,   // row nahi bani to null
        String reason         // success pe null
) {
    public static SettlementResult settled(Long transactionId) {
        return new SettlementResult(SettlementOutcome.SETTLED, transactionId, null);
    }

    public static SettlementResult rejected(SettlementOutcome outcome,
                                            Long transactionId,
                                            String reason) {
        return new SettlementResult(outcome, transactionId, reason);
    }
}
