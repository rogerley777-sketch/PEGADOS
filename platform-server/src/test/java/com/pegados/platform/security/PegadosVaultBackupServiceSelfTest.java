package com.pegados.platform.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Dependency-free checks for encrypted vault backup and restore. */
public final class PegadosVaultBackupServiceSelfTest {
    private PegadosVaultBackupServiceSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("pegados-vault-backup-test-");
        byte[] key = new byte[32];
        byte[] wrongKey = new byte[32];
        Arrays.fill(key, (byte) 0x41);
        Arrays.fill(wrongKey, (byte) 0x22);
        Path source = directory.resolve("source.vault");
        Path backup = directory.resolve("backups/source.vault.bak");
        Path restored = directory.resolve("restored/identity.vault");
        byte[] original = "PEGADOS backup restore — datos privados".getBytes(StandardCharsets.UTF_8);
        try {
            PegadosEncryptedVault vault = new PegadosEncryptedVault(source, key);
            vault.write(original);
            PegadosVaultBackupService.createBackup(source, backup, key);
            require(Files.isRegularFile(backup), "encrypted backup created");
            boolean duplicateRejected = false;
            try { PegadosVaultBackupService.createBackup(source, backup, key); }
            catch (java.nio.file.FileAlreadyExistsException expected) { duplicateRejected = true; }
            require(duplicateRejected, "backup never overwrites an existing backup");
            try (var entries = Files.list(backup.getParent())) {
                require(entries.count() == 1, "successful backup leaves no temporary sibling files");
            }
            byte[] backupAfterDuplicate = Files.readAllBytes(backup);
            byte[] sourceCiphertext = Files.readAllBytes(source);
            require(Arrays.equals(backupAfterDuplicate, sourceCiphertext),
                    "rejected duplicate backup leaves original backup untouched");
            Arrays.fill(backupAfterDuplicate, (byte) 0);
            Arrays.fill(sourceCiphertext, (byte) 0);

            PegadosVaultBackupService.restore(backup, restored, key);
            byte[] recovered = new PegadosEncryptedVault(restored, key).read();
            require(Arrays.equals(original, recovered), "restored vault decrypts to original data");
            Arrays.fill(recovered, (byte) 0);

            Path protectedDestination = directory.resolve("protected/existing.vault");
            PegadosEncryptedVault protectedVault = new PegadosEncryptedVault(protectedDestination, key);
            byte[] sentinel = "preserve-existing-destination".getBytes(StandardCharsets.UTF_8);
            protectedVault.write(sentinel);
            byte[] beforeFailedRestore = Files.readAllBytes(protectedDestination);
            boolean wrongKeyRejected = false;
            try { PegadosVaultBackupService.restore(backup, protectedDestination, wrongKey); }
            catch (javax.crypto.AEADBadTagException expected) { wrongKeyRejected = true; }
            require(wrongKeyRejected, "restore rejects incorrect key");
            byte[] afterFailedRestore = Files.readAllBytes(protectedDestination);
            require(Arrays.equals(beforeFailedRestore, afterFailedRestore),
                    "failed restore preserves pre-existing destination byte-for-byte");
            Arrays.fill(beforeFailedRestore, (byte) 0);
            Arrays.fill(afterFailedRestore, (byte) 0);
            Arrays.fill(sentinel, (byte) 0);
            require(!Files.exists(directory.resolve("bad.vault")), "failed restore leaves no destination");
            System.out.println("PEGADOS_VAULT_BACKUP_SELF_TEST=PASS");
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(wrongKey, (byte) 0);
            Arrays.fill(original, (byte) 0);
            try (var paths = Files.walk(directory)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
