package com.pegados.platform.security;

import com.pegados.platform.audit.PegadosAuditJournal;
import java.util.Set;

/**
 * Routes session lifecycle operations through the PEGADOS audit journal.
 * Every event is attributed to the authenticated actor; tokens and secrets are never logged.
 */
public final class PegadosAuditedSessionService {
    private final PegadosSessionRegistry sessions;
    private final PegadosAuditJournal audit;

    public PegadosAuditedSessionService(PegadosSessionRegistry sessions, PegadosAuditJournal audit) {
        if (sessions == null || audit == null) throw new IllegalArgumentException("sessions and audit are required");
        this.sessions = sessions;
        this.audit = audit;
    }

    public String issue(String actorSubject, String subject, Set<String> roles, long lifetimeSeconds) throws Exception {
        String actor = requireActor(actorSubject);
        try {
            String token = sessions.issue(subject, roles, lifetimeSeconds);
            audit.record(actor, "session.issue", "success");
            return token;
        } catch (Exception failure) {
            audit.record(actor, "session.issue", "failure");
            throw failure;
        }
    }

    public PegadosIdentity.Claims validate(String actorSubject, String token) throws Exception {
        String actor = requireActor(actorSubject);
        PegadosIdentity.Claims claims;
        try {
            claims = sessions.validate(token);
        } catch (Exception failure) {
            audit.record(actor, "session.validate", "failure");
            throw failure;
        }
        audit.record(actor, "session.validate", claims == null ? "denied" : "success");
        return claims;
    }

    public boolean revoke(String actorSubject, String token) throws Exception {
        String actor = requireActor(actorSubject);
        try {
            boolean revoked = sessions.revoke(token);
            audit.record(actor, "session.revoke", revoked ? "success" : "denied");
            return revoked;
        } catch (Exception failure) {
            audit.record(actor, "session.revoke", "failure");
            throw failure;
        }
    }

    private static String requireActor(String actorSubject) {
        if (actorSubject == null || !actorSubject.matches("[A-Za-z0-9@._:-]{1,120}")) {
            throw new SecurityException("authenticated actor subject is required");
        }
        return actorSubject;
    }
}
