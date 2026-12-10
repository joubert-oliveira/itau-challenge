package com.example.people.infrastructure.persistence.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.IntegrationTest;
import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import com.example.people.domain.shared.UnprocessableReferenceException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * Adapter contra o PostgreSQL real: mapeamento, filtros, ordem estável e
 * tradução das constraints em 409 e 422 (ADR 0007, 0009 e 0012).
 */
@IntegrationTest
class EmployeeRepositoryAdapterIntegrationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC);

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
        Department department = Department.create(new DepartmentName("Depto " + UUID.randomUUID()),
                new CostCenterCode(UUID.randomUUID().toString().replace("-", "").substring(0, 20)), CLOCK);
        departments.save(department);
        Position position = Position.create(new PositionTitle("Cargo " + UUID.randomUUID()), PositionLevel.PLENO,
                CLOCK);
        positions.save(position);
        departmentId = department.id();
        positionId = position.id();
    }

    @Test
    void savesAndFindsById() {
        Employee employee = newEmployee("Ana Teste");

        repository.save(employee);

        assertThat(repository.findById(employee.id())).hasValueSatisfying(found -> {
            assertThat(found.name()).isEqualTo(employee.name());
            assertThat(found.email()).isEqualTo(employee.email());
            assertThat(found.departmentId()).isEqualTo(departmentId);
            assertThat(found.positionId()).isEqualTo(positionId);
            assertThat(found.status()).isEqualTo(EmployeeStatus.ACTIVE);
            assertThat(found.createdAt()).isEqualTo(employee.createdAt());
        });
    }

    @Test
    void updatePersistsNewStatus() {
        Employee employee = newEmployee("Ana Teste");
        repository.save(employee);

        repository.update(employee.inactivate().orElseThrow());

        assertThat(repository.findById(employee.id())).hasValueSatisfying(found -> {
            assertThat(found.status()).isEqualTo(EmployeeStatus.INACTIVE);
            assertThat(found.email()).isEqualTo(employee.email());
        });
    }

    @Test
    void findsNothingForUnknownId() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void existsByEmail() {
        Employee employee = newEmployee("Ana Teste");
        repository.save(employee);

        assertThat(repository.existsByEmail(employee.email())).isTrue();
        assertThat(repository.existsByEmail(uniqueEmail())).isFalse();
    }

    @Test
    void ordersByNameIgnoringCaseThenById() {
        Employee carla = save("Carla Teste", EmployeeStatus.ACTIVE);
        Employee anaUpper = save("ANA Teste", EmployeeStatus.ACTIVE);
        Employee bruno = save("bruno Teste", EmployeeStatus.INACTIVE);
        Employee anaLower = save("ana teste", EmployeeStatus.ACTIVE);
        // o banco compara UUID byte a byte, sem sinal: igual ao texto, e não ao UUID.compareTo do Java
        Employee[] anas = anaUpper.id().toString().compareTo(anaLower.id().toString()) < 0
                ? new Employee[] {anaUpper, anaLower}
                : new Employee[] {anaLower, anaUpper};

        Page<Employee> page = repository.find(departmentId, null, new PageRequest(0, 10));

        assertThat(page.content()).extracting(Employee::id)
                .containsExactly(anas[0].id(), anas[1].id(), bruno.id(), carla.id());
        assertThat(page.totalElements()).isEqualTo(4);
    }

    @Test
    void filtersByStatusAndPaginates() {
        save("Ana Teste", EmployeeStatus.ACTIVE);
        save("Bruno Teste", EmployeeStatus.INACTIVE);
        Employee carla = save("Carla Teste", EmployeeStatus.INACTIVE);

        Page<Employee> inactive = repository.find(departmentId, EmployeeStatus.INACTIVE, new PageRequest(1, 1));

        assertThat(inactive.content()).extracting(Employee::id).containsExactly(carla.id());
        assertThat(inactive.totalElements()).isEqualTo(2);
        assertThat(inactive.totalPages()).isEqualTo(2);
    }

    @Test
    void withoutDepartmentListsEveryDepartment() {
        save("Ana Teste", EmployeeStatus.ACTIVE);
        UUID thisDepartment = departmentId;
        references();
        save("Bruno Teste", EmployeeStatus.ACTIVE);

        long inThisDepartment = repository.find(thisDepartment, null, new PageRequest(0, 1)).totalElements();
        long inAll = repository.find(null, null, new PageRequest(0, 1)).totalElements();

        // o banco não é limpo entre testes: o total inclui colaboradores de outros testes
        assertThat(inThisDepartment).isEqualTo(1);
        assertThat(inAll).isGreaterThanOrEqualTo(2);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void emailConstraintBecomesAlreadyExistsWithoutLoggingTheEmail(CapturedOutput output) {
        Employee first = newEmployee("Ana Teste");
        repository.save(first);

        // simula a corrida: grava direto, sem passar pela verificação do domínio
        Employee sameEmail = Employee.create(new EmployeeName("Outra Pessoa"), first.email(), departmentId,
                positionId, CLOCK);

        assertThatThrownBy(() -> repository.save(sameEmail))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_EMAIL_TAKEN"));
        // o PostgreSQL põe o valor no "Detail" da mensagem (ADR 0013)
        assertThat(output.getAll()).doesNotContain(first.email().value());
    }

    @Test
    void departmentForeignKeyBecomesUnprocessableReference() {
        Employee orphan = Employee.create(new EmployeeName("Ana Teste"), uniqueEmail(), UUID.randomUUID(),
                positionId, CLOCK);

        assertThatThrownBy(() -> repository.save(orphan))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class, e -> {
                    assertThat(e.code()).isEqualTo("EMPLOYEE_DEPARTMENT_NOT_FOUND");
                    assertThat(e.field()).isEqualTo("departmentId");
                });
    }

    @Test
    void positionForeignKeyBecomesUnprocessableReference() {
        Employee orphan = Employee.create(new EmployeeName("Ana Teste"), uniqueEmail(), departmentId,
                UUID.randomUUID(), CLOCK);

        assertThatThrownBy(() -> repository.save(orphan))
                .isInstanceOfSatisfying(UnprocessableReferenceException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_POSITION_NOT_FOUND"));
    }

    private Employee save(String name, EmployeeStatus status) {
        Employee employee = Employee.restore(UUID.randomUUID(), new EmployeeName(name), uniqueEmail(),
                departmentId, positionId, status, Instant.now(CLOCK));
        repository.save(employee);
        return employee;
    }

    private Employee newEmployee(String name) {
        return Employee.create(new EmployeeName(name), uniqueEmail(), departmentId, positionId, CLOCK);
    }

    private static Email uniqueEmail() {
        return new Email("pessoa." + UUID.randomUUID() + "@example.com");
    }
}
