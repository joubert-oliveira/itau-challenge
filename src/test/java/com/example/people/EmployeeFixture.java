package com.example.people;

import com.example.people.application.department.CreateDepartmentCommand;
import com.example.people.application.department.CreateDepartmentUseCase;
import com.example.people.application.employee.CreateEmployeeCommand;
import com.example.people.application.employee.CreateEmployeeUseCase;
import com.example.people.application.employee.EmployeeResult;
import com.example.people.application.position.CreatePositionCommand;
import com.example.people.application.position.CreatePositionUseCase;
import java.util.UUID;
import org.springframework.context.ApplicationContext;

/** Cria colaboradores fictícios pelos casos de uso, com departamento e cargo próprios. */
public final class EmployeeFixture {

    private EmployeeFixture() {
    }

    public static EmployeeResult createEmployee(ApplicationContext context) {
        UUID departmentId = context.getBean(CreateDepartmentUseCase.class).execute(new CreateDepartmentCommand(
                "Depto " + UUID.randomUUID(), UUID.randomUUID().toString().replace("-", "").substring(0, 20))).id();
        UUID positionId = context.getBean(CreatePositionUseCase.class)
                .execute(new CreatePositionCommand("Cargo " + UUID.randomUUID(), "PLENO")).id();
        return context.getBean(CreateEmployeeUseCase.class).execute(new CreateEmployeeCommand("Ana Teste",
                "pessoa." + UUID.randomUUID() + "@example.com", departmentId, positionId));
    }
}
