package com.example.people.infrastructure.persistence.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.IntegrationTest;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/**
 * Ordem de leitura do outbox (spec, seção 3). Publicador desligado, com
 * contexto e banco próprios, para nada ser publicado durante o teste.
 */
@IntegrationTest
@TestPropertySource(properties = "people.outbox.relay.enabled=false")
class OutboxRepositoryAdapterIntegrationTest {

    @Autowired
    private OutboxRepositoryAdapter outbox;

    @Test
    void pendingComesByOccurredAtThenIdAndLeavesWhenPublished() {
        Instant earlier = Instant.parse("2026-12-10T12:00:00Z");
        EmployeeCreatedEvent later = event(earlier.plusSeconds(1));
        EmployeeCreatedEvent tieA = event(earlier);
        EmployeeCreatedEvent tieB = event(earlier);
        outbox.append(later);
        outbox.append(tieA);
        outbox.append(tieB);
        // o banco compara UUID byte a byte, sem sinal: igual ao texto
        List<UUID> ties = Stream.of(tieA.eventId(), tieB.eventId())
                .sorted(Comparator.comparing(UUID::toString)).toList();

        assertThat(outbox.pending(100)).extracting(OutboxMessage::eventId)
                .containsExactly(ties.get(0), ties.get(1), later.eventId());

        // os dois numa escrita só (ADR 0020)
        outbox.markPublished(ties, Instant.now());

        assertThat(outbox.pending(100)).extracting(OutboxMessage::eventId)
                .containsExactly(later.eventId());
        assertThat(outbox.pending(1)).hasSize(1);
    }

    private static EmployeeCreatedEvent event(Instant occurredAt) {
        return new EmployeeCreatedEvent(UUID.randomUUID(), occurredAt, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), EmployeeStatus.ACTIVE);
    }
}
