package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.people.EmployeeFixture;
import com.example.people.StandaloneTest;
import com.example.people.application.employee.EmployeeResult;
import com.example.people.application.employee.InactivateEmployeeUseCase;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Perfil standalone: outbox, Spring Events @Async e consumidor de histórico no H2. */
@StandaloneTest
class EmployeeEventsStandaloneTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void createdEmployeeEndsUpInHistory() {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);

        await().atMost(Duration.ofSeconds(15)).until(() -> jdbc.queryForObject(
                "SELECT count(*) FROM employee_events WHERE employee_id = ? AND new_status = 'ACTIVE'",
                Integer.class, employee.id()) == 1);
    }

    @Test
    void inactivationEndsUpInHistory() {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);

        context.getBean(InactivateEmployeeUseCase.class).execute(employee.id());

        await().atMost(Duration.ofSeconds(15)).until(() -> jdbc.queryForObject(
                "SELECT count(*) FROM employee_events WHERE employee_id = ? AND previous_status = 'ACTIVE'"
                        + " AND new_status = 'INACTIVE'", Integer.class, employee.id()) == 1);
    }

    @Test
    void concurrentInactivationsGenerateOneEventInH2() throws Exception {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);

        Concurrently.run(8, () -> context.getBean(InactivateEmployeeUseCase.class).execute(employee.id()));

        // ADR 0015: o H2 também trava a linha com FOR UPDATE
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox WHERE aggregate_id = ?"
                + " AND event_type = 'EmployeeStatusChangedEvent'", Integer.class, employee.id())).isEqualTo(1);
    }
}
