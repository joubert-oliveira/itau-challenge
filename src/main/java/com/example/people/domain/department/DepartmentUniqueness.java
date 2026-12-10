package com.example.people.domain.department;

import java.util.Objects;

/**
 * Serviço de domínio: verifica a unicidade antes de criar, com erro claro.
 * A constraint do banco cobre requisições simultâneas (ADR 0007).
 */
public final class DepartmentUniqueness {

    private final DepartmentRepository repository;

    public DepartmentUniqueness(DepartmentRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** @throws com.example.people.domain.shared.AlreadyExistsException se nome ou centro de custo já existem */
    public void ensureUnique(DepartmentName name, CostCenterCode costCenterCode) {
        if (repository.existsByName(name)) {
            throw DepartmentErrors.nameTaken();
        }
        if (repository.existsByCostCenterCode(costCenterCode)) {
            throw DepartmentErrors.costCenterTaken();
        }
    }
}
