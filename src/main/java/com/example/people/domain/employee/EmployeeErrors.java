package com.example.people.domain.employee;

import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.NotFoundException;
import com.example.people.domain.shared.UnprocessableReferenceException;

/**
 * Erros de negócio do colaborador (ADR 0009, ADR 0012). Códigos listados na
 * spec. Mensagens sem nome nem e-mail (ADR 0005).
 */
public final class EmployeeErrors {

    public static final String EMAIL_TAKEN = "EMPLOYEE_EMAIL_TAKEN";
    public static final String NOT_FOUND = "EMPLOYEE_NOT_FOUND";
    public static final String DEPARTMENT_NOT_FOUND = "EMPLOYEE_DEPARTMENT_NOT_FOUND";
    public static final String POSITION_NOT_FOUND = "EMPLOYEE_POSITION_NOT_FOUND";

    private EmployeeErrors() {
    }

    public static AlreadyExistsException emailTaken() {
        return new AlreadyExistsException(EMAIL_TAKEN, "An employee with this e-mail already exists.");
    }

    public static NotFoundException notFound() {
        return new NotFoundException(NOT_FOUND, "Employee not found.");
    }

    public static UnprocessableReferenceException departmentNotFound() {
        return new UnprocessableReferenceException(DEPARTMENT_NOT_FOUND, "departmentId",
                "The informed department does not exist.");
    }

    public static UnprocessableReferenceException positionNotFound() {
        return new UnprocessableReferenceException(POSITION_NOT_FOUND, "positionId",
                "The informed position does not exist.");
    }
}
