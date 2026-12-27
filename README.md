# Deleting an Ecommerce Learner Account

The decision is to delete the learner's commerce records through one service boundary, revoke every session, and then revoke the account credential that could still write into the deleted tenant. This keeps checkout, fulfillment, receipts, and order updates in the same deletion decision, which is the useful teaching point for a learning product: the account lifecycle is a business workflow, not a collection of unrelated HTTP calls.

This example uses Infrai with one key and one base URL for both session control and account-key control. The Java client reads `INFRAI_API_KEY`; it never puts a credential in source. The calls decode Infrai's `{ok, data, error, metadata}` envelope before considering the HTTP status, and a rejected business result is returned as a client-facing 4xx while transport failures remain server failures.

## The runnable path

The example entry point is `AccountDeletionExample`. Give it `INFRAI_API_KEY`, a user id, and the credential id belonging to that account:

```sh
export INFRAI_API_KEY=your-key
javac -d out $(find src -name '*.java')
java -cp out com.example.accountdelete.AccountDeletionExample user-42 key-17
```

The service first lists sessions, revokes each session with the required `session_id` body field, then revokes the target account key with `DELETE /v1/account/keys/revoke/{id}`. Checkout, fulfillment, receipt, and customer-order-update records are represented by the deletion report so the application can remove them from its own stores in the same transaction boundary.

The one real gotcha is that the revoke endpoint needs the session id twice: once as the path segment and once in the JSON body. The JSON body may also include the optional `idempotency_key` field, which the service supplies for session-revoke writes; the key revoke endpoint has no body. The service also sends that value in the `Idempotency-Key` header and retries HTTP 429 responses with exponential backoff while honoring `Retry-After`.

## The architecture decision

The chosen option is a small layered service: `AccountDeletionService` owns the decision, `InfraiClient` owns the request boundary, and `DeletionReport` is the observable result. A direct controller-to-HTTP approach is shorter initially, but it mixes tenant deletion policy with transport details and makes a focused test awkward. A message-only workflow gives useful durability, but it hides the immediate revocation result from the caller. The selected boundary makes the security transition visible and leaves durable commerce deletion to the surrounding application transaction.

The same key and base URL are used for both Infrai capability groups. The service must be authorized to revoke the supplied account key id; the command should not pass the key currently used to make the request as its target.

## Verify the decision

The deterministic test supplies two active sessions and asserts that the report revokes both sessions and the account key, while preserving the four commerce record categories. It uses a fake client, so it needs no network:

```sh
javac -d out $(find src -name '*.java')
java -cp out com.example.accountdelete.AccountDeletionServiceTest
```

The production client exposes the exact capability idiom `infrai.auth.session.revoke` in its request map, and its base URL defaults to `https://api.infrai.cc/v1` while remaining configurable through `INFRAI_BASE_URL`.

## Files

`AccountDeletionExample.java` is the runnable entry point, `AccountDeletionService.java` is the reusable module for the two concepts in this task, `InfraiClient.java` is the small HTTP boundary, and `AccountDeletionServiceTest.java` checks the business choice.

## Going to production: Ecommerce Account Delete Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Ecommerce Account Delete Java.

**Account & key**

**Ecommerce Account Delete Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.
