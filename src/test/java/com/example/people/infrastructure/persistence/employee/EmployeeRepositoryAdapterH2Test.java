package com.example.people.infrastructure.persistence.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.StandaloneTest;
import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.PageRequest;
import com.example.people.domain.shared.UnprocessableReferenceException;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * O H2 escreve o nome da constraint e ordena texto de outro jeito; a tradução
 * em 409/422 e a ordem por nome precisam valer igual.
 */
@StandaloneTest
class EmployeeRepositoryAdapterH2Test {

    private static final Clock CLOCK = Clock.systemUTC();

    @Autowired
    private EmployeeRepository repository;

    @Autowired
    private DepartmentRepository departments;

    @Autowired
    private PositionRepository positions;

    private UUID departmentId;
    private UUID positionId;

    @BeforeEach
    void references() {
        Department department = Department.create(new DepartmentName("H2 " + UUID.randomUUID()),
                new CostCenterCode(UUID.randomUUID().toString().replace("-", "").substring(0, 20)), CLOCK);
        departments.save(department);
        Position position = Position.create(new PositionTitle("H2 " + UUID.randomUUID()), PositionLevel.PLENO,
                CLOCK);
        positions.save(position);
        departmentId = department.id();
        positionId = position.id();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void emailConstraintBecomesAlreadyExistsWithoutLoggingTheEmail(CapturedOutput output) {
        Employee first = newEmployee("Ana Teste", uniqueEmail(), departmentId, positionId);
        repository.save(first);

        assertThatThrownBy(() -> repository.save(newEmployee("Outra Pessoa", first.email(), departmentId,
                positionId)))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_EMAIL_TAKEN"));
        // a mensagem do banco traz o valor da linha (ADR 0013)
        assertThat(output.getAll()).doesNotContain(first.email().value());
    }

    @Test
    void foreignKeysBecomeUnprocessableReference() {
        assertThatThrownBy(() -> repository.save(newEmployee("Ana Teste", uniqueEmail(), UUID.randomUUID(),
                positionId)))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_DEPARTMENT_NOT_FOUND"));
        assertThatThrownBy(() -> repository.save(newEmployee("Ana Teste", uniqueEmail(), departmentId,
                UUID.randomUUID())))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_POSITION_NOT_FOUND"));
    }

    @Test
    void ordersByNameIgnoringCase() {
        Employee bruno = save("bruno Teste");
        Employee carla = save("Carla Teste");
        Employee ana = save("ANA Teste");

        assertThat(repository.find(departmentId, null, new PageRequest(0, 10)).content())
                .extracting(Employee::id)
                .containsExactly(ana.id(), bruno.id(), carla.id());
    }

    private Employee save(String name) {
        Employee employee = newEmployee(name, uniqueEmail(), departmentId, positionId);
        repository.save(employee);
        return employee;
    }

    private static Employee newEmployee(String name, Email email, UUID departmentId, UUID positionId) {
        return Employee.create(new EmployeeName(name), email, departmentId, positionId, CLOCK);
    }

    private static Email uniqueEmail() {
        return new Email("pessoa." + UUID.randomUUID() + "@example.com");
    }
}
