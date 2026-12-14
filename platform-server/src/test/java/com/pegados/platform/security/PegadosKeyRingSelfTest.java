package com.pegados.platform.security;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public final class PegadosKeyRingSelfTest {
    private PegadosKeyRingSelfTest() {}

    public static void main(String[] args) {
        byte[] oldKey = new byte[32];
        byte[] newKey = new byte[32];
        java.util.Arrays.fill(oldKey, (byte) 0x11);
        java.util.Arrays.fill(newKey, (byte) 0x22);
        Map<String, String> env = new HashMap<>();
        env.put("PEGADOS_KEYS_B64", "key01:" + Base64.getEncoder().encodeToString(oldKey)
            + ",key02:" + Base64.getEncoder().encodeToString(newKey));
        env.put("PEGADOS_ACTIVE_KEY_ID", "key02");

        try (PegadosKeyRing ring = PegadosKeyRing.fromEnvironment(env)) {
            require("key02".equals(ring.activeKeyId()), "active key selected");
            require(java.util.Arrays.equals(newKey, ring.activeKey()), "active key material");
            require(java.util.Arrays.equals(oldKey, ring.key("key01")), "previous key retained for decryption");
            require(ring.key("missing") == null, "unknown key rejected");
            byte[] returned = ring.activeKey();
            returned[0] ^= 0x7f;
            require(ring.activeKey()[0] == newKey[0], "callers receive defensive key copies");
        }
        expectInvalid(Map.of("PEGADOS_KEYS_B64", "key01:AA==", "PEGADOS_ACTIVE_KEY_ID", "key01"));
        expectInvalid(Map.of("PEGADOS_KEYS_B64", "key01:" + Base64.getEncoder().encodeToString(oldKey),
            "PEGADOS_ACTIVE_KEY_ID", "missing"));
        System.out.println("PEGADOS_KEY_RING_SELF_TEST=PASS");
    }

    private static void expectInvalid(Map<String, String> env) {
        boolean rejected = false;
        try { PegadosKeyRing.fromEnvironment(env); }
        catch (IllegalArgumentException expected) { rejected = true; }
        require(rejected, "invalid key configuration rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
