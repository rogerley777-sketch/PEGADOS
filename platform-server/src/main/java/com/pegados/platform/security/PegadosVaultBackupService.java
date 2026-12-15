package com.pegados.platform.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Arrays;
import java.util.Set;

/**
 * Owner-invoked backup/restore for an already encrypted PEGADOS vault.
 * Copies ciphertext only; the caller supplies the key and stores it separately.
 * No scheduling, upload, or unattended restore is performed here.
 */
public final class PegadosVaultBackupService {
    private static final long MAX_BACKUP_BYTES = 16L * 1024L * 1024L;
    private static final Set<PosixFilePermission> PRIVATE_FILE_PERMISSIONS = Set.of(
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
    private PegadosVaultBackupService() {}

    public static void createBackup(Path sourceVault, Path backupFile, byte[] key) throws Exception {
        requirePaths(sourceVault, backupFile, key);
        Path source = sourceVault.toAbsolutePath().normalize();
        Path backup = backupFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("source vault must be a regular non-symlink file");
        if (source.equals(backup) || Files.exists(backup, LinkOption.NOFOLLOW_LINKS))
            throw new java.nio.file.FileAlreadyExistsException(backup.toString());

        byte[] encrypted = Files.readAllBytes(source);
        Path parent = backup.getParent();
        if (parent == null) throw new IOException("backup destination parent is required");
        Path temporary = null;
        try {
            validateCiphertextSize(encrypted.length);
            verifyCiphertext(encrypted, key);
            Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, ".pegados-backup-", ".tmp");
            setPrivatePermissionsIfSupported(temporary);
            writeAndSync(temporary, encrypted, true);

            byte[] staged = Files.readAllBytes(temporary);
            try {
                if (!java.security.MessageDigest.isEqual(sha256(encrypted), sha256(staged)))
                    throw new IOException("staged backup copy verification failed");
                verifyCiphertext(staged, key);
            } finally { Arrays.fill(staged, (byte) 0); }

            // Publish only a fully written and verified backup. No non-atomic fallback.
            Files.move(temporary, backup, StandardCopyOption.ATOMIC_MOVE);
            temporary = null;
            forceDirectory(parent);
        } finally {
            if (temporary != null) Files.deleteIfExists(temporary);
            Arrays.fill(encrypted, (byte) 0);
        }
    }

    public static void restore(Path backupFile, Path destinationVault, byte[] key) throws Exception {
        requirePaths(backupFile, destinationVault, key);
        Path backup = backupFile.toAbsolutePath().normalize();
        Path destination = destinationVault.toAbsolutePath().normalize();
        if (!Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("backup must be a regular non-symlink file");
        if (backup.equals(destination))
            throw new IllegalArgumentException("restore destination must differ from backup");
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("restore destination must be a regular file");
        byte[] encrypted = Files.readAllBytes(backup);
        Path parent = destination.getParent();
        if (parent == null) throw new IOException("restore destination parent is required");
        Path temporary = null;
        try {
            validateCiphertextSize(encrypted.length);
            verifyCiphertext(encrypted, key);
            Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, ".pegados-restore-", ".tmp");
            setPrivatePermissionsIfSupported(temporary);
            writeAndSync(temporary, encrypted, true);
            byte[] staged = Files.readAllBytes(temporary);
            try { verifyCiphertext(staged, key); }
            finally { Arrays.fill(staged, (byte) 0); }

            // Fail closed: never fall back to a non-atomic replacement.
            // If the filesystem cannot atomically replace, preserve the old destination.
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            temporary = null;
            forceDirectory(parent);
        } finally {
            if (temporary != null) Files.deleteIfExists(temporary);
            Arrays.fill(encrypted, (byte) 0);
        }
    }

    private static void validateCiphertextSize(int length) throws IOException {
        if (length < 32 || length > MAX_BACKUP_BYTES)
            throw new IOException("vault ciphertext size is invalid");
    }

    private static void createPrivateFile(Path path) throws IOException {
        try {
            Files.createFile(path, java.nio.file.attribute.PosixFilePermissions.asFileAttribute(PRIVATE_FILE_PERMISSIONS));
        } catch (UnsupportedOperationException unsupported) {
            Files.createFile(path);
        }
        setPrivatePermissionsIfSupported(path);
    }

    private static void setPrivatePermissionsIfSupported(Path path) throws IOException {
        try { Files.setPosixFilePermissions(path, PRIVATE_FILE_PERMISSIONS); }
        catch (UnsupportedOperationException unsupported) { /* platform ACLs must protect the parent directory */ }
    }

    private static void writeAndSync(Path path, byte[] data, boolean truncate) throws IOException {
        var options = truncate
                ? new java.nio.file.OpenOption[] { StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING }
                : new java.nio.file.OpenOption[] { StandardOpenOption.WRITE };
        try (var channel = java.nio.channels.FileChannel.open(path, options)) {
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(data);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void forceDirectory(Path directory) {
        try (var channel = java.nio.channels.FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (Exception ignored) {
            // Directory fsync is not supported on every provider; file data remains forced.
        }
    }

    private static byte[] sha256(byte[] value) throws Exception {
        return java.security.MessageDigest.getInstance("SHA-256").digest(value);
    }

    private static void verifyCiphertext(byte[] encrypted, byte[] key) throws Exception {
        Path temporary = Files.createTempFile("pegados-backup-verify-", ".vault");
        PegadosEncryptedVault verifier = null;
        try {
            setPrivatePermissionsIfSupported(temporary);
            Files.write(temporary, encrypted, StandardOpenOption.TRUNCATE_EXISTING);
            verifier = new PegadosEncryptedVault(temporary, key);
            byte[] plaintext = verifier.read();
            if (plaintext == null) throw new IOException("vault verification returned no data");
            Arrays.fill(plaintext, (byte) 0);
        } finally {
            if (verifier != null) verifier.destroyKeyMaterial();
            Files.deleteIfExists(temporary);
        }
    }

    private static void requirePaths(Path first, Path second, byte[] key) {
        if (first == null || second == null) throw new IllegalArgumentException("backup paths are required");
        if (key == null || key.length != 32) throw new IllegalArgumentException("AES-256 key required");
    }
}
