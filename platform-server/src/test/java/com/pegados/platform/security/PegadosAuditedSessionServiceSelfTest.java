package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import com.pegados.platform.store.PegadosLocalStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class PegadosAuditedSessionServiceSelfTest {
    private PegadosAuditedSessionServiceSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("pegados-audited-session-");
        try {
            PegadosLocalStore store = new PegadosLocalStore(dir.resolve("store"));
            byte[] signingKey = new byte[32];
            java.util.Arrays.fill(signingKey, (byte) 0x4a);
            PegadosSessionRegistry registry = new PegadosSessionRegistry(store, signingKey);
            Path auditPath = dir.resolve("audit.log");
            PegadosAuditJournal journal = new PegadosAuditJournal(auditPath);
            PegadosAuditedSessionService service = new PegadosAuditedSessionService(registry, journal);

            String token = service.issue("founder-owner", "owner", Set.of("OWNER"), 300);
            require(service.validate("founder-owner", token) != null, "new session validates");
            require(service.revoke("founder-owner", token), "session revokes");
            require(service.validate("founder-owner", token) == null, "revoked session is denied");

            var events = journal.readAll();
            require(events.size() == 4, "issue, validate, revoke and denied validation audited");
            for (String event : events) {
                require(event.contains("founder-owner"), "audit event records authenticated actor");
                require(!event.contains(token), "session token never appears in audit");
            }
            String[] issueFields = events.get(0).split("\\t", -1);
            require(issueFields.length == 6 && issueFields[2].equals("session.issue") && issueFields[3].equals("success"),
                "issue success audited with hash-chain fields");
            String[] deniedFields = events.get(3).split("\\t", -1);
            require(deniedFields.length == 6 && deniedFields[2].equals("session.validate") && deniedFields[3].equals("denied"),
                "denied validation audited with hash-chain fields");

            boolean missingActorRejected = false;
            try { service.issue("", "owner", Set.of("OWNER"), 300); }
            catch (SecurityException expected) { missingActorRejected = true; }
            require(missingActorRejected, "missing actor rejected before session issuance");
            require(journal.readAll().size() == 4, "unauthenticated actor cannot create audit event or session");

            System.out.println("PEGADOS_AUDITED_SESSION_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(dir)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
