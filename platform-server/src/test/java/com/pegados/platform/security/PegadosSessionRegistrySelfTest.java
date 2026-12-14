package com.pegados.platform.security;

import com.pegados.platform.store.PegadosLocalStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class PegadosSessionRegistrySelfTest {
    private PegadosSessionRegistrySelfTest() {}

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("pegados-session-test-");
        byte[] key = new byte[32];
        for (int i = 0; i < key.length; i++) key[i] = (byte) (i * 3 + 7);
        try {
            PegadosLocalStore store = new PegadosLocalStore(directory);
            PegadosSessionRegistry sessions = new PegadosSessionRegistry(store, key);
            String token = sessions.issue("owner", Set.of("OWNER", "CORE_READ"), 300);
            PegadosIdentity.Claims claims = sessions.validate(token);
            require(claims != null && "owner".equals(claims.subject()), "valid session accepted");
            require(claims.hasRole("OWNER"), "owner role retained");
            boolean invalidSubjectRejected = false;
            try { sessions.issue("owner\\nADMIN", Set.of("OWNER"), 300); }
            catch (IllegalArgumentException expected) { invalidSubjectRejected = true; }
            require(invalidSubjectRejected, "session subject cannot inject payload fields");
            require(sessions.validate(token + "x") == null, "tampered session rejected");
            String invalidSession = createSignedSession(key, "owner", "OWNER", 7200);
            require(sessions.validate(invalidSession) == null,
                "session exceeding one-hour maximum rejected");
            require(sessions.revoke(token), "valid session revoked");
            require(sessions.validate(token) == null, "revoked session rejected");
            PegadosSessionRegistry afterRestart = new PegadosSessionRegistry(
                new PegadosLocalStore(directory), key);
            require(afterRestart.validate(token) == null, "revocation persists after restart");
            require(!afterRestart.revoke(token + "x"), "tampered token cannot be revoked");
            System.out.println("PEGADOS_SESSION_REGISTRY_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(directory)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static String createSignedSession(byte[] key, String subject, String role, long lifetime)
            throws Exception {
        byte[] nonce = new byte[24];
        java.util.Arrays.fill(nonce, (byte) 7);
        String sessionId = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(nonce);
        long expiry = java.time.Instant.now().getEpochSecond() + lifetime;
        String payload = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
            (sessionId + "\\n" + subject + "\\n" + role + "\\n" + expiry)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
        String signature = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
            mac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
        return payload + "." + signature;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
