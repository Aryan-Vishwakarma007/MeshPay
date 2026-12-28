package com.upi.mesh.service;

import java.util.*;

import org.springframework.stereotype.Service;

import com.upi.mesh.model.MeshPacket;

@Service
public class MeshSimulator {

    public record Upload(String bridgeId, MeshPacket packet) {
    }

    private static final Set<String> BRIDGES = Set.of("phone-bridge-1", "phone-bridge-2");

    // deviceId -> (packetId -> packet)
    private final Map<String, Map<String, MeshPacket>> devices = new LinkedHashMap<>();

    public MeshSimulator() {
        for (String id : List.of("phone-alice", "phone-stranger-1", "phone-stranger-2",
                "phone-bridge-1", "phone-bridge-2")) {
            devices.put(id, new LinkedHashMap<>());
        }
    }

    public synchronized void inject(MeshPacket packet) {
        devices.get("phone-alice").put(packet.packetId(), packet);
    }

    public synchronized int gossip() {
        List<MeshPacket> snapshot = devices.values().stream()
                .flatMap(held -> held.values().stream()).toList();
        int transfers = 0;
        for (MeshPacket p : snapshot) {
            if (p.ttl() <= 0) continue;
            MeshPacket copy = new MeshPacket(p.packetId(), p.ttl() - 1, p.createdAt(), p.ciphertext());
            for (Map<String, MeshPacket> held : devices.values()) {
                if (held.putIfAbsent(copy.packetId(), copy) == null) transfers++;
            }
        }
        return transfers;
    }

    public synchronized List<Upload> bridgeUploads() {
        List<Upload> uploads = new ArrayList<>();
        BRIDGES.forEach(id -> devices.get(id).values()
                .forEach(p -> uploads.add(new Upload(id, p))));
        return uploads;
    }

    public synchronized Map<String, Integer> state() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        devices.forEach((id, held) -> counts.put(id, held.size()));
        return counts;
    }

    public synchronized void reset() {
        devices.values().forEach(Map::clear);
    }
}
