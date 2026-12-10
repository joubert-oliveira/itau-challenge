package com.example.people.application.employee;

import com.example.people.domain.employee.EmployeeHistoryEntry;
import com.example.people.domain.employee.EmployeeHistoryRepository;
import com.example.people.domain.employee.EmployeeStatus;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Consumidor de histórico (spec, seção 3, grupo {@code people-employee-history}):
 * grava uma linha em {@code employee_events} por evento. Evento repetido é
 * ignorado: primeiro pela consulta, depois pela constraint de
 * {@code event_id} único, se duas entregas chegarem juntas.
 *
 * <p>Sem {@code @Transactional} de propósito: a violação da constraint
 * marcaria a transação externa para rollback, e o "ignorar" viraria erro.
 * Cada chamada ao repositório tem a própria transação.
 */
@Service
public class RecordEmployeeHistoryUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(RecordEmployeeHistoryUseCase.class);

    private final EmployeeHistoryRepository history;
    private final Clock clock;

    public RecordEmployeeHistoryUseCase(EmployeeHistoryRepository history, Clock clock) {
        this.history = history;
        this.clock = clock;
    }

    public void execute(EmployeeEventMessage event) {
        if (history.existsByEventId(event.eventId())) {
            logDuplicate(event);
            return;
        }
        EmployeeStatus previous = event.previousStatus() == null ? null : EmployeeStatus.of(event.previousStatus());
        EmployeeHistoryEntry entry = EmployeeHistoryEntry.record(event.eventId(), event.employeeId(), event.type(),
                previous, EmployeeStatus.of(event.newStatus()), event.occurredAt(), clock);
        if (!history.addIfAbsent(entry)) {
            logDuplicate(event);
        }
    }

    private static void logDuplicate(EmployeeEventMessage event) {
        LOG.info("Employee event already recorded, ignored: eventId={}, type={}", event.eventId(), event.type());
    }
}
