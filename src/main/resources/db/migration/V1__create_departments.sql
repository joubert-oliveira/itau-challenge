-- Departamentos (spec, seção 4; ADR 0007).
-- name_key: nome em minúsculas, calculado pelo domínio, para a unicidade
-- sem diferenciar maiúsculas. Os nomes das constraints são usados pelo
-- adapter para traduzir a violação em 409 (ADR 0009): não renomear.
CREATE TABLE departments (
    id               UUID                     NOT NULL,
    name             VARCHAR(100)             NOT NULL,
    name_key         VARCHAR(100)             NOT NULL,
    cost_center_code VARCHAR(20)              NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_name_key UNIQUE (name_key),
    CONSTRAINT uk_departments_cost_center_code UNIQUE (cost_center_code)
);
