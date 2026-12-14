package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import java.time.Instant;

/**
 * Owner-only authorization gate for PEGADOS CORE critical operations.
 * The canonical owner subject is injected by deployment configuration.
 */
public final class PegadosOwnerAuthorization {
    private final String ownerSubject;
    private final PegadosAuditJournal audit;

    public PegadosOwnerAuthorization(String ownerSubject, PegadosAuditJournal audit) {
        if (ownerSubject == null || !ownerSubject.matches("[A-Za-z0-9@._:-]{1,120}"))
            throw new IllegalArgumentException("configured owner subject is required and must be auditable");
        if (audit == null) throw new IllegalArgumentException("audit journal is required");
        this.ownerSubject = ownerSubject;
        this.audit = audit;
    }

    public void requireOwner(PegadosIdentity.Claims claims, String operation) throws Exception {
        if (operation == null || !operation.matches("[a-z][a-z0-9_.-]{1,63}"))
            throw new IllegalArgumentException("invalid operation");
        boolean allowed = claims != null
            && ownerSubject.equals(claims.subject())
            && claims.hasRole("OWNER")
            && claims.expiresAtEpochSeconds() > Instant.now().getEpochSecond();
        String actor = claims == null ? "anonymous" : safeActor(claims.subject());
        audit.record(actor, "authorization." + operation, allowed ? "success" : "denied");
        if (!allowed) throw new SecurityException("owner authorization required");
    }

    private static String safeActor(String subject) {
        if (subject != null && subject.matches("[A-Za-z0-9@._:-]{1,120}")) return subject;
        return "invalid-subject";
    }
}
