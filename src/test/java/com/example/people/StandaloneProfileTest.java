package com.example.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.AlreadyExistsException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/** A aplicação sobe sem containers, com H2 (spec, critério de aceite 9). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("standalone")
class StandaloneProfileTest {

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Autowired
    private DataSource dataSource;

    @Autowired
    private DepartmentRepository departments;

    @Autowired
    private PositionRepository positions;

    @LocalServerPort
    private int port;

    @Test
    void usesH2() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
        }
    }

    /** O H2 escreve o nome da constraint de outro jeito; a tradução em 409 precisa valer igual. */
    @Test
    void departmentConstraintsBecomeDomainErrorsOnH2() {
        Clock clock = Clock.systemUTC();
        departments.save(Department.create(new DepartmentName("Standalone"), new CostCenterCode("SA1"), clock));
        Department sameName = Department.create(new DepartmentName("STANDALONE"), new CostCenterCode("SA2"), clock);
        Department sameCode = Department.create(new DepartmentName("Other"), new CostCenterCode("sa1"), clock);

        assertThatThrownBy(() -> departments.save(sameName))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_NAME_TAKEN"));
        assertThatThrownBy(() -> departments.save(sameCode))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_COST_CENTER_TAKEN"));
    }

    @Test
    void positionConstraintBecomesDomainErrorOnH2() {
        Clock clock = Clock.systemUTC();
        positions.save(Position.create(new PositionTitle("Standalone"), PositionLevel.PLENO, clock));
        Position sameTitleAndLevel = Position.create(new PositionTitle("STANDALONE"), PositionLevel.PLENO, clock);

        assertThatThrownBy(() -> positions.save(sameTitleAndLevel))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("POSITION_ALREADY_EXISTS"));
    }

    @Test
    void healthIsUp() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"");
    }

    @Test
    void servesSwaggerUi() throws IOException, InterruptedException {
        assertThat(get("/swagger-ui.html").statusCode()).isEqualTo(200);
        assertThat(get("/v3/api-docs").statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
