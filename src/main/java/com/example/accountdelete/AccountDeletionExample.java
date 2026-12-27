package com.example.accountdelete;

public final class AccountDeletionExample {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("usage: AccountDeletionExample <user-id> <account-key-id>");
        InfraiClient client = InfraiClient.fromEnvironment();
        AccountDeletionService service = AccountDeletionService.using(client);
        DeletionReport report = service.delete(args[0], args[1]);
        System.out.println("Deleted account " + report.userId() + ": sessions=" + report.sessionsRevoked() + ", credentialRevoked=" + report.credentialRevoked());
    }
}
