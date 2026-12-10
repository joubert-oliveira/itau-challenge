package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.people.application.shared.PageResult;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListEmployeesUseCaseTest {

    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final ListEmployeesUseCase useCase = new ListEmployeesUseCase(repository);

    @Test
    void listsAllStatusesWithDefaultPage() {
        Employee employee = EmployeeFixtures.employee(UUID.randomUUID());
        when(repository.find(null, null, new PageRequest(0, 20)))
                .thenReturn(new Page<>(List.of(employee), 0, 20, 21));

        PageResult<EmployeeResult> result = useCase.execute(new ListEmployeesQuery(null, null, null));

        assertThat(result.content()).extracting(EmployeeResult::id).containsExactly(employee.id());
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(21);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void filtersByStatusIgnoringCase() {
        when(repository.find(isNull(), eq(EmployeeStatus.INACTIVE), any()))
                .thenReturn(new Page<>(List.of(), 1, 5, 0));

        PageResult<EmployeeResult> result = useCase.execute(new ListEmployeesQuery("inactive", 1, 5));

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(5);
    }

    @Test
    void invalidStatusIsInvalidField() {
        assertThatThrownBy(() -> useCase.execute(new ListEmployeesQuery("DELETED", null, null)))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("status"));
        verifyNoInteractions(repository);
    }

    @Test
    void sizeOverLimitIsInvalidField() {
        assertThatThrownBy(() -> useCase.execute(new ListEmployeesQuery(null, 0, 101)))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("size"));
        verifyNoInteractions(repository);
    }
}
