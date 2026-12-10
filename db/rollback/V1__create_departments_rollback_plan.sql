-- Rollback de V1__create_departments.sql (ADR 0011).
-- Não é executado pelo Flyway. Rodar à mão, no banco certo, só depois de
-- voltar a aplicação para uma versão que não use a tabela departments.
-- Apaga os dados da tabela: faça backup antes.

DROP TABLE departments;

-- Sem isto o Flyway continua achando que a V1 está aplicada e não a recria.
DELETE FROM flyway_schema_history WHERE version = '1';
