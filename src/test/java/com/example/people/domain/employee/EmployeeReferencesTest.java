package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.shared.UnprocessableReferenceException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmployeeReferencesTest {

    private static final UUID DEPARTMENT_ID = UUID.randomUUID();
    private static final UUID POSITION_ID = UUID.randomUUID();

    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final PositionRepository positions = mock(PositionRepository.class);
    private final EmployeeReferences references = new EmployeeReferences(departments, positions);

    @BeforeEach
    void bothExist() {
        when(departments.existsById(DEPARTMENT_ID)).thenReturn(true);
        when(positions.existsById(POSITION_ID)).thenReturn(true);
    }

    @Test
    void passesWhenBothExist() {
        assertThatCode(() -> references.ensureExist(DEPARTMENT_ID, POSITION_ID)).doesNotThrowAnyException();
    }

    @Test
    void rejectsUnknownDepartment() {
        when(departments.existsById(DEPARTMENT_ID)).thenReturn(false);

        assertThatThrownBy(() -> references.ensureExist(DEPARTMENT_ID, POSITION_ID))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class, e -> {
                    assertThat(e.code()).isEqualTo("EMPLOYEE_DEPARTMENT_NOT_FOUND");
                    assertThat(e.field()).isEqualTo("departmentId");
                });
    }

    @Test
    void rejectsUnknownPosition() {
        when(positions.existsById(POSITION_ID)).thenReturn(false);

        assertThatThrownBy(() -> references.ensureExist(DEPARTMENT_ID, POSITION_ID))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class, e -> {
                    assertThat(e.code()).isEqualTo("EMPLOYEE_POSITION_NOT_FOUND");
                    assertThat(e.field()).isEqualTo("positionId");
                });
    }
}
