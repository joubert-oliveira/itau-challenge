-- Rollback de V4__create_outbox.sql (ADR 0011).
-- Não é executado pelo Flyway. Rodar à mão, no banco certo, só depois de
-- voltar a aplicação para uma versão que não use a tabela outbox.
-- Eventos ainda não publicados (published_at nulo) se perdem: confira antes
-- com SELECT count(*) FROM outbox WHERE published_at IS NULL e faça backup.

-- O índice sai junto com a tabela.
DROP TABLE outbox;

-- Sem isto o Flyway continua achando que a V4 está aplicada e não a recria.
DELETE FROM flyway_schema_history WHERE version = '4';
