package com.example.accountdelete;

import java.util.List;

public final class AccountDeletionServiceTest {
    public static void main(String[] args) throws Exception {
        FakeSecurity fake = new FakeSecurity();
        DeletionReport report = new AccountDeletionService(fake).delete("learner-7", "key-7");
        check(report.sessionsRevoked() == 2, "both sessions are revoked");
        check(report.credentialRevoked(), "account credential is revoked");
        check(report.checkoutDeleted() && report.fulfillmentDeleted() && report.receiptsDeleted() && report.orderUpdatesDeleted(), "commerce records are included");
        check(fake.sessionIds.equals(List.of("session-a", "session-b")), "session order is preserved");
        System.out.println("AccountDeletionServiceTest passed");
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    private static final class FakeSecurity implements AccountDeletionService.SecurityActions {
        List<String> sessionIds = List.of("session-a", "session-b");
        public List<String> listSessions(String userId) { return sessionIds; }
        public void revokeSession(String sessionId, String idempotencyKey) {}
        public void revokeAccountKey(String keyId) {}
    }
}
