package com.example.people.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.people.IntegrationTest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Publicação do outbox com PostgreSQL e Kafka reais (ADR 0020): vazão com
 * fila e falha no meio do lote.
 *
 * <p>Contexto e containers próprios. Os consumidores ficam desligados, para
 * medir só a publicação e não gravar histórico de colaboradores que não
 * existem. O produtor recusa mensagens acima de 3.500 bytes: é o jeito de
 * fazer um único evento falhar no meio do lote (a coluna {@code payload}
 * aceita até 4.000 caracteres).
 */
@IntegrationTest
@TestPropertySource(properties = {
    "people.test.context=outbox-relay",
    "spring.kafka.listener.auto-startup=false",
    "spring.kafka.producer.properties.max.request.size=3500"
})
class OutboxRelayIntegrationTest {

    /** Antes da ADR 0020, mil eventos levavam ao menos 10 s (100 por rodada, uma rodada por segundo). */
    private static final Duration THOUSAND_EVENTS_LIMIT = Duration.ofSeconds(5);

    /** Tamanho de um envelope real de EmployeeCreatedEvent. */
    private static final String PAYLOAD = "{\"eventId\":\"" + UUID.randomUUID()
            + "\",\"type\":\"EmployeeCreatedEvent\",\"version\":1,\"occurredAt\":\"2026-12-11T12:00:00Z\","
            + "\"data\":{\"employeeId\":\"" + UUID.randomUUID() + "\",\"departmentId\":\"" + UUID.randomUUID()
            + "\",\"positionId\":\"" + UUID.randomUUID() + "\",\"status\":\"ACTIVE\"}}";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void drainsAThousandPendingEventsInAFewSeconds() {
        String type = "ThroughputTest-" + UUID.randomUUID();
        Instant start = Instant.now();
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            rows.add(row(UUID.randomUUID(), UUID.randomUUID(), type, PAYLOAD, start.plusMillis(i)));
        }
        // uma transação só: o publicador vê os mil de uma vez
        transaction.executeWithoutResult(status -> insert(rows));
        long started = System.nanoTime();

        await().atMost(Duration.ofSeconds(60)).until(() -> pending(type) == 0);

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        assertThat(elapsed).isLessThan(THOUSAND_EVENTS_LIMIT);
    }

    @Test
    void failureInTheMiddleOfTheBatchMarksOnlyWhatCameBefore() {
        String type = "FailureTest-" + UUID.randomUUID();
        Instant start = Instant.now();
        UUID before = UUID.randomUUID();
        UUID poison = UUID.randomUUID();
        UUID after = UUID.randomUUID();
        UUID employee = UUID.randomUUID();
        transaction.executeWithoutResult(status -> insert(List.of(
                row(before, employee, type, PAYLOAD, start),
                row(poison, UUID.randomUUID(), type, "x".repeat(3900), start.plusMillis(1)),
                row(after, employee, type, PAYLOAD, start.plusMillis(2)))));
        try {
            await().atMost(Duration.ofSeconds(30)).until(() -> isPublished(before));
            // o envenenado nunca passa; o que vem depois dele fica pendente (spec, seção 3)
            await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(5))
                    .until(() -> !isPublished(poison) && !isPublished(after));
        } finally {
            jdbc.update("DELETE FROM outbox WHERE id = ?", poison);
        }

        await().atMost(Duration.ofSeconds(30)).until(() -> isPublished(after));
    }

    private void insert(List<Object[]> rows) {
        jdbc.batchUpdate("INSERT INTO outbox (id, aggregate_id, event_type, payload, occurred_at) "
                + "VALUES (?, ?, ?, ?, ?)", rows);
    }

    private static Object[] row(UUID id, UUID aggregateId, String type, String payload, Instant occurredAt) {
        return new Object[] {id, aggregateId, type, payload, Timestamp.from(occurredAt)};
    }

    private int pending(String type) {
        return jdbc.queryForObject("SELECT count(*) FROM outbox WHERE event_type = ? AND published_at IS NULL",
                Integer.class, type);
    }

    private boolean isPublished(UUID id) {
        return jdbc.queryForObject("SELECT published_at IS NOT NULL FROM outbox WHERE id = ?", Boolean.class, id);
    }
}
