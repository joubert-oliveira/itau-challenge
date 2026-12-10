package com.example.people.infrastructure.messaging;

/** Nomes dos tópicos e grupos (spec, seção 3; ADR 0008). */
public final class KafkaTopics {

    public static final String EMPLOYEE = "people.employee";
    public static final String EMPLOYEE_DLQ = "people.employee.dlq";
    public static final String AUDIT_LOG_GROUP = "people-audit-log";
    public static final String HISTORY_GROUP = "people-employee-history";

    private KafkaTopics() {
    }
}
