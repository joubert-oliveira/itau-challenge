package com.example.people.domain.department;

import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.NotFoundException;

/**
 * Erros de negócio do departamento. Usados pelo serviço de domínio e pelo
 * adapter que traduz a constraint do banco, para que os dois caminhos
 * devolvam o mesmo erro (ADR 0009). Códigos listados na spec.
 */
public final class DepartmentErrors {

    public static final String NAME_TAKEN = "DEPARTMENT_NAME_TAKEN";
    public static final String COST_CENTER_TAKEN = "DEPARTMENT_COST_CENTER_TAKEN";
    public static final String NOT_FOUND = "DEPARTMENT_NOT_FOUND";

    private DepartmentErrors() {
    }

    public static AlreadyExistsException nameTaken() {
        return new AlreadyExistsException(NAME_TAKEN, "A department with this name already exists.");
    }

    public static AlreadyExistsException costCenterTaken() {
        return new AlreadyExistsException(COST_CENTER_TAKEN, "A department with this cost center code already exists.");
    }

    public static NotFoundException notFound() {
        return new NotFoundException(NOT_FOUND, "Department not found.");
    }
}
