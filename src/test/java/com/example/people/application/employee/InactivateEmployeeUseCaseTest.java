package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.employee.EmployeeStatusChangedEvent;
import com.example.people.domain.shared.DomainEvent;
import com.example.people.domain.shared.EventOutbox;
import com.example.people.domain.shared.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class InactivateEmployeeUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final EventOutbox outbox = mock(EventOutbox.class);
    private final InactivateEmployeeUseCase useCase =
            new InactivateEmployeeUseCase(repository, outbox, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void inactivatesActiveEmployeeAndAppendsEvent() {
        Employee active = employee(EmployeeStatus.ACTIVE);
        when(repository.findByIdForUpdate(active.id())).thenReturn(Optional.of(active));

        useCase.execute(active.id());

        ArgumentCaptor<Employee> updated = ArgumentCaptor.forClass(Employee.class);
        verify(repository).update(updated.capture());
        assertThat(updated.getValue().status()).isEqualTo(EmployeeStatus.INACTIVE);
        ArgumentCaptor<DomainEvent> appended = ArgumentCaptor.forClass(DomainEvent.class);
        verify(outbox).append(appended.capture());
        assertThat(appended.getValue()).isInstanceOfSatisfying(EmployeeStatusChangedEvent.class, event -> {
            assertThat(event.employeeId()).isEqualTo(active.id());
            assertThat(event.previousStatus()).isEqualTo(EmployeeStatus.ACTIVE);
            assertThat(event.newStatus()).isEqualTo(EmployeeStatus.INACTIVE);
            assertThat(event.occurredAt()).isEqualTo(NOW);
        });
    }

    @Test
    void alreadyInactiveChangesNothingAndHasNoEvent() {
        Employee inactive = employee(EmployeeStatus.INACTIVE);
        when(repository.findByIdForUpdate(inactive.id())).thenReturn(Optional.of(inactive));

        useCase.execute(inactive.id());

        verify(repository, never()).update(any());
        verifyNoInteractions(outbox);
    }

    @Test
    void missingEmployeeIsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOfSatisfying(NotFoundException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_NOT_FOUND"));
        verifyNoInteractions(outbox);
    }

    @Test
    void doesNotAppendEventWhenUpdateFails() {
        Employee active = employee(EmployeeStatus.ACTIVE);
        when(repository.findByIdForUpdate(active.id())).thenReturn(Optional.of(active));
        doThrow(new IllegalStateException("db down")).when(repository).update(any());

        assertThatThrownBy(() -> useCase.execute(active.id())).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(outbox);
    }

    private static Employee employee(EmployeeStatus status) {
        return Employee.restore(UUID.randomUUID(), new EmployeeName("Ana Teste"), new Email("ana.teste@example.com"),
                UUID.randomUUID(), UUID.randomUUID(), status, NOW);
    }
}
