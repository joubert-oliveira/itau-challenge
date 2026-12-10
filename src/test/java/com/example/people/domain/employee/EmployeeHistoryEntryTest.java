package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmployeeHistoryEntryTest {

    private static final Instant OCCURRED = Instant.parse("2026-12-10T12:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-10T12:00:05Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void recordGeneratesIdAndUsesClock() {
        UUID eventId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        EmployeeHistoryEntry entry = EmployeeHistoryEntry.record(eventId, employeeId, "EmployeeCreatedEvent", null,
                EmployeeStatus.ACTIVE, OCCURRED, CLOCK);

        assertThat(entry.id()).isNotNull().isNotEqualTo(eventId);
        assertThat(entry.eventId()).isEqualTo(eventId);
        assertThat(entry.employeeId()).isEqualTo(employeeId);
        assertThat(entry.eventType()).isEqualTo("EmployeeCreatedEvent");
        assertThat(entry.previousStatus()).isNull();
        assertThat(entry.newStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(entry.occurredAt()).isEqualTo(OCCURRED);
        assertThat(entry.recordedAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsMissingNewStatus() {
        assertThatNullPointerException().isThrownBy(() -> EmployeeHistoryEntry.record(UUID.randomUUID(),
                UUID.randomUUID(), "EmployeeCreatedEvent", null, null, OCCURRED, CLOCK));
    }
}
