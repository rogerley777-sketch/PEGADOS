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
 * Versioned PEGADOS vault format. Each record carries its key ID, allowing
 * old records to be decrypted with retained keys and rewritten under the active key.
 */
public final class PegadosRotatingVault {
    private static final byte[] MAGIC = {'P','G','V','2'};
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int MAX_FILE = 16 * 1024 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path file;
    private final PegadosKeyRing keyRing;

    public PegadosRotatingVault(Path file, PegadosKeyRing keyRing) {
        if (file == null || keyRing == null) throw new IllegalArgumentException("file and key ring are required");
        this.file = file.toAbsolutePath().normalize();
        this.keyRing = keyRing;
    }

    public synchronized void write(byte[] plaintext) throws Exception {
        if (plaintext == null || plaintext.length > MAX_FILE - 256)
            throw new IllegalArgumentException("payload missing or too large");
        String keyId = keyRing.activeKeyId();
        byte[] id = keyId.getBytes(StandardCharsets.US_ASCII);
        if (id.length < 1 || id.length > 32) throw new IllegalArgumentException("invalid key id");
        byte[] nonce = new byte[NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        byte[] key = keyRing.activeKey();
        byte[] encrypted;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(aad(id));
            encrypted = cipher.doFinal(plaintext);
        } finally { Arrays.fill(key, (byte) 0); }

        ByteBuffer buffer = ByteBuffer.allocate(MAGIC.length + 1 + id.length + NONCE_BYTES + encrypted.length);
        buffer.put(MAGIC).put((byte) id.length).put(id).put(nonce).put(encrypted);
        Path parent = file.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, buffer.array(), StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        try (var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public synchronized byte[] read() throws Exception {
        if (!Files.exists(file)) return null;
        byte[] raw = Files.readAllBytes(file);
        if (raw.length < MAGIC.length + 1 + 1 + NONCE_BYTES + 16 || raw.length > MAX_FILE)
            throw new IOException("invalid PEGADOS rotating vault size");
        ByteBuffer buffer = ByteBuffer.wrap(raw);
        byte[] magic = new byte[MAGIC.length]; buffer.get(magic);
        if (!Arrays.equals(MAGIC, magic)) throw new IOException("unsupported vault version");
        int idLength = Byte.toUnsignedInt(buffer.get());
        if (idLength < 1 || idLength > 32 || buffer.remaining() < idLength + NONCE_BYTES + 16)
            throw new IOException("invalid vault key id");
        byte[] id = new byte[idLength]; buffer.get(id);
        String keyId = new String(id, StandardCharsets.US_ASCII);
        if (!keyId.matches("[A-Za-z0-9_-]{1,32}")) throw new IOException("invalid vault key id");
        byte[] nonce = new byte[NONCE_BYTES]; buffer.get(nonce);
        byte[] ciphertext = new byte[buffer.remaining()]; buffer.get(ciphertext);
        byte[] key = keyRing.key(keyId);
        if (key == null) throw new IOException("vault requires unavailable key id: " + keyId);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(aad(id));
            return cipher.doFinal(ciphertext);
        } finally { Arrays.fill(key, (byte) 0); }
    }

    /** Re-encrypts data under the current active key; safe to rerun after interruption. */
    public synchronized boolean rotateToActiveKey() throws Exception {
        byte[] plaintext = read();
        if (plaintext == null) return false;
        String currentId = readKeyId();
        if (keyRing.activeKeyId().equals(currentId)) return false;
        write(plaintext);
        Arrays.fill(plaintext, (byte) 0);
        return true;
    }

    public synchronized String readKeyId() throws IOException {
        if (!Files.exists(file)) return null;
        byte[] raw = Files.readAllBytes(file);
        if (raw.length < MAGIC.length + 1) throw new IOException("invalid vault header");
        ByteBuffer buffer = ByteBuffer.wrap(raw);
        byte[] magic = new byte[MAGIC.length]; buffer.get(magic);
        if (!Arrays.equals(MAGIC, magic)) throw new IOException("unsupported vault version");
        int length = Byte.toUnsignedInt(buffer.get());
        if (length < 1 || length > 32 || buffer.remaining() < length)
            throw new IOException("invalid vault key id");
        byte[] id = new byte[length]; buffer.get(id);
        return new String(id, StandardCharsets.US_ASCII);
    }

    private static byte[] aad(byte[] id) {
        ByteBuffer buffer = ByteBuffer.allocate(MAGIC.length + id.length);
        return buffer.put(MAGIC).put(id).array();
    }
}
