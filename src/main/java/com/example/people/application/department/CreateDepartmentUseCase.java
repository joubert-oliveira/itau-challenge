package com.example.people.application.department;

import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.department.DepartmentUniqueness;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria um departamento (spec: POST /api/v1/departments). */
@Service
public class CreateDepartmentUseCase {

    private final DepartmentRepository repository;
    private final DepartmentUniqueness uniqueness;
    private final Clock clock;

    public CreateDepartmentUseCase(DepartmentRepository repository, Clock clock) {
        this.repository = repository;
        this.uniqueness = new DepartmentUniqueness(repository);
        this.clock = clock;
    }

    @Transactional
    public DepartmentResult execute(CreateDepartmentCommand command) {
        DepartmentName name = new DepartmentName(command.name());
        CostCenterCode costCenterCode = new CostCenterCode(command.costCenterCode());

        uniqueness.ensureUnique(name, costCenterCode);

        Department department = Department.create(name, costCenterCode, clock);
        repository.save(department);
        return DepartmentResult.from(department);
    }
}
