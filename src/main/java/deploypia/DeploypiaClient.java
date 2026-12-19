package deploypia;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import deploypia.resources.StorageResource;

/** Deploypia Storage SDK. Create it on a server; the key stays there. */
public final class DeploypiaClient {
    public static final String DEFAULT_BASE_URL = "https://www.deploypia.com/api/v1";

    private final String apiKey;
    private final String baseUrl;
    private final HttpClient http;
    public final StorageResource storage = new StorageResource(this);

    public DeploypiaClient(String baseUrl, String apiKey) { this(baseUrl, apiKey, HttpClient.newHttpClient()); }

    public String apiKey() { return apiKey; }

    public String baseUrl() { return baseUrl; }

    public DeploypiaClient(String baseUrl, String apiKey, HttpClient http) {
        if (apiKey == null || apiKey.isEmpty()) throw new IllegalArgumentException("Deploypia needs an apiKey");
        String b = baseUrl == null || baseUrl.isEmpty() ? DEFAULT_BASE_URL : baseUrl;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        this.baseUrl = b;
        this.apiKey = apiKey;
        this.http = http;
    }

    public static DeploypiaClient createClient(String apiKey, String baseUrl) { return new DeploypiaClient(baseUrl, apiKey); }

    public static String enc(String v) { return URLEncoder.encode(v, StandardCharsets.UTF_8); }

    /** Builds a picture link without a network call. Pass null for what you leave out. */
    public static String url(String id, Integer w, Integer h, String fit, String format, String baseUrl) {
        List<String> q = new ArrayList<>();
        if (w != null) q.add("w=" + w);
        if (h != null) q.add("h=" + h);
        if (fit != null) q.add("fit=" + enc(fit));
        if (format != null) q.add("format=" + enc(format));
        String b = baseUrl == null ? DEFAULT_BASE_URL : baseUrl;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b + "/storage/d/" + enc(id) + (q.isEmpty() ? "" : "?" + String.join("&", q));
    }

    public String url(String id, Integer w, Integer h, String fit, String format) { return url(id, w, h, fit, format, baseUrl); }

    /** Sends one authorised request and returns the answer body. Used by the resources. */
    public String call(String method, String path, String auth, byte[] body, String contentType) {
        HttpRequest.Builder r = HttpRequest.newBuilder(URI.create(baseUrl + path)).header("Authorization", "Bearer " + auth);
        if (contentType != null) r.header("Content-Type", contentType);
        r.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
        try {
            HttpResponse<String> res = http.send(r.build(), HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) {
                String message = null;
                try { Object e = Json.object(res.body()).get("error"); message = e == null ? null : e.toString(); } catch (RuntimeException ignored) { }
                throw new DeploypiaApiError(message != null ? message : "Request failed with " + res.statusCode(), res.statusCode(), res.body());
            }
            return res.body();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }
}
