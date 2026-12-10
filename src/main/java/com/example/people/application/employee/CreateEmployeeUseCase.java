package com.example.people.application.employee;

import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeReferences;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeUniqueness;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.shared.Ids;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria um colaborador (spec: POST /api/v1/employees). */
@Service
public class CreateEmployeeUseCase {

    private final EmployeeRepository repository;
    private final EmployeeUniqueness uniqueness;
    private final EmployeeReferences references;
    private final Clock clock;

    public CreateEmployeeUseCase(EmployeeRepository repository, DepartmentRepository departments,
            PositionRepository positions, Clock clock) {
        this.repository = repository;
        this.uniqueness = new EmployeeUniqueness(repository);
        this.references = new EmployeeReferences(departments, positions);
        this.clock = clock;
    }

    @Transactional
    public EmployeeResult execute(CreateEmployeeCommand command) {
        EmployeeName name = new EmployeeName(command.name());
        Email email = new Email(command.email());
        UUID departmentId = Ids.required("departmentId", command.departmentId());
        UUID positionId = Ids.required("positionId", command.positionId());

        references.ensureExist(departmentId, positionId);
        uniqueness.ensureUnique(email);

        Employee employee = Employee.create(name, email, departmentId, positionId, clock);
        repository.save(employee);
        return EmployeeResult.from(employee);
    }
}
