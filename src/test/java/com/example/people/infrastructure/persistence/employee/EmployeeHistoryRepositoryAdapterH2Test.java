package com.example.people.infrastructure.persistence.employee;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.StandaloneTest;
import com.example.people.domain.employee.EmployeeHistoryEntry;
import com.example.people.domain.employee.EmployeeHistoryRepository;
import com.example.people.domain.employee.EmployeeStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** O H2 escreve o nome da constraint de outro jeito; o evento repetido precisa ser reconhecido igual. */
@StandaloneTest
class EmployeeHistoryRepositoryAdapterH2Test {

    @Autowired
    private EmployeeHistoryRepository history;

    @Test
    void sameEventIdIsAddedOnce() {
        UUID eventId = UUID.randomUUID();

        assertThat(history.addIfAbsent(entry(eventId))).isTrue();
        assertThat(history.addIfAbsent(entry(eventId))).isFalse();
        assertThat(history.existsByEventId(eventId)).isTrue();
    }

    private static EmployeeHistoryEntry entry(UUID eventId) {
        return EmployeeHistoryEntry.record(eventId, UUID.randomUUID(), "EmployeeCreatedEvent", null,
                EmployeeStatus.ACTIVE, Instant.now(), Clock.systemUTC());
    }
}
