package com.personalsystem.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "sync.token=" + TokenTest.TOKEN)
@Import(TestDatabase.class)
class SyncFlowTest {
    @Autowired Environment env;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void emptyTable() {
        jdbc.sql("TRUNCATE sync_record RESTART IDENTITY").update();
    }

    private String url(String path) {
        return "http://localhost:" + env.getProperty("local.server.port") + path;
    }

    private HttpResponse<String> push(String body) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url("/v1/push")))
                .header("Authorization", "Bearer " + TokenTest.TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode pull(long since, int limit) throws Exception {
        var response = http.send(HttpRequest.newBuilder(URI.create(url("/v1/pull?since=" + since + "&limit=" + limit)))
                .header("Authorization", "Bearer " + TokenTest.TOKEN).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private static String quest(String id, long updatedAt, String device, String name) {
        return """
            {"type":"quest","id":"%s","schema":1,"payload":{"name":"%s","futureField":"kept"},"updatedAt":%d,"deviceId":"%s","deleted":false}"""
                .formatted(id, name, updatedAt, device);
    }

    private static String pushBody(String device, String... records) {
        return "{\"deviceId\":\"" + device + "\",\"records\":[" + String.join(",", records) + "]}";
    }

    @Test
    void whatOneDevicePushesTheOtherPulls() throws Exception {
        var response = push(pushBody("phone", quest("q1", 1000, "phone", "Read")));
        assertEquals(200, response.statusCode(), response.body());
        JsonNode pulled = pull(0, 500);
        assertEquals(1, pulled.get("records").size());
        assertEquals("Read", pulled.get("records").get(0).get("payload").get("name").asString());
        assertEquals("kept", pulled.get("records").get(0).get("payload").get("futureField").asString());
        assertFalse(pulled.get("more").asBoolean());
    }

    @Test
    void theNewestEditWinsAndAnOlderOneIsIgnored() throws Exception {
        push(pushBody("phone", quest("q1", 2000, "phone", "New name")));
        JsonNode result = json.readTree(push(pushBody("laptop", quest("q1", 1000, "laptop", "Old name"))).body());
        assertEquals(0, result.get("stored").asInt());
        assertEquals(1, result.get("ignored").asInt());
        assertEquals("New name", pull(0, 500).get("records").get(0).get("payload").get("name").asString());
    }

    @Test
    void anUpdateMovesTheRecordAfterTheCursor() throws Exception {
        push(pushBody("phone", quest("q1", 1000, "phone", "First")));
        long cursor = pull(0, 500).get("cursor").asLong();
        push(pushBody("laptop", quest("q1", 2000, "laptop", "Second")));
        JsonNode after = pull(cursor, 500);
        assertEquals(1, after.get("records").size());
        assertEquals("Second", after.get("records").get(0).get("payload").get("name").asString());
    }

    @Test
    void pagesComeWithMore() throws Exception {
        push(pushBody("phone", quest("a", 1, "phone", "A"), quest("b", 1, "phone", "B"), quest("c", 1, "phone", "C")));
        JsonNode first = pull(0, 2);
        assertEquals(2, first.get("records").size());
        assertTrue(first.get("more").asBoolean());
        JsonNode second = pull(first.get("cursor").asLong(), 2);
        assertEquals(1, second.get("records").size());
        assertFalse(second.get("more").asBoolean());
    }

    @Test
    void aBadRecordIsA400Problem() throws Exception {
        var response = push(pushBody("phone", quest("q1", 1000, "phone", "X").replace("\"quest\"", "\"Quest!\"")));
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("type must be lower case"));
    }
}