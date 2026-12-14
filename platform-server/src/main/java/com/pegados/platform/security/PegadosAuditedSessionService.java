package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import java.util.Set;

/**
 * Routes session lifecycle operations through the PEGADOS audit journal.
 * Tokens and secrets are never written to audit records.
 */
public final class PegadosAuditedSessionService {
    private static final String ACTOR = "system";
    private final PegadosSessionRegistry sessions;
    private final PegadosAuditJournal audit;

    public PegadosAuditedSessionService(PegadosSessionRegistry sessions, PegadosAuditJournal audit) {
        if (sessions == null || audit == null) throw new IllegalArgumentException("sessions and audit are required");
        this.sessions = sessions;
        this.audit = audit;
    }

    public String issue(String subject, Set<String> roles, long lifetimeSeconds) throws Exception {
        try {
            String token = sessions.issue(subject, roles, lifetimeSeconds);
            audit.record(ACTOR, "session.issue", "success");
            return token;
        } catch (Exception failure) {
            audit.record(ACTOR, "session.issue", "failure");
            throw failure;
        }
    }

    public PegadosIdentity.Claims validate(String token) throws Exception {
        PegadosIdentity.Claims claims;
        try {
            claims = sessions.validate(token);
        } catch (Exception failure) {
            audit.record(ACTOR, "session.validate", "failure");
            throw failure;
        }
        audit.record(ACTOR, "session.validate", claims == null ? "denied" : "success");
        return claims;
    }

    public boolean revoke(String token) throws Exception {
        try {
            boolean revoked = sessions.revoke(token);
            audit.record(ACTOR, "session.revoke", revoked ? "success" : "denied");
            return revoked;
        } catch (Exception failure) {
            audit.record(ACTOR, "session.revoke", "failure");
            throw failure;
        }
    }
}
