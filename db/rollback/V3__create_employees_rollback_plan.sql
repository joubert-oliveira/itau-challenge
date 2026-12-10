-- Rollback de V3__create_employees.sql (ADR 0011).
-- Não é executado pelo Flyway. Rodar à mão, no banco certo, só depois de
-- voltar a aplicação para uma versão que não use a tabela employees.
-- Apaga os dados da tabela, que são dados pessoais: faça backup antes e
-- trate o backup com o mesmo cuidado.

-- Os índices e as constraints saem junto com a tabela.
DROP TABLE employees;

-- Sem isto o Flyway continua achando que a V3 está aplicada e não a recria.
DELETE FROM flyway_schema_history WHERE version = '3';
