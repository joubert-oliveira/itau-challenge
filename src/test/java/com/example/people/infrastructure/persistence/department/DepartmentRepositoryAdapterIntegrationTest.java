package com.example.people.infrastructure.persistence.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.IntegrationTest;
import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.shared.AlreadyExistsException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Adapter contra o PostgreSQL real: mapeamento, busca sem diferenciar
 * maiúsculas e tradução das constraints em 409 (ADR 0007 e 0009).
 */
@IntegrationTest
class DepartmentRepositoryAdapterIntegrationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC);

    @Autowired
    private DepartmentRepository repository;

    @Test
    void savesAndFindsById() {
        Department department = newDepartment(uniqueName(), uniqueCode());

        repository.save(department);

        assertThat(repository.findById(department.id())).hasValueSatisfying(found -> {
            assertThat(found.name()).isEqualTo(department.name());
            assertThat(found.costCenterCode()).isEqualTo(department.costCenterCode());
            assertThat(found.createdAt()).isEqualTo(department.createdAt());
        });
    }

    @Test
    void findsNothingForUnknownId() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void existsByNameIgnoresCase() {
        String name = uniqueName();
        repository.save(newDepartment(name, uniqueCode()));

        assertThat(repository.existsByName(new DepartmentName(name.toUpperCase()))).isTrue();
        assertThat(repository.existsByName(new DepartmentName(uniqueName()))).isFalse();
    }

    @Test
    void existsByCostCenterCode() {
        String code = uniqueCode();
        repository.save(newDepartment(uniqueName(), code));

        assertThat(repository.existsByCostCenterCode(new CostCenterCode(code.toLowerCase()))).isTrue();
    }

    @Test
    void nameConstraintBecomesNameTaken() {
        String name = uniqueName();
        repository.save(newDepartment(name, uniqueCode()));

        // simula a corrida: grava direto, sem passar pela verificação do domínio
        Department sameNameOtherCase = newDepartment(name.toUpperCase(), uniqueCode());

        assertThatThrownBy(() -> repository.save(sameNameOtherCase))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_NAME_TAKEN"));
    }

    @Test
    void costCenterConstraintBecomesCostCenterTaken() {
        String code = uniqueCode();
        repository.save(newDepartment(uniqueName(), code));

        assertThatThrownBy(() -> repository.save(newDepartment(uniqueName(), code)))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_COST_CENTER_TAKEN"));
    }

    private static Department newDepartment(String name, String code) {
        return Department.create(new DepartmentName(name), new CostCenterCode(code), CLOCK);
    }

    private static String uniqueName() {
        return "Dept " + UUID.randomUUID();
    }

    private static String uniqueCode() {
        return "CC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
