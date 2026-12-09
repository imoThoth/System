package com.personalsystem.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "sync.token=" + TokenTest.TOKEN)
class TokenTest {
    static final String TOKEN = "test-token-0123456789abcdefghijklmnop";

    @Autowired Environment env;
    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path, String authorization) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + env.getProperty("local.server.port") + path));
        if (authorization != null) request.header("Authorization", authorization);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void healthNeedsNoToken() throws Exception {
        var response = get("/v1/health", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("UP"));
    }

    @Test
    void noTokenIsAProblem401() throws Exception {
        var response = get("/v1/pull?since=0", null);
        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/problem+json"));
        assertTrue(response.body().contains("Missing or wrong token"));
    }

    @Test
    void aWrongTokenIs401() throws Exception {
        assertEquals(401, get("/v1/pull?since=0", "Bearer wrong").statusCode());
    }

    @Test
    void theRightTokenGetsThrough() throws Exception {
        // There's no /v1/pull yet (that's step 3b), so getting past the filter means a 404, not a 401.
        assertNotEquals(401, get("/v1/pull?since=0", "Bearer " + TOKEN).statusCode());
    }
}