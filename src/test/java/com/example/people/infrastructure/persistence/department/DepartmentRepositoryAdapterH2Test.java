package com.example.people.infrastructure.persistence.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.StandaloneTest;
import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.shared.AlreadyExistsException;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** O H2 escreve o nome da constraint de outro jeito; a tradução em 409 precisa valer igual. */
@StandaloneTest
class DepartmentRepositoryAdapterH2Test {

    private static final Clock CLOCK = Clock.systemUTC();

    @Autowired
    private DepartmentRepository repository;

    @Test
    void nameConstraintBecomesNameTaken() {
        String name = "H2 " + UUID.randomUUID();
        repository.save(newDepartment(name, uniqueCode()));

        assertThatThrownBy(() -> repository.save(newDepartment(name.toUpperCase(), uniqueCode())))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_NAME_TAKEN"));
    }

    @Test
    void costCenterConstraintBecomesCostCenterTaken() {
        String code = uniqueCode();
        repository.save(newDepartment("H2 " + UUID.randomUUID(), code));

        assertThatThrownBy(() -> repository.save(newDepartment("H2 " + UUID.randomUUID(), code.toLowerCase())))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("DEPARTMENT_COST_CENTER_TAKEN"));
    }

    private static Department newDepartment(String name, String code) {
        return Department.create(new DepartmentName(name), new CostCenterCode(code), CLOCK);
    }

    private static String uniqueCode() {
        return "H2" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
