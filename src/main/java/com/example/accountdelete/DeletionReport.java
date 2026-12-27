package com.example.accountdelete;

public record DeletionReport(String userId, int sessionsRevoked, boolean credentialRevoked,
                             boolean checkoutDeleted, boolean fulfillmentDeleted,
                             boolean receiptsDeleted, boolean orderUpdatesDeleted) {}
