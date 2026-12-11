package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.people.EmployeeFixture;
import com.example.people.IntegrationTest;
import com.example.people.application.employee.EmployeeResult;
import com.example.people.application.employee.InactivateEmployeeUseCase;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;

/** Outbox, Kafka e os dois consumidores de ponta a ponta (spec, seção 3). */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class EmployeeEventsIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private EventEnvelopeCodec codec;

    @Test
    void createdEmployeeEndsUpInHistory(CapturedOutput output) {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);

        // spec, critério de aceite 1
        await().atMost(TIMEOUT).until(() -> historyRows(employee.id()) == 1);
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT event_type, previous_status, new_status FROM employee_events WHERE employee_id = ?",
                employee.id());
        assertThat(row).containsEntry("event_type", "EmployeeCreatedEvent")
                .containsEntry("previous_status", null)
                .containsEntry("new_status", "ACTIVE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox WHERE aggregate_id = ? AND published_at IS NOT NULL",
                Integer.class, employee.id())).isEqualTo(1);

        // consumidor de log: campos estruturados no JSON (ECS), sem dados pessoais
        await().atMost(TIMEOUT).until(() -> output.getOut().contains("\"employeeId\":\"" + employee.id() + "\""));
        assertThat(output.getOut()).contains("\"eventType\":\"EmployeeCreatedEvent\"")
                .doesNotContain(employee.email()).doesNotContain(employee.name());
    }

    @Test
    void inactivationIsRecordedOnce() {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);
        InactivateEmployeeUseCase inactivate = context.getBean(InactivateEmployeeUseCase.class);

        inactivate.execute(employee.id());
        inactivate.execute(employee.id());

        // spec, critério de aceite 3: a segunda inativação não gera evento
        assertThat(statusChangedInOutbox(employee.id())).isEqualTo(1);
        // spec, critério de aceite 2
        await().atMost(TIMEOUT).until(() -> historyRows(employee.id()) == 2);
        Map<String, Object> row = jdbc.queryForMap("SELECT previous_status, new_status FROM employee_events"
                + " WHERE employee_id = ? AND event_type = 'EmployeeStatusChangedEvent'", employee.id());
        assertThat(row).containsEntry("previous_status", "ACTIVE").containsEntry("new_status", "INACTIVE");
    }

    @Test
    void concurrentInactivationsGenerateOneEvent() throws Exception {
        EmployeeResult employee = EmployeeFixture.createEmployee(context);

        Concurrently.run(8, () -> context.getBean(InactivateEmployeeUseCase.class).execute(employee.id()));

        // ADR 0015: a trava na leitura serializa os pedidos
        assertThat(statusChangedInOutbox(employee.id())).isEqualTo(1);
    }

    @Test
    void sameEventDeliveredTwiceIsRecordedOnce() {
        UUID employeeId = UUID.randomUUID();
        String duplicate = payload(employeeId);
        String sentinel = payload(employeeId);

        kafka.send(KafkaTopics.EMPLOYEE, employeeId.toString(), duplicate);
        kafka.send(KafkaTopics.EMPLOYEE, employeeId.toString(), duplicate);
        // mesma chave, mesma partição: quando o sentinela estiver gravado, as duas cópias já passaram
        kafka.send(KafkaTopics.EMPLOYEE, employeeId.toString(), sentinel);

        // spec, critério de aceite 7
        await().atMost(TIMEOUT).until(() -> historyRows(employeeId) == 2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM employee_events WHERE event_id = ?", Integer.class,
                codec.read(duplicate).eventId())).isEqualTo(1);
    }

    private String payload(UUID employeeId) {
        return codec.write(new EmployeeCreatedEvent(UUID.randomUUID(), Instant.now(), employeeId, UUID.randomUUID(),
                UUID.randomUUID(), EmployeeStatus.ACTIVE));
    }

    private int statusChangedInOutbox(UUID employeeId) {
        return jdbc.queryForObject("SELECT count(*) FROM outbox WHERE aggregate_id = ?"
                + " AND event_type = 'EmployeeStatusChangedEvent'", Integer.class, employeeId);
    }

    private int historyRows(UUID employeeId) {
        return jdbc.queryForObject("SELECT count(*) FROM employee_events WHERE employee_id = ?", Integer.class,
                employeeId);
    }
}
