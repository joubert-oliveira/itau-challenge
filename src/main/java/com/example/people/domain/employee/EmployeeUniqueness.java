package com.example.people.domain.employee;

import java.util.Objects;

/**
 * Serviço de domínio: verifica antes de criar se o e-mail já existe. A
 * constraint do banco cobre requisições simultâneas (ADR 0007).
 */
public final class EmployeeUniqueness {

    private final EmployeeRepository repository;

    public EmployeeUniqueness(EmployeeRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** @throws com.example.people.domain.shared.AlreadyExistsException se o e-mail já existe */
    public void ensureUnique(Email email) {
        if (repository.existsByEmail(email)) {
            throw EmployeeErrors.emailTaken();
        }
    }
}
