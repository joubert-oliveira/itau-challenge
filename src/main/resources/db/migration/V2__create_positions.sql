-- Cargos (spec, seção 4; ADR 0007).
-- title_key: título em minúsculas, calculado pelo domínio. A unicidade é do
-- par (title_key, level): o mesmo título pode existir em níveis diferentes.
-- Os nomes das constraints são usados pelo adapter para traduzir a violação
-- em 409 (ADR 0009): não renomear.
CREATE TABLE positions (
    id         UUID                     NOT NULL,
    title      VARCHAR(100)             NOT NULL,
    title_key  VARCHAR(100)             NOT NULL,
    level      VARCHAR(10)              NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_positions PRIMARY KEY (id),
    CONSTRAINT uk_positions_title_key_level UNIQUE (title_key, level),
    CONSTRAINT ck_positions_level CHECK (level IN ('JUNIOR', 'PLENO', 'SENIOR'))
);
