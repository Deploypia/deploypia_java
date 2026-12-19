package deploypia.resources;

import deploypia.DeploypiaClient;
import deploypia.Json;
import deploypia.schemas.ListResult;
import deploypia.schemas.StoredFile;
import deploypia.schemas.UploadToken;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The Storage calls. */
public final class StorageResource {
    private final DeploypiaClient client;

    public StorageResource(DeploypiaClient client) { this.client = client; }

    private StoredFile file(Map<String, Object> r) {
        String id = (String) r.get("id");
        return new StoredFile(id, client.url(id, null, null, null, null), ((Number) r.get("size")).longValue(), (String) r.get("content_type"), (String) r.get("name"),
                (String) r.get("folder"), r.get("width") == null ? null : ((Number) r.get("width")).intValue(), r.get("height") == null ? null : ((Number) r.get("height")).intValue(),
                (String) r.get("created_at"));
    }

    private StoredFile send(String path, String auth, byte[] data, String folder, String name, boolean acceptRules) {
        String n = name == null ? "file" : name;
        String boundary = "deploypia" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Map<String, String> fields = new LinkedHashMap<>();
        if (folder != null) fields.put("folder", folder);
        if (acceptRules) fields.put("accept_rules", "1");
        fields.put("name", n);
        for (Map.Entry<String, String> f : fields.entrySet()) {
            out.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey() + "\"\r\n\r\n" + f.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        out.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + n.replace("\"", "") + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.writeBytes(data);
        out.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return file(Json.object(client.call("POST", path, auth, out.toByteArray(), "multipart/form-data; boundary=" + boundary)));
    }

    /** Stores a file and returns its id, url, size and type. Pass null for folder or name to leave them out. */
    public StoredFile upload(byte[] data, String folder, String name) { return send("/storage/files", client.apiKey(), data, folder, name, false); }

    /** The same upload, confirming the Storage rules, which the first upload of an account needs. */
    public StoredFile upload(byte[] data, String folder, String name, boolean acceptRules) { return send("/storage/files", client.apiKey(), data, folder, name, acceptRules); }

    /** Uploads with a token a server made, so no API key is needed. */
    public StoredFile uploadWithToken(String token, byte[] data, String folder, String name) { return send("/storage/signed-upload", token, data, folder, name, false); }

    @SuppressWarnings("unchecked")
    public ListResult list(String folder, String q, Integer limit, Integer offset) {
        List<String> params = new ArrayList<>();
        if (folder != null) params.add("folder=" + DeploypiaClient.enc(folder));
        if (q != null) params.add("q=" + DeploypiaClient.enc(q));
        if (limit != null) params.add("limit=" + limit);
        if (offset != null) params.add("offset=" + offset);
        Map<String, Object> r = Json.object(client.call("GET", "/storage/files" + (params.isEmpty() ? "" : "?" + String.join("&", params)), client.apiKey(), null, null));
        List<StoredFile> items = new ArrayList<>();
        for (Object o : (List<Object>) r.get("items")) items.add(file((Map<String, Object>) o));
        return new ListResult(items, ((Number) r.get("total")).longValue(), ((Number) r.get("limit")).longValue(), ((Number) r.get("offset")).longValue());
    }

    public void delete(String id) { client.call("DELETE", "/storage/files/" + DeploypiaClient.enc(id), client.apiKey(), null, null); }

    /** Puts a file in another folder; its link does not change. */
    public StoredFile move(String id, String folder) {
        return file(Json.object(client.call("PATCH", "/storage/files/" + DeploypiaClient.enc(id), client.apiKey(), ("{\"folder\":" + Json.quote(folder) + "}").getBytes(StandardCharsets.UTF_8), "application/json")));
    }

    /** A short-lived token for an upload from a browser or an app. Hand over only the token, never the key. */
    public UploadToken createUploadToken(String folder, Long maxBytes, Integer ttlSeconds, Integer uses) {
        List<String> parts = new ArrayList<>();
        if (folder != null) parts.add("\"folder\":" + Json.quote(folder));
        if (maxBytes != null) parts.add("\"max_bytes\":" + maxBytes);
        if (ttlSeconds != null) parts.add("\"ttl_seconds\":" + ttlSeconds);
        if (uses != null) parts.add("\"uses\":" + uses);
        Map<String, Object> r = Json.object(client.call("POST", "/storage/upload-tokens", client.apiKey(), ("{" + String.join(",", parts) + "}").getBytes(StandardCharsets.UTF_8), "application/json"));
        return new UploadToken((String) r.get("token"), (String) r.get("folder"), r.get("max_bytes") == null ? null : ((Number) r.get("max_bytes")).longValue(), ((Number) r.get("uses")).longValue(), (String) r.get("expires_at"));
    }
}
