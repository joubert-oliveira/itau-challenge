-- Outbox de eventos (spec, seção 3; ADR 0003; ADR 0014).
-- id é o próprio eventId. payload é o envelope JSON como texto; VARCHAR em
-- vez de TEXT porque no H2 TEXT é CLOB, e o tipo divergiria do PostgreSQL.
-- O envelope só leva ids, status e datas (ADR 0005): cabe com folga.
-- published_at nulo = pendente. Linhas publicadas não são apagadas nesta
-- entrega (ADR 0014).
CREATE TABLE outbox (
    id           UUID                     NOT NULL,
    aggregate_id UUID                     NOT NULL,
    event_type   VARCHAR(100)             NOT NULL,
    payload      VARCHAR(4000)            NOT NULL,
    occurred_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_outbox PRIMARY KEY (id)
);

-- O publicador busca os pendentes em ordem de occurred_at e id.
CREATE INDEX idx_outbox_published_at_occurred_at_id ON outbox (published_at, occurred_at, id);
