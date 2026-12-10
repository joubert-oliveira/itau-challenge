-- Histórico de eventos de colaboradores, gravado pelo consumidor de
-- histórico (spec, seções 3 e 4). event_id único torna o consumidor
-- idempotente: o mesmo evento entregue duas vezes gera uma linha só.
-- Sem chave estrangeira para employees: o histórico é dado do consumidor,
-- que conhece o colaborador só pelo evento.
-- previous_status é nulo na criação. Os nomes das constraints são usados
-- pelo adapter (ADR 0009): não renomear.
CREATE TABLE employee_events (
    id              UUID                     NOT NULL,
    event_id        UUID                     NOT NULL,
    employee_id     UUID                     NOT NULL,
    event_type      VARCHAR(100)             NOT NULL,
    previous_status VARCHAR(8),
    new_status      VARCHAR(8)               NOT NULL,
    occurred_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    recorded_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_employee_events PRIMARY KEY (id),
    CONSTRAINT uk_employee_events_event_id UNIQUE (event_id),
    CONSTRAINT ck_employee_events_previous_status CHECK (previous_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_employee_events_new_status CHECK (new_status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_employee_events_employee_id ON employee_events (employee_id, occurred_at);
