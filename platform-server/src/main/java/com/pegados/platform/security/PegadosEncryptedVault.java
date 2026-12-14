package com.pegados.platform.security;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * PEGADOS encrypted local vault.
 * AES-256-GCM; key is injected by the deployment and never persisted by this class.
 * This is a single-process local vault, not a distributed database.
 */
public final class PegadosEncryptedVault {
    private static final byte[] MAGIC = new byte[] {'P','G','V','1'};
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int MAX_CIPHERTEXT = 16 * 1024 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Path file;
    private final Path temp;
    private final byte[] key;

    public PegadosEncryptedVault(Path file, byte[] key) {
        if (file == null) throw new IllegalArgumentException("vault path required");
        if (key == null || key.length != 32)
            throw new IllegalArgumentException("AES-256 key must contain exactly 32 bytes");
        this.file = file.toAbsolutePath().normalize();
        this.temp = this.file.resolveSibling(this.file.getFileName() + ".tmp");
        this.key = key.clone();
    }

    public synchronized void write(byte[] plaintext) throws Exception {
        if (plaintext == null || plaintext.length > MAX_CIPHERTEXT - 64)
            throw new IllegalArgumentException("vault payload is missing or too large");
        byte[] nonce = new byte[NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
            new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(MAGIC);
        byte[] encrypted = cipher.doFinal(plaintext);
        ByteBuffer output = ByteBuffer.allocate(MAGIC.length + NONCE_BYTES + encrypted.length);
        output.put(MAGIC).put(nonce).put(encrypted);
        Files.createDirectories(file.getParent());
        Files.write(temp, output.array(), StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        try (var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public synchronized byte[] read() throws Exception {
        if (!Files.exists(file)) return null;
        byte[] encoded = Files.readAllBytes(file);
        if (encoded.length < MAGIC.length + NONCE_BYTES + 16
                || encoded.length > MAX_CIPHERTEXT)
            throw new IOException("invalid PEGADOS vault file size");
        ByteBuffer input = ByteBuffer.wrap(encoded);
        byte[] magic = new byte[MAGIC.length];
        input.get(magic);
        if (!Arrays.equals(MAGIC, magic)) throw new IOException("unknown PEGADOS vault format");
        byte[] nonce = new byte[NONCE_BYTES];
        input.get(nonce);
        byte[] ciphertext = new byte[input.remaining()];
        input.get(ciphertext);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
            new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(MAGIC);
        return cipher.doFinal(ciphertext);
    }

    public synchronized void destroyKeyMaterial() {
        Arrays.fill(key, (byte) 0);
    }
}
