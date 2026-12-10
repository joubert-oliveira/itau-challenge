package com.example.people.infrastructure.messaging;

import static org.awaitility.Awaitility.await;

import com.example.people.EmployeeFixture;
import com.example.people.StandaloneTest;
import com.example.people.application.employee.EmployeeResult;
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
}
