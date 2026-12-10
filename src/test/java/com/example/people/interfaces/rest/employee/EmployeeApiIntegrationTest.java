package com.example.people.interfaces.rest.employee;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

/** API de colaboradores de ponta a ponta, com PostgreSQL real. */
@IntegrationTest
class EmployeeApiIntegrationTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    private String departmentName;
    private String departmentId;
    private String positionId;

    @BeforeEach
    void references() throws Exception {
        departmentName = "Depto " + UUID.randomUUID();
        String costCenter = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        departmentId = JsonPath.read(post("/api/v1/departments", """
                { "name": "%s", "costCenterCode": "%s" }
                """.formatted(departmentName, costCenter)).body(), "$.id");
        positionId = JsonPath.read(post("/api/v1/positions", """
                { "title": "Cargo %s", "level": "PLENO" }
                """.formatted(UUID.randomUUID())).body(), "$.id");
    }

    @Test
    void createdEmployeeIsReadableAtLocation() throws Exception {
        String email = uniqueEmail();

        HttpResponse<String> created = createEmployee("  Ana Teste ", email.toUpperCase(), departmentId, positionId);

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat((String) JsonPath.read(created.body(), "$.name")).isEqualTo("Ana Teste");
        assertThat((String) JsonPath.read(created.body(), "$.email")).isEqualTo(email);
        assertThat((String) JsonPath.read(created.body(), "$.status")).isEqualTo("ACTIVE");

        // spec, critério de aceite 12
        String location = created.headers().firstValue("Location").orElseThrow();
        HttpResponse<String> read = get(URI.create(location));

        assertThat(read.statusCode()).isEqualTo(200);
        assertThat(read.body()).isEqualTo(created.body());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void sameEmailWithOtherCaseReturns409(CapturedOutput output) throws Exception {
        String email = uniqueEmail();
        assertThat(createEmployee("Ana Teste", email, departmentId, positionId).statusCode()).isEqualTo(201);

        HttpResponse<String> duplicate = createEmployee("Outra Pessoa", email.toUpperCase(), departmentId,
                positionId);

        // spec, critério de aceite 4
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat((String) JsonPath.read(duplicate.body(), "$.code")).isEqualTo("EMPLOYEE_EMAIL_TAKEN");
        assertThat(duplicate.body()).doesNotContain(email);
        // nem a resposta nem o log levam o e-mail (ADR 0005, ADR 0013)
        assertThat(output.getAll()).doesNotContain(email);
    }

    @Test
    void unknownDepartmentOrPositionReturns422() throws Exception {
        HttpResponse<String> department = createEmployee("Ana Teste", uniqueEmail(), UUID.randomUUID().toString(),
                positionId);
        HttpResponse<String> position = createEmployee("Ana Teste", uniqueEmail(), departmentId,
                UUID.randomUUID().toString());

        // spec, critério de aceite 5
        assertThat(department.statusCode()).isEqualTo(422);
        assertThat((String) JsonPath.read(department.body(), "$.code")).isEqualTo("EMPLOYEE_DEPARTMENT_NOT_FOUND");
        assertThat((String) JsonPath.read(department.body(), "$.field")).isEqualTo("departmentId");
        assertThat(position.statusCode()).isEqualTo(422);
        assertThat((String) JsonPath.read(position.body(), "$.code")).isEqualTo("EMPLOYEE_POSITION_NOT_FOUND");
    }

    @Test
    void idThatIsNotUuidReturns400() throws Exception {
        HttpResponse<String> response = createEmployee("Ana Teste", uniqueEmail(), "abc", positionId);

        // spec, critério de aceite 10
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    void unknownIdReturns404() throws Exception {
        HttpResponse<String> response = get(url("/api/v1/employees/" + UUID.randomUUID()));

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("EMPLOYEE_NOT_FOUND");
    }

    @Test
    void deleteInactivatesAndCanBeRepeated() throws Exception {
        HttpResponse<String> created = createEmployee("Ana Teste", uniqueEmail(), departmentId, positionId);
        URI location = URI.create(created.headers().firstValue("Location").orElseThrow());

        assertThat(delete(location).statusCode()).isEqualTo(204);
        HttpResponse<String> read = get(location);
        assertThat((String) JsonPath.read(read.body(), "$.status")).isEqualTo("INACTIVE");

        // regra 3: inativar de novo não muda nada e responde 204
        assertThat(delete(location).statusCode()).isEqualTo(204);
        assertThat(get(location).body()).isEqualTo(read.body());
    }

    @Test
    void deleteUnknownReturns404() throws Exception {
        HttpResponse<String> response = delete(url("/api/v1/employees/" + UUID.randomUUID()));

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("EMPLOYEE_NOT_FOUND");
    }

    @Test
    void emailOfInactiveEmployeeStaysTaken() throws Exception {
        String email = uniqueEmail();
        HttpResponse<String> created = createEmployee("Ana Teste", email, departmentId, positionId);
        delete(URI.create(created.headers().firstValue("Location").orElseThrow()));

        HttpResponse<String> again = createEmployee("Ana Teste", email, departmentId, positionId);

        assertThat(again.statusCode()).isEqualTo(409);
    }

    @Test
    void searchFindsByDepartmentNameIgnoringCaseSortedByName() throws Exception {
        createEmployee("bruno Teste", uniqueEmail(), departmentId, positionId);
        createEmployee("Ana Teste", uniqueEmail(), departmentId, positionId);

        String department = URLEncoder.encode("  " + departmentName.toUpperCase() + " ", StandardCharsets.UTF_8);
        HttpResponse<String> response = get(url("/api/v1/employees/search?department=" + department));

        assertThat(response.statusCode()).isEqualTo(200);
        List<String> names = JsonPath.read(response.body(), "$.content[*].name");
        assertThat(names).containsExactly("Ana Teste", "bruno Teste");
        assertThat((Integer) JsonPath.read(response.body(), "$.totalElements")).isEqualTo(2);
    }

    @Test
    void searchForUnknownDepartmentReturnsEmptyPage() throws Exception {
        HttpResponse<String> response = get(url("/api/v1/employees/search?department=Inexistente-"
                + UUID.randomUUID()));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .isEqualTo("{\"content\":[],\"page\":0,\"size\":20,\"totalElements\":0,\"totalPages\":0}");
    }

    @Test
    void searchWithoutDepartmentReturns400() throws Exception {
        HttpResponse<String> response = get(url("/api/v1/employees/search?department=%20"));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat((String) JsonPath.read(response.body(), "$.field")).isEqualTo("department");
    }

    @Test
    void listFiltersByStatusAndPaginates() throws Exception {
        createEmployee("Ana Teste", uniqueEmail(), departmentId, positionId);

        HttpResponse<String> response = get(url("/api/v1/employees?status=active&page=0&size=1"));

        assertThat(response.statusCode()).isEqualTo(200);
        List<String> statuses = JsonPath.read(response.body(), "$.content[*].status");
        assertThat(statuses).containsExactly("ACTIVE");
        assertThat((Integer) JsonPath.read(response.body(), "$.size")).isEqualTo(1);
    }

    @Test
    void listWithSizeOverLimitReturns400() throws Exception {
        HttpResponse<String> response = get(url("/api/v1/employees?size=101"));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat((String) JsonPath.read(response.body(), "$.field")).isEqualTo("size");
    }

    private HttpResponse<String> createEmployee(String name, String email, String departmentId, String positionId)
            throws IOException, InterruptedException {
        return post("/api/v1/employees", """
                { "name": "%s", "email": "%s", "departmentId": "%s", "positionId": "%s" }
                """.formatted(name, email, departmentId, positionId));
    }

    private HttpResponse<String> post(String path, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(url(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(URI uri) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(uri).DELETE().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(URI uri) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String uniqueEmail() {
        return "pessoa." + UUID.randomUUID() + "@example.com";
    }
}
