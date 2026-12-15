package com.pegados.platform.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/**
 * Owner-invoked backup/restore for an already encrypted PEGADOS vault.
 * Copies ciphertext only; the caller supplies the key and remains responsible
 * for storing it separately. This class does not schedule or upload backups.
 */
public final class PegadosVaultBackupService {
    private static final long MAX_BACKUP_BYTES = 16L * 1024L * 1024L;
    private PegadosVaultBackupService() {}

    public static void createBackup(Path sourceVault, Path backupFile, byte[] key) throws Exception {
        requirePaths(sourceVault, backupFile, key);
        Path source = sourceVault.toAbsolutePath().normalize();
        Path backup = backupFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source)) throw new IOException("source vault does not exist");
        if (source.equals(backup)) throw new IllegalArgumentException("backup must differ from source");
        byte[] encrypted = Files.readAllBytes(source);
        boolean backupCreated = false;
        try {
            if (encrypted.length < 32 || encrypted.length > MAX_BACKUP_BYTES)
                throw new IOException("source vault size is invalid");
            verifyCiphertext(encrypted, key);
            Path parent = backup.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (var channel = java.nio.channels.FileChannel.open(backup,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                backupCreated = true;
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(encrypted);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            byte[] copied = Files.readAllBytes(backup);
            try {
                if (!java.security.MessageDigest.isEqual(
                        java.security.MessageDigest.getInstance("SHA-256").digest(encrypted),
                        java.security.MessageDigest.getInstance("SHA-256").digest(copied)))
                    throw new IOException("backup copy verification failed");
                verifyCiphertext(copied, key);
            } finally { Arrays.fill(copied, (byte) 0); }
        } catch (Exception failure) {
            if (backupCreated) Files.deleteIfExists(backup);
            throw failure;
        } finally { Arrays.fill(encrypted, (byte) 0); }
    }

    public static void restore(Path backupFile, Path destinationVault, byte[] key) throws Exception {
        requirePaths(backupFile, destinationVault, key);
        Path backup = backupFile.toAbsolutePath().normalize();
        Path destination = destinationVault.toAbsolutePath().normalize();
        if (!Files.isRegularFile(backup)) throw new IOException("backup file does not exist");
        if (backup.equals(destination)) throw new IllegalArgumentException("restore destination must differ from backup");
        byte[] encrypted = Files.readAllBytes(backup);
        Path temporary = destination.resolveSibling(destination.getFileName() + ".restore.tmp");
        try {
            if (encrypted.length < 32 || encrypted.length > MAX_BACKUP_BYTES)
                throw new IOException("backup size is invalid");
            verifyCiphertext(encrypted, key);
            Path parent = destination.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (var channel = java.nio.channels.FileChannel.open(temporary,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(encrypted);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            byte[] staged = Files.readAllBytes(temporary);
            try { verifyCiphertext(staged, key); }
            finally { Arrays.fill(staged, (byte) 0); }
            try { Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
            Arrays.fill(encrypted, (byte) 0);
        }
    }

    private static void verifyCiphertext(byte[] encrypted, byte[] key) throws Exception {
        Path temporary = Files.createTempFile("pegados-backup-verify-", ".vault");
        try {
            Files.write(temporary, encrypted, StandardOpenOption.TRUNCATE_EXISTING);
            PegadosEncryptedVault verifier = new PegadosEncryptedVault(temporary, key);
            byte[] plaintext = verifier.read();
            if (plaintext == null) throw new IOException("vault verification returned no data");
            Arrays.fill(plaintext, (byte) 0);
            verifier.destroyKeyMaterial();
        } finally { Files.deleteIfExists(temporary); }
    }

    private static void requirePaths(Path first, Path second, byte[] key) {
        if (first == null || second == null) throw new IllegalArgumentException("backup paths are required");
        if (key == null || key.length != 32) throw new IllegalArgumentException("AES-256 key required");
    }
}
