package com.upi.mesh.model;

import jakarta.validation.constraints.NotBlank;

public record MeshPacket(@NotBlank String packetId, int ttl, long createdAt,
                         @NotBlank String ciphertext) {
}
