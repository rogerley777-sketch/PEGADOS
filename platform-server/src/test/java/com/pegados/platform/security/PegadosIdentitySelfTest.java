package com.pegados.platform.security;

import java.time.Instant;
import java.util.Set;

public final class PegadosIdentitySelfTest {
    private PegadosIdentitySelfTest() {}

    public static void main(String[] args) throws Exception {
        char[] password = "PEGADOS-owner-password-2026!".toCharArray();
        String encoded = PegadosIdentity.hashPassword(password);
        require(PegadosIdentity.verifyPassword(password, encoded), "correct password accepted");
        require(!PegadosIdentity.verifyPassword("wrong-password-2026!".toCharArray(), encoded),
            "incorrect password rejected");
        require(encoded.startsWith("pbkdf2-sha256$310000$"), "PBKDF2 parameters recorded");

        byte[] signingKey = new byte[32];
        for (int i = 0; i < signingKey.length; i++) signingKey[i] = (byte) (i + 1);
        long expiry = Instant.now().getEpochSecond() + 300;
        String token = PegadosIdentity.issueAccessToken("owner", Set.of("OWNER", "CORE_READ"),
            expiry, signingKey);
        PegadosIdentity.Claims claims = PegadosIdentity.verifyAccessToken(token, signingKey);
        require(claims != null && "owner".equals(claims.subject()), "signed token accepted");
        require(claims.hasRole("OWNER") && claims.hasRole("CORE_READ"), "roles preserved");
        require(PegadosIdentity.verifyAccessToken(token + "x", signingKey) == null,
            "tampered token rejected");
        byte[] wrongKey = new byte[32];
        require(PegadosIdentity.verifyAccessToken(token, wrongKey) == null,
            "wrong signing key rejected");
        System.out.println("PEGADOS_IDENTITY_SELF_TEST=PASS");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
