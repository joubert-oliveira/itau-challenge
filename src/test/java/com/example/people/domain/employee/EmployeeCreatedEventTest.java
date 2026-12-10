package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmployeeCreatedEventTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final Employee employee = Employee.create(new EmployeeName("Ana Teste"),
            new Email("ana.teste@example.com"), UUID.randomUUID(), UUID.randomUUID(), CLOCK);

    @Test
    void carriesOnlyIdsStatusAndDate() {
        EmployeeCreatedEvent event = EmployeeCreatedEvent.of(employee, CLOCK);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.type()).isEqualTo("EmployeeCreatedEvent");
        assertThat(event.aggregateId()).isEqualTo(employee.id());
        assertThat(event.employeeId()).isEqualTo(employee.id());
        assertThat(event.departmentId()).isEqualTo(employee.departmentId());
        assertThat(event.positionId()).isEqualTo(employee.positionId());
        assertThat(event.status()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(event.occurredAt()).isEqualTo(NOW);
        assertThat(event.toString()).doesNotContain("Ana", "ana.teste");
    }

    @Test
    void eachEventHasItsOwnId() {
        assertThat(EmployeeCreatedEvent.of(employee, CLOCK).eventId())
                .isNotEqualTo(EmployeeCreatedEvent.of(employee, CLOCK).eventId());
    }

    @Test
    void rejectsMissingParts() {
        assertThatNullPointerException().isThrownBy(() -> new EmployeeCreatedEvent(null, NOW, employee.id(),
                employee.departmentId(), employee.positionId(), EmployeeStatus.ACTIVE));
    }
}
