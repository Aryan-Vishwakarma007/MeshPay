package com.upi.mesh.model;

public record PaymentInstruction(String senderUpiId, String receiverUpiId,
                                 long amountPaise, String nonce, long signedAt) {
}
