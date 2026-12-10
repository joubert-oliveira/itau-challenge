package com.example.people.application.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentErrors;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateDepartmentUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private final DepartmentRepository repository = mock(DepartmentRepository.class);
    private final CreateDepartmentUseCase useCase =
            new CreateDepartmentUseCase(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createsAndSavesNormalizedDepartment() {
        DepartmentResult result = useCase.execute(new CreateDepartmentCommand("  RH ", "cc1001"));

        ArgumentCaptor<Department> saved = ArgumentCaptor.forClass(Department.class);
        verify(repository).save(saved.capture());
        assertThat(result.id()).isEqualTo(saved.getValue().id());
        assertThat(result.name()).isEqualTo("RH");
        assertThat(result.costCenterCode()).isEqualTo("CC1001");
        assertThat(result.createdAt()).isEqualTo(NOW);
    }

    @Test
    void doesNotSaveWhenNameIsTaken() {
        when(repository.existsByName(any())).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(new CreateDepartmentCommand("RH", "CC1001")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage(DepartmentErrors.nameTaken().getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void doesNotSaveInvalidDepartment() {
        assertThatThrownBy(() -> useCase.execute(new CreateDepartmentCommand("RH", null)))
                .isInstanceOf(InvalidFieldException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void propagatesConstraintViolationFromRepository() {
        // corrida: a verificação passou, mas outra requisição gravou antes (ADR 0007)
        doThrow(DepartmentErrors.costCenterTaken()).when(repository).save(any());

        assertThatThrownBy(() -> useCase.execute(new CreateDepartmentCommand("RH", "CC1001")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage(DepartmentErrors.costCenterTaken().getMessage());
    }
}
