package com.example.people.application.employee;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Consumidor de log (spec, seção 3, grupo {@code people-audit-log}): um
 * registro estruturado por evento, só com ids e tipo (ADR 0005). Logar duas
 * vezes o mesmo evento é aceitável.
 */
@Service
public class LogEmployeeEventUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(LogEmployeeEventUseCase.class);

    public void execute(EmployeeEventMessage event) {
        LOG.atInfo()
                .addKeyValue("eventId", event.eventId())
                .addKeyValue("eventType", event.type())
                .addKeyValue("employeeId", event.employeeId())
                .log("Employee event received: eventId={}, type={}, employeeId={}",
                        event.eventId(), event.type(), event.employeeId());
    }
}
