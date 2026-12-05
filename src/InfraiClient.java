package game;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;
    private final String baseUrl;

    public InfraiClient(String key, String baseUrl) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
        this.key = key;
        this.baseUrl = baseUrl;
    }

    public String request(String method, String path, String body) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (!envelope.contains("\"ok\":true")) {
                String error = extract(envelope, "code");
                if (response.statusCode() == 429 && attempt < 3) {
                    long wait = retryAfter(response, attempt);
                    Thread.sleep(wait);
                    attempt++;
                    continue;
                }
                throw new InfraiException(error == null ? "request rejected" : error, response.statusCode());
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport failure: " + response.statusCode());
            return envelope;
        }
    }

    private long retryAfter(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After").map(v -> {
            try { return Long.parseLong(v) * 1000L; } catch (NumberFormatException ignored) { return 500L << attempt; }
        }).orElse(500L << attempt);
    }

    public static String extract(String json, String field) {
        String marker = "\"" + field + "\":";
        int start = json.indexOf(marker);
        if (start < 0) return null;
        int quote = json.indexOf('"', start + marker.length());
        int end = json.indexOf('"', quote + 1);
        return quote < 0 || end < 0 ? null : json.substring(quote + 1, end);
    }

    public static final class InfraiException extends IOException {
        public final int status;
        InfraiException(String message, int status) { super(message); this.status = status; }
    }
}
