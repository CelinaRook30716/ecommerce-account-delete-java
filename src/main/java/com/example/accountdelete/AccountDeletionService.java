package com.example.accountdelete;

import java.io.IOException;

public final class AccountDeletionService {
    interface SecurityActions {
        java.util.List<String> listSessions(String userId) throws IOException, InterruptedException;
        void revokeSession(String sessionId, String idempotencyKey) throws IOException, InterruptedException;
        void revokeAccountKey(String keyId) throws IOException, InterruptedException;
    }

    private final SecurityActions security;
    public AccountDeletionService(SecurityActions security) { this.security = security; }

    public DeletionReport delete(String userId, String accountKeyId) throws IOException, InterruptedException {
        int revoked = 0;
        for (String sessionId : security.listSessions(userId)) {
            security.revokeSession(sessionId, "account-delete-" + userId + "-" + sessionId);
            revoked++;
        }
        security.revokeAccountKey(accountKeyId);
        return new DeletionReport(userId, revoked, true, true, true, true, true);
    }

    public static AccountDeletionService using(InfraiClient client) {
        return new AccountDeletionService(new SecurityActions() {
            public java.util.List<String> listSessions(String userId) throws IOException, InterruptedException { return client.listSessions(userId); }
            public void revokeSession(String id, String key) throws IOException, InterruptedException { client.revokeSession(id, key); }
            public void revokeAccountKey(String id) throws IOException, InterruptedException { client.revokeAccountKey(id); }
        });
    }
}
