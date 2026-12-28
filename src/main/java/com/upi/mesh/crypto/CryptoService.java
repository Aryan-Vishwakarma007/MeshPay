package com.upi.mesh.crypto;

import java.nio.ByteBuffer;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.*;
import javax.crypto.spec.*;

import org.springframework.stereotype.Service;

import com.upi.mesh.model.PaymentInstruction;

import tools.jackson.databind.json.JsonMapper;

// Packet = [256B RSA-encrypted AES key][12B IV][AES-GCM ciphertext + tag]
@Service
public class CryptoService {

    private static final String RSA = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
    private static final String AES = "AES/GCM/NoPadding";
    private static final OAEPParameterSpec OAEP = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);

    private final JsonMapper json;
    private final KeyPair keys;   // har restart pe nayi key (demo only)
    private final SecureRandom random = new SecureRandom();

    public CryptoService(JsonMapper json) throws GeneralSecurityException {
        this.json = json;
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        this.keys = generator.generateKeyPair();
    }

    public String encrypt(PaymentInstruction instruction) throws GeneralSecurityException {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey aesKey = generator.generateKey();

        byte[] iv = new byte[12];
        random.nextBytes(iv);
        Cipher aes = Cipher.getInstance(AES);
        aes.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
        byte[] body = aes.doFinal(json.writeValueAsBytes(instruction));

        Cipher rsa = Cipher.getInstance(RSA);
        rsa.init(Cipher.ENCRYPT_MODE, keys.getPublic(), OAEP);
        byte[] key = rsa.doFinal(aesKey.getEncoded());

        byte[] packet = ByteBuffer.allocate(key.length + iv.length + body.length)
                .put(key).put(iv).put(body).array();
        return Base64.getEncoder().encodeToString(packet);
    }

    public PaymentInstruction decrypt(byte[] packet) throws GeneralSecurityException {
        if (packet.length < 256 + 12 + 16) {
            throw new GeneralSecurityException("Packet too short");
        }
        Cipher rsa = Cipher.getInstance(RSA);
        rsa.init(Cipher.DECRYPT_MODE, keys.getPrivate(), OAEP);
        SecretKey aesKey = new SecretKeySpec(rsa.doFinal(packet, 0, 256), "AES");

        Cipher aes = Cipher.getInstance(AES);
        aes.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(128, packet, 256, 12));
        byte[] plain = aes.doFinal(packet, 268, packet.length - 268);
        return json.readValue(plain, PaymentInstruction.class);
    }

    // decoded bytes ka hash: base64 text badalne se duplicate check bypass nahi hoga
    public String hash(byte[] packet) throws GeneralSecurityException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(packet));
    }
}
