package com.example.people.application.employee;

import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeStatus;
import java.time.Instant;
import java.util.UUID;

/** Colaboradores fictícios para os testes da application. */
final class EmployeeFixtures {

    private EmployeeFixtures() {
    }

    static Employee employee(UUID departmentId) {
        return Employee.restore(UUID.randomUUID(), new EmployeeName("Ana Teste"),
                new Email("ana.teste@example.com"), departmentId, UUID.randomUUID(), EmployeeStatus.ACTIVE,
                Instant.parse("2026-12-10T12:00:00Z"));
    }
}
