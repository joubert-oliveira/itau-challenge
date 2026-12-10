package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.domain.employee.EmployeeHistoryEntry;
import com.example.people.domain.employee.EmployeeHistoryRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RecordEmployeeHistoryUseCaseTest {

    private static final Instant OCCURRED = Instant.parse("2026-12-10T12:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-10T12:00:01Z");

    private final EmployeeHistoryRepository history = mock(EmployeeHistoryRepository.class);
    private final RecordEmployeeHistoryUseCase useCase =
            new RecordEmployeeHistoryUseCase(history, Clock.fixed(NOW, ZoneOffset.UTC));

    private final EmployeeEventMessage created = new EmployeeEventMessage(UUID.randomUUID(),
            "EmployeeCreatedEvent", OCCURRED, UUID.randomUUID(), null, "ACTIVE");

    @Test
    void recordsCreatedEventWithoutPreviousStatus() {
        when(history.addIfAbsent(any())).thenReturn(true);

        useCase.execute(created);

        ArgumentCaptor<EmployeeHistoryEntry> added = ArgumentCaptor.forClass(EmployeeHistoryEntry.class);
        verify(history).addIfAbsent(added.capture());
        EmployeeHistoryEntry entry = added.getValue();
        assertThat(entry.eventId()).isEqualTo(created.eventId());
        assertThat(entry.employeeId()).isEqualTo(created.employeeId());
        assertThat(entry.eventType()).isEqualTo("EmployeeCreatedEvent");
        assertThat(entry.previousStatus()).isNull();
        assertThat(entry.newStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(entry.occurredAt()).isEqualTo(OCCURRED);
        assertThat(entry.recordedAt()).isEqualTo(NOW);
    }

    @Test
    void recordsPreviousStatusWhenPresent() {
        EmployeeEventMessage changed = new EmployeeEventMessage(UUID.randomUUID(), "EmployeeStatusChangedEvent",
                OCCURRED, UUID.randomUUID(), "active", "INACTIVE");

        useCase.execute(changed);

        ArgumentCaptor<EmployeeHistoryEntry> added = ArgumentCaptor.forClass(EmployeeHistoryEntry.class);
        verify(history).addIfAbsent(added.capture());
        assertThat(added.getValue().previousStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(added.getValue().newStatus()).isEqualTo(EmployeeStatus.INACTIVE);
    }

    @Test
    void ignoresEventAlreadyRecorded() {
        when(history.existsByEventId(created.eventId())).thenReturn(true);

        useCase.execute(created);

        verify(history, never()).addIfAbsent(any());
    }

    @Test
    void duplicateCaughtByConstraintIsIgnored() {
        // duas entregas ao mesmo tempo: a consulta não viu, a constraint barrou
        when(history.addIfAbsent(any())).thenReturn(false);

        useCase.execute(created);

        verify(history).addIfAbsent(any());
    }

    @Test
    void invalidStatusIsRejected() {
        EmployeeEventMessage invalid = new EmployeeEventMessage(UUID.randomUUID(), "EmployeeCreatedEvent",
                OCCURRED, UUID.randomUUID(), null, "DELETED");

        assertThatThrownBy(() -> useCase.execute(invalid)).isInstanceOf(InvalidFieldException.class);
        verify(history, never()).addIfAbsent(any());
    }
}
