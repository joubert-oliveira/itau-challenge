package com.example.people.domain.employee;

import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import java.util.Optional;
import java.util.UUID;

/** Port de persistência de colaboradores. Implementado na infrastructure. */
public interface EmployeeRepository {

    /**
     * Grava o colaborador.
     *
     * @throws com.example.people.domain.shared.AlreadyExistsException se a
     *     constraint de e-mail do banco for violada (ADR 0007)
     * @throws com.example.people.domain.shared.UnprocessableReferenceException
     *     se a chave estrangeira de departamento ou cargo for violada (ADR 0012)
     */
    void save(Employee employee);

    Optional<Employee> findById(UUID id);

    /**
     * Lê travando a linha até o fim da transação (ADR 0015): outra
     * transação que pedir o mesmo colaborador espera. Exige transação ativa.
     */
    Optional<Employee> findByIdForUpdate(UUID id);

    /** Grava a nova situação de um colaborador que já existe. */
    void update(Employee employee);

    boolean existsByEmail(Email email);

    /**
     * Página ordenada pelo nome, sem diferenciar maiúsculas, e depois pelo id.
     *
     * @param departmentId só deste departamento; {@code null} para todos
     * @param status só nesta situação; {@code null} para todas
     */
    Page<Employee> find(UUID departmentId, EmployeeStatus status, PageRequest pageRequest);
}
