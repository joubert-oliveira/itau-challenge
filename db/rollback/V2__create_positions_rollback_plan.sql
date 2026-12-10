-- Rollback de V2__create_positions.sql (ADR 0011).
-- Não é executado pelo Flyway. Rodar à mão, no banco certo, só depois de
-- voltar a aplicação para uma versão que não use a tabela positions.
-- Apaga os dados da tabela: faça backup antes.

DROP TABLE positions;

-- Sem isto o Flyway continua achando que a V2 está aplicada e não a recria.
DELETE FROM flyway_schema_history WHERE version = '2';
