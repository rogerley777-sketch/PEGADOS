package com.pegados.platform.security;

import com.pegados.platform.store.PegadosLocalStore;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;

/**
 * PEGADOS session lifecycle primitive. Revocations persist through PegadosLocalStore.
 * The signing key must be injected from a protected deployment secret, never stored here.
 */
public final class PegadosSessionRegistry {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String REVOKED_PREFIX = "session.revoked.";
    private final PegadosLocalStore store;
    private final byte[] signingKey;

    public PegadosSessionRegistry(PegadosLocalStore store, byte[] signingKey) {
        if (store == null) throw new IllegalArgumentException("store is required");
        if (signingKey == null || signingKey.length < 32)
            throw new IllegalArgumentException("session signing key must be at least 256 bits");
        this.store = store;
        this.signingKey = signingKey.clone();
    }

    public String issue(String subject, Set<String> roles, long lifetimeSeconds) throws Exception {
        if (subject == null || !subject.matches("[A-Za-z0-9@._:-]{1,120}"))
            throw new IllegalArgumentException("invalid subject");
        if (roles == null || roles.isEmpty() || roles.size() > 16)
            throw new IllegalArgumentException("invalid roles");
        if (lifetimeSeconds < 1 || lifetimeSeconds > 3600)
            throw new IllegalArgumentException("session lifetime must be 1-3600 seconds");
        for (String role : roles) {
            if (role == null || !role.matches("[A-Z_]{2,40}"))
                throw new IllegalArgumentException("invalid role");
        }

        byte[] nonce = new byte[24];
        RANDOM.nextBytes(nonce);
        String sessionId = Base64.getUrlEncoder().withoutPadding().encodeToString(nonce);
        long expiry = Instant.now().getEpochSecond() + lifetimeSeconds;
        String roleText = roles.stream().sorted().reduce((a,b) -> a + "," + b).orElseThrow();
        String payloadText = sessionId + "\n" + subject + "\n" + roleText + "\n" + expiry;
        String payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payloadText.getBytes(StandardCharsets.UTF_8));
        return payload + "." + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(sign(payload));
    }

    public PegadosIdentity.Claims validate(String token) throws Exception {
        if (token == null || token.length() > 4096) return null;
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2) return null;
        byte[] supplied;
        try { supplied = Base64.getUrlDecoder().decode(parts[1]); }
        catch (IllegalArgumentException malformed) { return null; }
        if (!MessageDigest.isEqual(sign(parts[0]), supplied)) return null;
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] fields = decoded.split("\\n", -1);
            if (fields.length != 4 || !fields[0].matches("[A-Za-z0-9_-]{32}")
                    || !fields[1].matches("[A-Za-z0-9@._:-]{1,120}")) return null;
            long now = Instant.now().getEpochSecond();
            long expiry = Long.parseLong(fields[3]);
            if (expiry <= now || expiry > now + 3600) return null;
            if (store.get(REVOKED_PREFIX + fields[0]) != null) return null;
            Set<String> roles = Set.of(fields[2].split(","));
            if (roles.isEmpty() || roles.size() > 16) return null;
            for (String role : roles) if (!role.matches("[A-Z_]{2,40}")) return null;
            return new PegadosIdentity.Claims(fields[1], roles, expiry);
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    public boolean revoke(String token) throws Exception {
        if (token == null || token.length() > 4096) return false;
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2) return false;
        byte[] supplied;
        try { supplied = Base64.getUrlDecoder().decode(parts[1]); }
        catch (IllegalArgumentException malformed) { return false; }
        if (!MessageDigest.isEqual(sign(parts[0]), supplied)) return false;
        String decoded;
        try { decoded = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException malformed) { return false; }
        String[] fields = decoded.split("\\n", -1);
        if (fields.length != 4 || !fields[0].matches("[A-Za-z0-9_-]{32}")
                || !fields[1].matches("[A-Za-z0-9@._:-]{1,120}")) return false;
        Set<String> roles;
        try { roles = Set.of(fields[2].split(",")); }
        catch (IllegalArgumentException malformed) { return false; }
        if (roles.isEmpty() || roles.size() > 16) return false;
        for (String role : roles) if (!role.matches("[A-Z_]{2,40}")) return false;
        long expiry;
        try { expiry = Long.parseLong(fields[3]); }
        catch (NumberFormatException malformed) { return false; }
        long now = Instant.now().getEpochSecond();
        if (expiry <= now || expiry > now + 3600) return false;
        store.put(REVOKED_PREFIX + fields[0], Long.toString(expiry));
        return true;
    }

    private byte[] sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
        return mac.doFinal(payload.getBytes(StandardCharsets.US_ASCII));
    }
}
