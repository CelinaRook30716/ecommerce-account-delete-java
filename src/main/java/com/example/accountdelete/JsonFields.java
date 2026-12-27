package com.example.accountdelete;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class JsonFields {
    private JsonFields() {}

    static Map<String, String> envelope(String json) {
        Map<String, String> result = new HashMap<>();
        result.put("ok", value(json, "ok"));
        result.put("code", value(json, "code"));
        result.put("message", value(json, "message"));
        return result;
    }

    static List<String> arrayStrings(String json, String field) {
        List<String> values = new ArrayList<>();
        String marker = "\"" + field + "\":\"";
        int at = 0;
        while ((at = json.indexOf(marker, at)) >= 0) {
            int start = at + marker.length();
            int end = json.indexOf('"', start);
            if (end < 0) break;
            values.add(json.substring(start, end));
            at = end + 1;
        }
        return values;
    }

    static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    static long retryAfter(HttpResponse<String> response, int attempt) {
        String header = response.headers().firstValue("Retry-After").orElse("");
        try { return Math.max(100L, Long.parseLong(header) * 1000L); }
        catch (NumberFormatException ignored) { return 250L * (1L << attempt); }
    }
    private static String value(String json, String field) {
        String marker = "\"" + field + "\":";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        if (json.startsWith("true", start)) return "true";
        if (json.startsWith("false", start)) return "false";
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return end < 0 ? "" : json.substring(start + 1, end);
        }
        return "";
    }
}
