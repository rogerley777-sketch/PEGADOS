package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class PegadosOwnerAuthorizationSelfTest {
    private PegadosOwnerAuthorizationSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("pegados-owner-auth-");
        try {
            PegadosAuditJournal audit = new PegadosAuditJournal(dir.resolve("audit.log"));
            PegadosOwnerAuthorization gate = new PegadosOwnerAuthorization("founder-001", audit);
            gate.requireOwner(new PegadosIdentity.Claims("founder-001", Set.of("OWNER"), 4_000_000_000L),
                "core.key.rotate");

            expectDenied(gate, new PegadosIdentity.Claims("staff-002", Set.of("OWNER"), 4_000_000_000L));
            expectDenied(gate, new PegadosIdentity.Claims("founder-001", Set.of("USER"), 4_000_000_000L));
            expectDenied(gate, null);

            var events = audit.readAll();
            require(events.size() == 4, "all authorization decisions audited");
            require(events.get(0).endsWith("success"), "owner is allowed");
            require(events.get(1).endsWith("denied"), "different subject denied");
            require(events.get(2).endsWith("denied"), "missing owner role denied");
            require(events.get(3).contains("anonymous") && events.get(3).endsWith("denied"),
                "anonymous request denied and audited");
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
        require(denied, "non-owner must be denied");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
