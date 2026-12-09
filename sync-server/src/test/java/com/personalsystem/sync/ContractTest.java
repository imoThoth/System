package com.personalsystem.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The server against sync-contract/samples: the same files the app's tests read.
 * If either side drifts from the contract, its build fails.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "sync.token=" + TokenTest.TOKEN)
@Import(TestDatabase.class)
class ContractTest {
    private static final Path SAMPLES = Path.of("..", "sync-contract", "samples");

    @Autowired Environment env;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void emptyTable() {
        jdbc.sql("TRUNCATE sync_record RESTART IDENTITY").update();
    }

    private String sample(String name) throws Exception {
        return Files.readString(SAMPLES.resolve(name));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + env.getProperty("local.server.port") + path));
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> pushSample() throws Exception {
        return send(request("/v1/push")
                .header("Authorization", "Bearer " + TokenTest.TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(sample("push-request.json")))
                .build());
    }

    private static Set<String> fields(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.propertyNames().forEach(names::add);
        return names;
    }

    @Test
    void pushingTheSampleGivesTheSampleResponse() throws Exception {
        var response = pushSample();
        assertEquals(200, response.statusCode(), response.body());
        assertEquals(json.readTree(sample("push-response.json")), json.readTree(response.body()));
    }

    @Test
    void aPulledRecordIsExactlyTheSampleRecordUnknownFieldsIncluded() throws Exception {
        pushSample();
        var response = send(request("/v1/pull?since=0").header("Authorization", "Bearer " + TokenTest.TOKEN).build());
        assertEquals(200, response.statusCode(), response.body());

        JsonNode expected = json.readTree(sample("pull-response.json"));
        JsonNode actual = json.readTree(response.body());
        assertEquals(fields(expected), fields(actual), "pull response fields");
        assertEquals(expected.get("records").get(0), actual.get("records").get(0));
    }

    @Test
    void noTokenGivesTheSampleProblem() throws Exception {
        var response = send(request("/v1/pull?since=0").build());
        assertEquals(401, response.statusCode());
        assertEquals(json.readTree(sample("problem-unauthorized.json")), json.readTree(response.body()));
    }
}