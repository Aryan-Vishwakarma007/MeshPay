package com.upi.mesh.service;

import java.time.Instant;

public record SettlementCommand(
        String packetHash,                // duplicate pakadne ke liye unique
        String nonce,                     // har payment ka alag random text
        String senderUpiId,
        String receiverUpiId,
        long amountPaise,                 // primitive long, null nahi ho sakta
        Instant signedAt,                 // sender ne kab sign kiya
        String bridgeId                   // kis phone ne upload kiya
) {
}
