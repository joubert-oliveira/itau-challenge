package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.people.application.shared.PageResult;
import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SearchEmployeesUseCaseTest {

    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final SearchEmployeesUseCase useCase = new SearchEmployeesUseCase(employees, departments);

    private final Department rh = Department.restore(UUID.randomUUID(), new DepartmentName("RH"),
            new CostCenterCode("CC001"), Instant.parse("2026-12-10T12:00:00Z"));

    @Test
    void findsEmployeesOfTheNamedDepartment() {
        Employee employee = EmployeeFixtures.employee(rh.id());
        when(departments.findByName(new DepartmentName("rh"))).thenReturn(Optional.of(rh));
        when(employees.find(rh.id(), null, new PageRequest(0, 20)))
                .thenReturn(new Page<>(List.of(employee), 0, 20, 1));

        PageResult<EmployeeResult> result = useCase.execute(new SearchEmployeesQuery("  rh ", null, null, null));

        assertThat(result.content()).extracting(EmployeeResult::id).containsExactly(employee.id());
    }

    @Test
    void passesStatusFilter() {
        when(departments.findByName(new DepartmentName("RH"))).thenReturn(Optional.of(rh));
        when(employees.find(rh.id(), EmployeeStatus.ACTIVE, new PageRequest(2, 10)))
                .thenReturn(new Page<>(List.of(), 2, 10, 0));

        PageResult<EmployeeResult> result = useCase.execute(new SearchEmployeesQuery("RH", "active", 2, 10));

        assertThat(result.page()).isEqualTo(2);
    }

    @Test
    void unknownDepartmentReturnsEmptyPage() {
        when(departments.findByName(new DepartmentName("Nada"))).thenReturn(Optional.empty());

        PageResult<EmployeeResult> result = useCase.execute(new SearchEmployeesQuery("Nada", null, 1, 5));

        assertThat(result.content()).isEmpty();
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(5);
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
        verifyNoInteractions(employees);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void blankDepartmentIsInvalidField(String blank) {
        assertThatThrownBy(() -> useCase.execute(new SearchEmployeesQuery(blank, null, null, null)))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("department"));
        verifyNoInteractions(departments, employees);
    }

    @Test
    void invalidPageIsInvalidField() {
        assertThatThrownBy(() -> useCase.execute(new SearchEmployeesQuery("RH", null, -1, null)))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("page"));
        verifyNoInteractions(departments, employees);
    }
}
