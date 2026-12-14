package com.pegados.platform.security;

import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * PEGADOS key-ring loader. Key material is supplied by the process environment;
 * this class never writes secrets to disk or logs them.
 *
 * Format:
 * PEGADOS_KEYS_B64=key01:BASE64_32_BYTE_KEY,key02:BASE64_32_BYTE_KEY
 * PEGADOS_ACTIVE_KEY_ID=key02
 */
public final class PegadosKeyRing implements AutoCloseable {
    private final Map<String, byte[]> keys;
    private final String activeKeyId;

    private PegadosKeyRing(Map<String, byte[]> keys, String activeKeyId) {
        this.keys = new LinkedHashMap<>(keys);
        this.activeKeyId = activeKeyId;
    }

    public static PegadosKeyRing fromEnvironment(Map<String, String> environment) {
        String encoded = environment.get("PEGADOS_KEYS_B64");
        String active = environment.get("PEGADOS_ACTIVE_KEY_ID");
        if (encoded == null || encoded.isBlank() || active == null || active.isBlank())
            throw new IllegalArgumentException("PEGADOS_KEYS_B64 and PEGADOS_ACTIVE_KEY_ID are required");
        Map<String, byte[]> parsed = new LinkedHashMap<>();
        for (String entry : encoded.split(",", -1)) {
            String[] pair = entry.split(":", 2);
            if (pair.length != 2 || !pair[0].matches("[A-Za-z0-9_-]{1,32}"))
                throw new IllegalArgumentException("invalid key-ring entry");
            byte[] key;
            try { key = Base64.getDecoder().decode(pair[1]); }
            catch (IllegalArgumentException invalid) { throw new IllegalArgumentException("invalid key encoding"); }
            if (key.length != 32) throw new IllegalArgumentException("each PEGADOS key must be exactly 32 bytes");
            if (parsed.putIfAbsent(pair[0], key) != null)
                throw new IllegalArgumentException("duplicate key id");
        }
        if (!parsed.containsKey(active)) throw new IllegalArgumentException("active key id is not present in key ring");
        return new PegadosKeyRing(parsed, active);
    }

    public synchronized String activeKeyId() { ensureOpen(); return activeKeyId; }

    public synchronized byte[] activeKey() {
        ensureOpen();
        return keys.get(activeKeyId).clone();
    }

    public synchronized byte[] key(String keyId) {
        ensureOpen();
        byte[] value = keys.get(keyId);
        return value == null ? null : value.clone();
    }

    public synchronized Set<String> keyIds() {
        ensureOpen();
        return Collections.unmodifiableSet(Set.copyOf(keys.keySet()));
    }

    private void ensureOpen() {
        if (keys.isEmpty()) throw new IllegalStateException("key ring is closed");
    }

    @Override public synchronized void close() {
        for (byte[] key : keys.values()) java.util.Arrays.fill(key, (byte) 0);
        keys.clear();
    }
}
