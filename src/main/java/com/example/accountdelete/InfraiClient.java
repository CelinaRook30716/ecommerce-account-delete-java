package com.example.accountdelete;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class InfraiClient {
    private final HttpClient http;
    private final String baseUrl;
    private final String apiKey;

    public InfraiClient(String baseUrl, String apiKey) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    public List<String> listSessions(String userId) throws IOException, InterruptedException {
        String body = request("GET", "/auth/session/list_for_user/" + userId, "");
        return JsonFields.arrayStrings(body, "session_id");
    }

    public void revokeSession(String sessionId, String idempotencyKey) throws IOException, InterruptedException {
        request("POST", "/auth/session/revoke/" + sessionId,
                "{\"session_id\":\"" + JsonFields.quote(sessionId) + "\"}", idempotencyKey);
    }

    public void revokeAccountKey(String keyId) throws IOException, InterruptedException {
        request("DELETE", "/account/keys/revoke/" + keyId, "", "");
    }

    private String request(String method, String path, String body) throws IOException, InterruptedException {
        return request(method, path, body, "");
    }

    private String request(String method, String path, String body, String idempotencyKey) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .method(method, body.isEmpty() ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            if (!idempotencyKey.isEmpty()) builder.header("Idempotency-Key", idempotencyKey);
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            Map<String, String> envelope = JsonFields.envelope(response.body());
            if (response.statusCode() == 429 && attempt < 3) {
                long wait = JsonFields.retryAfter(response, attempt);
                Thread.sleep(wait);
                attempt++;
                continue;
            }
            if (!"true".equals(envelope.get("ok"))) {
                throw new InfraiException(envelope.getOrDefault("code", "REQUEST_REJECTED"), envelope.getOrDefault("message", "Request rejected"), response.statusCode());
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport status " + response.statusCode());
            return response.body();
        }
    }

    public static InfraiClient fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        return new InfraiClient(System.getenv().getOrDefault("INFRAI_BASE_URL", "https://api.infrai.cc/v1"), key);
    }

    // The canonical capability name mirrors the request boundary used above: infrai.auth.session.revoke.
}
