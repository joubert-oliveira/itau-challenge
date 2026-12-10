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

import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeErrors;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.DomainEvent;
import com.example.people.domain.shared.EventOutbox;
import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.UnprocessableReferenceException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateEmployeeUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final UUID DEPARTMENT_ID = UUID.randomUUID();
    private static final UUID POSITION_ID = UUID.randomUUID();

    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final PositionRepository positions = mock(PositionRepository.class);
    private final EventOutbox outbox = mock(EventOutbox.class);
    private final CreateEmployeeUseCase useCase = new CreateEmployeeUseCase(repository, departments, positions,
            outbox, Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void referencesExist() {
        when(departments.existsById(DEPARTMENT_ID)).thenReturn(true);
        when(positions.existsById(POSITION_ID)).thenReturn(true);
    }

    @Test
    void createsActiveEmployeeWithNormalizedFields() {
        EmployeeResult result = useCase.execute(
                new CreateEmployeeCommand("  Ana Teste ", " Ana.Teste@Example.com ", DEPARTMENT_ID, POSITION_ID));

        ArgumentCaptor<Employee> saved = ArgumentCaptor.forClass(Employee.class);
        verify(repository).save(saved.capture());
        assertThat(result.id()).isEqualTo(saved.getValue().id());
        assertThat(result.name()).isEqualTo("Ana Teste");
        assertThat(result.email()).isEqualTo("ana.teste@example.com");
        assertThat(result.departmentId()).isEqualTo(DEPARTMENT_ID);
        assertThat(result.positionId()).isEqualTo(POSITION_ID);
        assertThat(result.status()).isEqualTo("ACTIVE");
        assertThat(result.createdAt()).isEqualTo(NOW);
    }

    @Test
    void appendsCreatedEventWithIdsOnly() {
        EmployeeResult result = useCase.execute(command());

        ArgumentCaptor<DomainEvent> appended = ArgumentCaptor.forClass(DomainEvent.class);
        verify(outbox).append(appended.capture());
        assertThat(appended.getValue()).isInstanceOfSatisfying(EmployeeCreatedEvent.class, event -> {
            assertThat(event.eventId()).isNotNull();
            assertThat(event.employeeId()).isEqualTo(result.id());
            assertThat(event.departmentId()).isEqualTo(DEPARTMENT_ID);
            assertThat(event.positionId()).isEqualTo(POSITION_ID);
            assertThat(event.status()).isEqualTo(EmployeeStatus.ACTIVE);
            assertThat(event.occurredAt()).isEqualTo(NOW);
        });
    }

    @Test
    void doesNotAppendEventWhenSaveFails() {
        doThrow(EmployeeErrors.emailTaken()).when(repository).save(any());

        assertThatThrownBy(() -> useCase.execute(command())).isInstanceOf(AlreadyExistsException.class);
        verifyNoInteractions(outbox);
    }

    @Test
    void doesNotSaveWhenEmailIsTaken() {
        when(repository.existsByEmail(any())).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(command()))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_EMAIL_TAKEN"));
        verify(repository, never()).save(any());
    }

    @Test
    void doesNotSaveWithUnknownDepartment() {
        when(departments.existsById(DEPARTMENT_ID)).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(command()))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class,
                        e -> assertThat(e.field()).isEqualTo("departmentId"));
        verify(repository, never()).save(any());
    }

    @Test
    void doesNotSaveWithUnknownPosition() {
        when(positions.existsById(POSITION_ID)).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(command()))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class,
                        e -> assertThat(e.field()).isEqualTo("positionId"));
        verify(repository, never()).save(any());
    }

    @Test
    void missingIdIsInvalidFieldBeforeAnyLookup() {
        assertThatThrownBy(() -> useCase.execute(
                new CreateEmployeeCommand("Ana Teste", "ana.teste@example.com", null, POSITION_ID)))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("departmentId"));
        assertThatThrownBy(() -> useCase.execute(
                new CreateEmployeeCommand("Ana Teste", "ana.teste@example.com", DEPARTMENT_ID, null)))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("positionId"));
        verifyNoInteractions(repository);
    }

    @Test
    void doesNotSaveInvalidEmail() {
        assertThatThrownBy(() -> useCase.execute(
                new CreateEmployeeCommand("Ana Teste", "ana", DEPARTMENT_ID, POSITION_ID)))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("email"));
        verifyNoInteractions(repository);
    }

    @Test
    void propagatesConstraintViolationFromRepository() {
        // corrida: a verificação passou, mas outra requisição gravou antes (ADR 0007)
        doThrow(EmployeeErrors.emailTaken()).when(repository).save(any());

        assertThatThrownBy(() -> useCase.execute(command())).isInstanceOf(AlreadyExistsException.class);
    }

    @Test
    void commandToStringHidesPersonalData() {
        assertThat(command().toString()).doesNotContain("Ana", "ana.teste");
    }

    private static CreateEmployeeCommand command() {
        return new CreateEmployeeCommand("Ana Teste", "ana.teste@example.com", DEPARTMENT_ID, POSITION_ID);
    }
}
