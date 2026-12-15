package com.pegados.platform.audit;

import java.nio.file.Files;
import java.nio.file.Path;

public final class PegadosAuditJournalSelfTest {
    private PegadosAuditJournalSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("pegados-audit-test-");
        Path file = dir.resolve("audit.log");
        try {
            PegadosAuditJournal journal = new PegadosAuditJournal(file);
            journal.record("owner", "core.key.rotate", "success");
            journal.record("owner", "session.revoke", "success");
            require(journal.readAll().size() == 2, "two audit events recorded");
            require(journal.readAll().get(0).contains("core.key.rotate"), "action preserved");
            require(journal.readLast(1).size() == 1, "bounded tail reader returns requested event count");
            require(journal.readLast(1).get(0).contains("session.revoke"), "bounded tail reader returns newest event");
            boolean invalidLimit = false;
            try { journal.readLast(501); }
            catch (IllegalArgumentException expected) { invalidLimit = true; }
            require(invalidLimit, "audit reader rejects unbounded limits");
            boolean rejected = false;
            try { journal.record("owner", "session.revoke", "token=secret"); }
            catch (IllegalArgumentException expected) { rejected = true; }
            require(rejected, "arbitrary result payload rejected");
            rejected = false;
            try { journal.record("owner\npassword", "login", "success"); }
            catch (IllegalArgumentException expected) { rejected = true; }
            require(rejected, "control characters rejected from actor");
            require(journal.readAll().size() == 2, "rejected events are not written");
            Files.writeString(file, "tampered\\n", java.nio.file.StandardOpenOption.APPEND);
            boolean tamperDetected = false;
            try { journal.readLast(10); }
            catch (java.io.IOException expected) { tamperDetected = true; }
            require(tamperDetected, "tampered audit journal is rejected");
            long corruptedSize = Files.size(file);
            boolean appendBlocked = false;
            try { journal.record("owner", "session.revoke", "success"); }
            catch (java.io.IOException expected) { appendBlocked = true; }
            require(appendBlocked, "journal refuses to append after integrity failure");
            require(Files.size(file) == corruptedSize, "failed append preserves corrupted evidence without overwriting it");

            Path oversized = dir.resolve("oversized-audit.log");
            try (var output = Files.newOutputStream(oversized)) {
                byte[] block = new byte[1024 * 1024];
                for (int i = 0; i < 17; i++) output.write(block);
            }
            boolean oversizedRejected = false;
            try { new PegadosAuditJournal(oversized).readLast(10); }
            catch (java.io.IOException expected) { oversizedRejected = true; }
            require(oversizedRejected, "audit reader rejects files beyond the configured size limit");

            Path directoryAsJournal = dir.resolve("journal-directory");
            Files.createDirectory(directoryAsJournal);
            boolean nonRegularRejected = false;
            try { new PegadosAuditJournal(directoryAsJournal).readLast(10); }
            catch (java.io.IOException expected) { nonRegularRejected = true; }
            require(nonRegularRejected, "audit reader rejects directories and non-regular journal paths");

            System.out.println("PEGADOS_AUDIT_JOURNAL_SELF_TEST=PASS");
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
