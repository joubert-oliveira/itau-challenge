-- Colaboradores (spec, seção 4; ADR 0007; ADR 0012).
-- email: guardado em minúsculas pelo domínio; a unicidade é do valor guardado.
-- name_key: nome em minúsculas, calculado pelo domínio; só ordena listas, para
-- a ordem ser a mesma no PostgreSQL e no H2. Não é único.
-- As chaves estrangeiras protegem contra departamento ou cargo que deixe de
-- existir entre a verificação e o INSERT (422).
-- Os nomes das constraints são usados pelo adapter para traduzir a violação
-- (ADR 0009): não renomear.
CREATE TABLE employees (
    id            UUID                     NOT NULL,
    name          VARCHAR(150)             NOT NULL,
    name_key      VARCHAR(150)             NOT NULL,
    email         VARCHAR(254)             NOT NULL,
    department_id UUID                     NOT NULL,
    position_id   UUID                     NOT NULL,
    status        VARCHAR(8)               NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_department_id FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_position_id FOREIGN KEY (position_id) REFERENCES positions (id),
    CONSTRAINT ck_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- Listagem e busca ordenam por (name_key, id); a busca filtra por departamento.
CREATE INDEX idx_employees_name_key_id ON employees (name_key, id);
CREATE INDEX idx_employees_department_id_name_key_id ON employees (department_id, name_key, id);
