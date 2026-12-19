package deploypia;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import deploypia.schemas.StoredFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class StorageTest {
    static final String ID = "11111111-2222-3333-4444-555555555555";
    static final String ROW = "{\"id\":\"" + ID + "\",\"folder\":\"blog\",\"key\":\"k\",\"name\":\"a.png\",\"content_type\":\"image/png\",\"size\":3,\"width\":1,\"height\":1,\"created_at\":\"2026-12-19T00:00:00Z\"}";

    HttpServer server;
    final List<String> seen = new ArrayList<>();

    DeploypiaClient mock(int status, String body) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            String bodyIn = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            seen.add(ex.getRequestMethod() + " " + ex.getRequestURI() + " " + ex.getRequestHeaders().getFirst("Authorization") + " " + bodyIn);
            byte[] out = body.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, status == 204 ? -1 : out.length);
            if (status != 204) ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        return DeploypiaClient.createClient("spt_key", "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() { if (server != null) server.stop(0); }

    @Test
    void uploadSendsKeyAndReturnsFile() throws Exception {
        DeploypiaClient c = mock(201, ROW);
        StoredFile f = c.storage.upload(new byte[] {1, 2, 3}, "blog", "a.png");
        assertEquals(ID, f.id);
        assertEquals(3, f.size);
        assertEquals("image/png", f.type);
        assertTrue(f.url.endsWith("/storage/d/" + ID));
        assertTrue(seen.get(0).startsWith("POST /storage/files Bearer spt_key"));
        assertTrue(seen.get(0).contains("blog"));
    }


    @Test
    void listMoveDeleteAndToken() throws Exception {
        DeploypiaClient c = mock(200, "{\"items\":[" + ROW + "],\"total\":1,\"limit\":50,\"offset\":0}");
        assertEquals(ID, c.storage.list("blog", null, null, null).items.get(0).id);
        assertTrue(seen.get(0).startsWith("GET /storage/files?folder=blog "));
        stop(); seen.clear();
        c = mock(200, ROW);
        c.storage.move(ID, "news");
        assertTrue(seen.get(0).startsWith("PATCH ") && seen.get(0).endsWith("{\"folder\":\"news\"}"));
        stop(); seen.clear();
        c = mock(204, "");
        c.storage.delete(ID);
        assertTrue(seen.get(0).startsWith("DELETE "));
        stop(); seen.clear();
        c = mock(201, "{\"token\":\"spu_x\",\"folder\":\"a\",\"max_bytes\":null,\"uses\":1,\"expires_at\":\"x\"}");
        assertEquals("spu_x", c.storage.createUploadToken("a", null, null, null).token);
    }


    @Test
    void uploadWithTokenUsesTheTokenNotTheKey() throws Exception {
        DeploypiaClient c = mock(201, ROW);
        c.storage.uploadWithToken("spu_abc", new byte[] {1}, null, null);
        assertTrue(seen.get(0).startsWith("POST /storage/signed-upload Bearer spu_abc"));
    }

}
