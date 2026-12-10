package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmployeeStatusChangedEventTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final Employee active = Employee.create(new EmployeeName("Ana Teste"),
            new Email("ana.teste@example.com"), UUID.randomUUID(), UUID.randomUUID(), CLOCK);

    @Test
    void carriesPreviousAndNewStatus() {
        Employee inactive = active.inactivate().orElseThrow();

        EmployeeStatusChangedEvent event = EmployeeStatusChangedEvent.of(active, inactive, CLOCK);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.type()).isEqualTo("EmployeeStatusChangedEvent");
        assertThat(event.aggregateId()).isEqualTo(active.id());
        assertThat(event.employeeId()).isEqualTo(active.id());
        assertThat(event.previousStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(event.newStatus()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(event.occurredAt()).isEqualTo(NOW);
        assertThat(event.toString()).doesNotContain("Ana", "ana.teste");
    }

    @Test
    void rejectsUnchangedStatus() {
        // regra 3: sem mudança, sem evento
        assertThatIllegalArgumentException().isThrownBy(() -> new EmployeeStatusChangedEvent(UUID.randomUUID(), NOW,
                active.id(), EmployeeStatus.INACTIVE, EmployeeStatus.INACTIVE));
    }

    @Test
    void rejectsMissingParts() {
        assertThatNullPointerException().isThrownBy(() -> new EmployeeStatusChangedEvent(UUID.randomUUID(), NOW,
                active.id(), null, EmployeeStatus.INACTIVE));
    }
}
