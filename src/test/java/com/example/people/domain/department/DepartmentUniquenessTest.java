package com.example.people.domain.department;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.shared.AlreadyExistsException;
import org.junit.jupiter.api.Test;

class DepartmentUniquenessTest {

    private final DepartmentRepository repository = mock(DepartmentRepository.class);
    private final DepartmentUniqueness uniqueness = new DepartmentUniqueness(repository);

    private final DepartmentName name = new DepartmentName("RH");
    private final CostCenterCode costCenterCode = new CostCenterCode("CC1001");

    @Test
    void passesWhenNameAndCostCenterAreFree() {
        assertThatCode(() -> uniqueness.ensureUnique(name, costCenterCode)).doesNotThrowAnyException();
    }

    @Test
    void rejectsTakenName() {
        when(repository.existsByName(name)).thenReturn(true);

        assertThatThrownBy(() -> uniqueness.ensureUnique(name, costCenterCode))
                .isInstanceOf(AlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("code", "DEPARTMENT_NAME_TAKEN");
    }

    @Test
    void rejectsTakenCostCenter() {
        when(repository.existsByCostCenterCode(any())).thenReturn(true);

        assertThatThrownBy(() -> uniqueness.ensureUnique(name, costCenterCode))
                .isInstanceOf(AlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("code", "DEPARTMENT_COST_CENTER_TAKEN");
    }
}
