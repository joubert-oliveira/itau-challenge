package com.example.people.domain.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DepartmentTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void createGeneratesIdAndUsesClock() {
        Department department = Department.create(new DepartmentName("RH"), new CostCenterCode("CC1001"), CLOCK);

        assertThat(department.id()).isNotNull();
        assertThat(department.name().value()).isEqualTo("RH");
        assertThat(department.costCenterCode().value()).isEqualTo("CC1001");
        assertThat(department.createdAt()).isEqualTo(NOW);
    }

    @Test
    void eachCreatedDepartmentHasItsOwnId() {
        Department first = Department.create(new DepartmentName("RH"), new CostCenterCode("CC1001"), CLOCK);
        Department second = Department.create(new DepartmentName("TI"), new CostCenterCode("CC2002"), CLOCK);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void restoreKeepsGivenValues() {
        UUID id = UUID.randomUUID();

        Department department = Department.restore(id, new DepartmentName("RH"), new CostCenterCode("CC1001"), NOW);

        assertThat(department.id()).isEqualTo(id);
        assertThat(department.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsMissingParts() {
        assertThatNullPointerException()
                .isThrownBy(() -> Department.create(null, new CostCenterCode("CC1001"), CLOCK));
        assertThatNullPointerException()
                .isThrownBy(() -> Department.restore(null, new DepartmentName("RH"), new CostCenterCode("CC1"), NOW));
    }
}
