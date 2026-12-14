package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Set;

public final class PegadosOwnerAuthorizationSelfTest {
    private PegadosOwnerAuthorizationSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("pegados-owner-auth-");
        try {
            PegadosAuditJournal audit = new PegadosAuditJournal(dir.resolve("audit.log"));
            PegadosOwnerAuthorization gate = new PegadosOwnerAuthorization("founder-001", audit);
            long future = Instant.now().getEpochSecond() + 3600;
            gate.requireOwner(new PegadosIdentity.Claims("founder-001", Set.of("OWNER"), future),
                "core.key.rotate");

            expectDenied(gate, new PegadosIdentity.Claims("staff-002", Set.of("OWNER"), future));
            expectDenied(gate, new PegadosIdentity.Claims("founder-001", Set.of("USER"), future));
            expectDenied(gate, new PegadosIdentity.Claims("founder-001", Set.of("OWNER"),
                Instant.now().getEpochSecond() - 1));
            expectDenied(gate, null);

            var events = audit.readAll();
            require(events.size() == 5, "all authorization decisions audited");
            require(events.get(0).endsWith("success"), "owner is allowed");
            require(events.get(1).endsWith("denied"), "different subject denied");
            require(events.get(2).endsWith("denied"), "missing owner role denied");
            require(events.get(3).contains("founder-001") && events.get(3).endsWith("denied"),
                "expired owner credentials denied and attributed");
            require(events.get(4).contains("anonymous") && events.get(4).endsWith("denied"),
                "anonymous request denied and audited");

            boolean invalidOwnerRejected = false;
            try { new PegadosOwnerAuthorization("invalid\nsubject", audit); }
            catch (IllegalArgumentException expected) { invalidOwnerRejected = true; }
            require(invalidOwnerRejected, "owner subject must fit audit identity format");

            System.out.println("PEGADOS_OWNER_AUTHORIZATION_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(dir)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static void expectDenied(PegadosOwnerAuthorization gate, PegadosIdentity.Claims claims)
            throws Exception {
        boolean denied = false;
        try { gate.requireOwner(claims, "core.key.rotate"); }
        catch (SecurityException expected) { denied = true; }
        require(denied, "non-owner or expired credentials must be denied");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
