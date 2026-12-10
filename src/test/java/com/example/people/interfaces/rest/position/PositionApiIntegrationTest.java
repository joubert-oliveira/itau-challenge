package com.example.people.interfaces.rest.position;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/** API de cargos de ponta a ponta, com PostgreSQL real. */
@IntegrationTest
class PositionApiIntegrationTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Test
    void createdPositionIsReadableAtLocation() throws Exception {
        String title = "Analista " + UUID.randomUUID();

        HttpResponse<String> created = post(title, " pleno ");

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat((String) JsonPath.read(created.body(), "$.title")).isEqualTo(title);
        assertThat((String) JsonPath.read(created.body(), "$.level")).isEqualTo("PLENO");

        // spec, critério de aceite 12
        String location = created.headers().firstValue("Location").orElseThrow();
        HttpResponse<String> read = http.send(HttpRequest.newBuilder(URI.create(location)).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(read.statusCode()).isEqualTo(200);
        assertThat(read.body()).isEqualTo(created.body());
    }

    @Test
    void sameTitleAndLevelWithOtherCaseReturns409() throws Exception {
        String title = "Analista " + UUID.randomUUID();
        assertThat(post(title, "PLENO").statusCode()).isEqualTo(201);

        HttpResponse<String> duplicate = post(title.toUpperCase(), "pleno");

        // spec, critério de aceite 4
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat((String) JsonPath.read(duplicate.body(), "$.code")).isEqualTo("POSITION_ALREADY_EXISTS");
    }

    @Test
    void sameTitleInOtherLevelIsCreated() throws Exception {
        String title = "Analista " + UUID.randomUUID();
        assertThat(post(title, "JUNIOR").statusCode()).isEqualTo(201);

        assertThat(post(title, "SENIOR").statusCode()).isEqualTo(201);
    }

    @Test
    void invalidLevelReturns400() throws Exception {
        HttpResponse<String> response = post("Analista " + UUID.randomUUID(), "TRAINEE");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat((String) JsonPath.read(response.body(), "$.field")).isEqualTo("level");
    }

    @Test
    void unknownIdReturns404() throws Exception {
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(url("/api/v1/positions/" + UUID.randomUUID())).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("POSITION_NOT_FOUND");
    }

    private HttpResponse<String> post(String title, String level) throws IOException, InterruptedException {
        String body = """
                { "title": "%s", "level": "%s" }
                """.formatted(title, level);
        HttpRequest request = HttpRequest.newBuilder(url("/api/v1/positions"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
