package com.example.people.application.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.shared.NotFoundException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetDepartmentUseCaseTest {

    private final DepartmentRepository repository = mock(DepartmentRepository.class);
    private final GetDepartmentUseCase useCase = new GetDepartmentUseCase(repository);

    @Test
    void returnsExistingDepartment() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-10T12:00:00Z");
        when(repository.findById(id)).thenReturn(Optional.of(
                Department.restore(id, new DepartmentName("RH"), new CostCenterCode("CC1001"), createdAt)));

        assertThat(useCase.execute(id))
                .isEqualTo(new DepartmentResult(id, "RH", "CC1001", createdAt));
    }

    @Test
    void failsWhenDepartmentDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOfSatisfying(NotFoundException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_NOT_FOUND"));
    }
}
