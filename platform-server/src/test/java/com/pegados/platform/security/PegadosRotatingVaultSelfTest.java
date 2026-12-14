package com.pegados.platform.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;

public final class PegadosRotatingVaultSelfTest {
    private PegadosRotatingVaultSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("pegados-rotate-test-");
        Path file = dir.resolve("core.vault");
        byte[] first = new byte[32], second = new byte[32];
        Arrays.fill(first, (byte) 0x14);
        Arrays.fill(second, (byte) 0x29);
        byte[] data = "PEGADOS CORE — datos de propietario".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try {
            PegadosKeyRing ringV1 = ring("k01", Map.of("k01", first));
            try (ringV1) {
                PegadosRotatingVault vault = new PegadosRotatingVault(file, ringV1);
                vault.write(data);
                require("k01".equals(vault.readKeyId()), "new file records active key id");
                require(Arrays.equals(data, vault.read()), "initial data decrypts");
            }

            PegadosKeyRing ringV2 = ring("k02", Map.of("k01", first, "k02", second));
            try (ringV2) {
                PegadosRotatingVault vault = new PegadosRotatingVault(file, ringV2);
                require(Arrays.equals(data, vault.read()), "old key remains usable during rotation");
                require(vault.rotateToActiveKey(), "old record rotates");
                require("k02".equals(vault.readKeyId()), "record now uses active key id");
                require(Arrays.equals(data, vault.read()), "data survives rotation");
                require(!vault.rotateToActiveKey(), "rotation is idempotent");
            }

            PegadosKeyRing missingOldKey = ring("k02", Map.of("k02", second));
            try (missingOldKey) {
                boolean rejected = false;
                try { new PegadosRotatingVault(file, missingOldKey).read(); }
                catch (java.io.IOException expected) { rejected = true; }
                require(!rejected, "rotated record decrypts without retired key");
            }
            System.out.println("PEGADOS_ROTATING_VAULT_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(dir)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static PegadosKeyRing ring(String active, Map<String, byte[]> values) {
        StringBuilder encoded = new StringBuilder();
        values.forEach((id, key) -> {
            if (encoded.length() > 0) encoded.append(',');
            encoded.append(id).append(':').append(Base64.getEncoder().encodeToString(key));
        });
        return PegadosKeyRing.fromEnvironment(Map.of(
            "PEGADOS_KEYS_B64", encoded.toString(), "PEGADOS_ACTIVE_KEY_ID", active));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
