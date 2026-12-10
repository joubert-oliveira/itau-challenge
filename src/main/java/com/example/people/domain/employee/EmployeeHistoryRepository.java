package com.example.people.domain.employee;

import java.util.UUID;

/** Port do histórico de eventos de colaboradores. Implementado na infrastructure. */
public interface EmployeeHistoryRepository {

    boolean existsByEventId(UUID eventId);

    /**
     * Grava a linha, a menos que o evento já esteja gravado.
     *
     * @return {@code false} se a constraint de {@code event_id} único barrou
     *     a linha (o mesmo evento chegou duas vezes ao mesmo tempo)
     */
    boolean addIfAbsent(EmployeeHistoryEntry entry);
}
