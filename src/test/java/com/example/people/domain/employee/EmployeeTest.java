package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmployeeTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final UUID DEPARTMENT_ID = UUID.randomUUID();
    private static final UUID POSITION_ID = UUID.randomUUID();

    private final EmployeeName name = new EmployeeName("Ana Teste");
    private final Email email = new Email("ana.teste@example.com");

    @Test
    void createIsActiveWithGeneratedIdAndClock() {
        Employee employee = Employee.create(name, email, DEPARTMENT_ID, POSITION_ID, CLOCK);

        assertThat(employee.id()).isNotNull();
        assertThat(employee.name()).isEqualTo(name);
        assertThat(employee.email()).isEqualTo(email);
        assertThat(employee.departmentId()).isEqualTo(DEPARTMENT_ID);
        assertThat(employee.positionId()).isEqualTo(POSITION_ID);
        assertThat(employee.status()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(employee.createdAt()).isEqualTo(NOW);
    }

    @Test
    void eachCreatedEmployeeHasItsOwnId() {
        Employee first = Employee.create(name, email, DEPARTMENT_ID, POSITION_ID, CLOCK);
        Employee second = Employee.create(name, email, DEPARTMENT_ID, POSITION_ID, CLOCK);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void restoreKeepsGivenValues() {
        UUID id = UUID.randomUUID();

        Employee employee = Employee.restore(id, name, email, DEPARTMENT_ID, POSITION_ID,
                EmployeeStatus.INACTIVE, NOW);

        assertThat(employee.id()).isEqualTo(id);
        assertThat(employee.status()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(employee.createdAt()).isEqualTo(NOW);
    }

    @Test
    void inactivateTurnsActiveIntoInactiveKeepingTheRest() {
        Employee active = Employee.create(name, email, DEPARTMENT_ID, POSITION_ID, CLOCK);

        assertThat(active.inactivate()).hasValueSatisfying(inactive -> {
            assertThat(inactive.status()).isEqualTo(EmployeeStatus.INACTIVE);
            assertThat(inactive.id()).isEqualTo(active.id());
            assertThat(inactive.name()).isEqualTo(name);
            assertThat(inactive.email()).isEqualTo(email);
            assertThat(inactive.departmentId()).isEqualTo(DEPARTMENT_ID);
            assertThat(inactive.positionId()).isEqualTo(POSITION_ID);
            assertThat(inactive.createdAt()).isEqualTo(NOW);
        });
        assertThat(active.status()).isEqualTo(EmployeeStatus.ACTIVE);
    }

    @Test
    void inactivatingInactiveChangesNothing() {
        Employee inactive = Employee.restore(UUID.randomUUID(), name, email, DEPARTMENT_ID, POSITION_ID,
                EmployeeStatus.INACTIVE, NOW);

        assertThat(inactive.inactivate()).isEmpty();
    }

    @Test
    void rejectsMissingParts() {
        assertThatNullPointerException()
                .isThrownBy(() -> Employee.create(name, email, null, POSITION_ID, CLOCK));
        assertThatNullPointerException()
                .isThrownBy(() -> Employee.create(name, email, DEPARTMENT_ID, null, CLOCK));
        assertThatNullPointerException()
                .isThrownBy(() -> Employee.restore(UUID.randomUUID(), name, email, DEPARTMENT_ID, POSITION_ID,
                        null, NOW));
    }
}
