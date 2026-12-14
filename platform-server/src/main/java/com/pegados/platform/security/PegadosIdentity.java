package com.pegados.platform.security;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;

/**
 * PEGADOS-owned identity primitives.
 * Password hashes use PBKDF2-HMAC-SHA256; access tokens are HMAC-SHA256 signed.
 * The signing key is supplied by the deployment secret manager and is never generated per request.
 */
public final class PegadosIdentity {
    private static final int ITERATIONS = 310_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PegadosIdentity() {}

    public static String hashPassword(char[] password) throws Exception {
        if (password == null || password.length < 12 || password.length > 1024)
            throw new IllegalArgumentException("password must contain 12-1024 characters");
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password, salt, ITERATIONS);
        return "pbkdf2-sha256$" + ITERATIONS + "$"
            + Base64.getUrlEncoder().withoutPadding().encodeToString(salt) + "$"
            + Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    public static boolean verifyPassword(char[] password, String encoded) throws Exception {
        if (password == null || password.length < 12 || password.length > 1024 || encoded == null || encoded.length() > 256) return false;
        String[] parts = encoded.split("\\$", -1);
        if (parts.length != 4 || !"pbkdf2-sha256".equals(parts[0])) return false;
        int iterations;
        try { iterations = Integer.parseInt(parts[1]); }
        catch (NumberFormatException invalid) { return false; }
        if (iterations < 100_000 || iterations > 2_000_000) return false;
        try {
            byte[] salt = Base64.getUrlDecoder().decode(parts[2]);
            byte[] expected = Base64.getUrlDecoder().decode(parts[3]);
            if (salt.length != SALT_BYTES || expected.length != HASH_BITS / 8) return false;
            byte[] actual = derive(password, salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }

    public static String issueAccessToken(String subject, Set<String> roles,
                                          long expiresAtEpochSeconds, byte[] signingKey) throws Exception {
        if (subject == null || !subject.matches("[A-Za-z0-9@._:-]{1,120}"))
            throw new IllegalArgumentException("invalid subject");
        if (roles == null || roles.isEmpty() || roles.size() > 16)
            throw new IllegalArgumentException("at least one role is required");
        if (expiresAtEpochSeconds <= Instant.now().getEpochSecond()
                || expiresAtEpochSeconds > Instant.now().getEpochSecond() + 3600)
            throw new IllegalArgumentException("token lifetime must be between now and one hour");
        if (signingKey == null || signingKey.length < 32)
            throw new IllegalArgumentException("signing key must contain at least 256 bits");

        for (String role : roles) {
            if (role == null || !role.matches("[A-Z_]{2,40}"))
                throw new IllegalArgumentException("invalid role");
        }
        String roleText = roles.stream().sorted().peek(role -> {
            if (!role.matches("[A-Z_]{2,40}")) throw new IllegalArgumentException("invalid role");
        }).reduce((a, b) -> a + "," + b).orElseThrow();
        String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
            (subject + "\n" + roleText + "\n" + expiresAtEpochSeconds)
                .getBytes(StandardCharsets.UTF_8));
        String signature = Base64.getUrlEncoder().withoutPadding().encodeToString(
            hmac(signingKey, payload.getBytes(StandardCharsets.US_ASCII)));
        return payload + "." + signature;
    }

    public static Claims verifyAccessToken(String token, byte[] signingKey) throws Exception {
        if (token == null || token.length() > 4096 || signingKey == null || signingKey.length < 32)
            return null;
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2) return null;
        byte[] expected = hmac(signingKey, parts[0].getBytes(StandardCharsets.US_ASCII));
        byte[] actual;
        try { actual = Base64.getUrlDecoder().decode(parts[1]); }
        catch (IllegalArgumentException malformed) { return null; }
        if (!MessageDigest.isEqual(expected, actual)) return null;
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] fields = decoded.split("\\n", -1);
            if (fields.length != 3 || !fields[0].matches("[A-Za-z0-9@._:-]{1,120}")) return null;
            long now = Instant.now().getEpochSecond();
            long expires = Long.parseLong(fields[2]);
            if (expires <= now || expires > now + 3600) return null;
            Set<String> roles = Set.of(fields[1].split(","));
            if (roles.isEmpty() || roles.size() > 16) return null;
            for (String role : roles) if (!role.matches("[A-Z_]{2,40}")) return null;
            return new Claims(fields[0], roles, expires);
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        } finally { spec.clearPassword(); }
    }

    private static byte[] hmac(byte[] key, byte[] message) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(message);
    }

    public record Claims(String subject, Set<String> roles, long expiresAtEpochSeconds) {
        public boolean hasRole(String role) { return roles.contains(role); }
    }
}
