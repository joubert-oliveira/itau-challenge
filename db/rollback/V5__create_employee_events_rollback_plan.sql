-- Rollback de V5__create_employee_events.sql (ADR 0011).
-- Não é executado pelo Flyway. Rodar à mão, no banco certo, só depois de
-- voltar a aplicação para uma versão que não use a tabela employee_events.
-- Apaga o histórico de eventos: faça backup antes. O histórico pode ser
-- reconstruído republicando os eventos do outbox, se ele ainda existir.

-- O índice e as constraints saem junto com a tabela.
DROP TABLE employee_events;

-- Sem isto o Flyway continua achando que a V5 está aplicada e não a recria.
DELETE FROM flyway_schema_history WHERE version = '5';
