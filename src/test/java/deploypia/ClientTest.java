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

class ClientTest {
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
    void urlBuildsLinksWithoutARequest() {
        assertEquals("https://www.deploypia.com/api/v1/storage/d/" + ID, DeploypiaClient.url(ID, null, null, null, null, null));
        assertEquals("https://x.test/api/v1/storage/d/" + ID + "?w=400&h=300&fit=cover&format=webp", DeploypiaClient.url(ID, 400, 300, "cover", "webp", "https://x.test/api/v1/"));
    }


    @Test
    void apiErrorCarriesStatusAndBody() throws Exception {
        DeploypiaClient c = mock(402, "{\"error\":\"Save a card to start using Storage\"}");
        DeploypiaApiError e = assertThrows(DeploypiaApiError.class, () -> c.storage.upload(new byte[] {1}, null, null));
        assertEquals(402, e.getStatus());
        assertTrue(e.getBody().contains("card"));
    }


    @Test
    void liveSmokeTest() {
        String key = System.getenv("DEPLOYPIA_TEST_KEY");
        Assumptions.assumeTrue(key != null && !key.isEmpty(), "DEPLOYPIA_TEST_KEY not set");
        assertNotNull(DeploypiaClient.createClient(key, null).storage.list(null, null, 1, null).items);
    }
}
