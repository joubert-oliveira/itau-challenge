package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.NotFoundException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetEmployeeUseCaseTest {

    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final GetEmployeeUseCase useCase = new GetEmployeeUseCase(repository);

    @Test
    void returnsEmployeeInAnyStatus() {
        UUID id = UUID.randomUUID();
        Employee inactive = Employee.restore(id, new EmployeeName("Ana Teste"), new Email("ana.teste@example.com"),
                UUID.randomUUID(), UUID.randomUUID(), EmployeeStatus.INACTIVE, Instant.parse("2026-12-10T12:00:00Z"));
        when(repository.findById(id)).thenReturn(Optional.of(inactive));

        EmployeeResult result = useCase.execute(id);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.status()).isEqualTo("INACTIVE");
    }

    @Test
    void missingEmployeeIsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOfSatisfying(NotFoundException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_NOT_FOUND"));
    }
}
