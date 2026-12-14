package com.pegados.platform.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class PegadosEncryptedVaultSelfTest {
    private PegadosEncryptedVaultSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("pegados-vault-test-");
        Path file = directory.resolve("identity.vault");
        byte[] key = new byte[32];
        byte[] wrongKey = new byte[32];
        Arrays.fill(key, (byte) 0x31);
        Arrays.fill(wrongKey, (byte) 0x72);
        byte[] secret = "PEGADOS datos privados — propietario".getBytes(StandardCharsets.UTF_8);
        try {
            PegadosEncryptedVault vault = new PegadosEncryptedVault(file, key);
            require(vault.read() == null, "missing vault is empty");
            vault.write(secret);
            byte[] raw = Files.readAllBytes(file);
            require(!contains(raw, secret), "plaintext is not stored in the file");

            PegadosEncryptedVault reopened = new PegadosEncryptedVault(file, key);
            require(Arrays.equals(secret, reopened.read()), "data decrypts after reopening");
            boolean wrongKeyRejected = false;
            try { new PegadosEncryptedVault(file, wrongKey).read(); }
            catch (javax.crypto.AEADBadTagException expected) { wrongKeyRejected = true; }
            require(wrongKeyRejected, "wrong key rejected");

            raw[raw.length - 1] ^= 0x01;
            Files.write(file, raw);
            boolean tamperRejected = false;
            try { reopened.read(); }
            catch (javax.crypto.AEADBadTagException expected) { tamperRejected = true; }
            require(tamperRejected, "tampered ciphertext rejected");
            System.out.println("PEGADOS_ENCRYPTED_VAULT_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(directory)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        outer: for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++)
                if (haystack[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
