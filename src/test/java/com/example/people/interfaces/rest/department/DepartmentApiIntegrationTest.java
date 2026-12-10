package com.example.people.interfaces.rest.department;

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

/** API de departamentos de ponta a ponta, com PostgreSQL real. */
@IntegrationTest
class DepartmentApiIntegrationTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Test
    void createdDepartmentIsReadableAtLocation() throws Exception {
        String name = "RH " + UUID.randomUUID();
        String code = uniqueCode();

        HttpResponse<String> created = post(name, code.toLowerCase());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat((String) JsonPath.read(created.body(), "$.name")).isEqualTo(name);
        assertThat((String) JsonPath.read(created.body(), "$.costCenterCode")).isEqualTo(code);

        // spec, critério de aceite 12
        String location = created.headers().firstValue("Location").orElseThrow();
        HttpResponse<String> read = http.send(HttpRequest.newBuilder(URI.create(location)).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(read.statusCode()).isEqualTo(200);
        assertThat(read.body()).isEqualTo(created.body());
    }

    @Test
    void sameNameWithOtherCaseReturns409() throws Exception {
        String name = "Financeiro " + UUID.randomUUID();
        assertThat(post(name, uniqueCode()).statusCode()).isEqualTo(201);

        HttpResponse<String> duplicate = post(name.toUpperCase(), uniqueCode());

        // spec, critério de aceite 4
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat((String) JsonPath.read(duplicate.body(), "$.code")).isEqualTo("DEPARTMENT_NAME_TAKEN");
    }

    @Test
    void unknownIdReturns404() throws Exception {
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(url("/api/v1/departments/" + UUID.randomUUID())).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("DEPARTMENT_NOT_FOUND");
    }

    private HttpResponse<String> post(String name, String code) throws IOException, InterruptedException {
        String body = """
                { "name": "%s", "costCenterCode": "%s" }
                """.formatted(name, code);
        HttpRequest request = HttpRequest.newBuilder(url("/api/v1/departments"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String uniqueCode() {
        return "CC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
