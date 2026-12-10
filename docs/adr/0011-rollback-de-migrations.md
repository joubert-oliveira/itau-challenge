# 0011 — Script de rollback para toda migration

- Status: Aceita
- Data: 2026-12-10

## Contexto
O Flyway Community só aplica migrations para frente. Se uma versão com
migration precisar ser desfeita em produção, alguém teria de escrever o SQL
de volta na hora, sob pressão e sem teste. Migration aplicada também nunca é
editada (CLAUDE.md), então desfazer exige um script à parte.

## Decisão
- Toda migration em `src/main/resources/db/migration` tem um script de
  rollback em `db/rollback`, na raiz do repositório, com o mesmo nome mais
  `_rollback_plan`:
  - `V1__create_departments.sql`
  - `V1__create_departments_rollback_plan.sql`
- O script não é executado pelo Flyway nem no merge do PR. É o plano pronto
  para ser rodado à mão se a versão precisar ser desfeita.
- Fica fora de `src/main/resources`: não entra no jar e o Flyway não o
  encontra nem se `spring.flyway.locations` mudar.
- O script desfaz o que a migration fez e apaga a linha da versão em
  `flyway_schema_history`, para que a migration possa ser aplicada de novo.
- Rollbacks são aplicados da versão mais nova para a mais antiga.
- Salvaguardas automáticas:
  - `MigrationRollbackConventionTest` (build): toda migration tem rollback
    com o nome certo, e todo rollback tem migration.
  - `MigrationRollbackIntegrationTest` (CI, PostgreSQL real): aplica todas
    as migrations, roda todos os rollbacks e confere que o schema volta
    vazio e que as migrations podem ser aplicadas de novo.
  - Passo "Migrations existentes intactas" (CI, só em PR): compara o PR com
    a branch base e falha se alguma migration existente for alterada,
    removida ou renomeada. O CI sempre começa com um banco vazio, então o
    Flyway não acusaria a edição; ela só falharia no deploy, com erro de
    checksum. Antes, a regra "nunca edite migration existente" estava só no
    `CLAUDE.md`.

## Alternativas consideradas
- Undo migrations do Flyway (`U1__...`): exigem a edição paga do Flyway.
- Rollback só descrito no PR: fácil de esquecer, sem teste e espalhado pelo
  histórico do GitHub.
- Scripts em `src/main/resources/db/rollback`: ficariam ao lado das
  migrations, mas entrariam no jar e no classpath sem necessidade.
- Rollback sem mexer em `flyway_schema_history`: mais simples, mas o Flyway
  continuaria achando que a versão está aplicada e não a recriaria.
- Manifesto versionado com o checksum de cada migration, conferido por um
  teste: roda também no build local, mas quem edita a migration pode
  atualizar o manifesto no mesmo PR, e o teste continua verde. A comparação
  com a branch base não depende de nada que o PR consiga mudar, exceto o
  próprio workflow.

## Consequências
- Cada migration vira dois arquivos; o PR que esquecer o rollback não passa
  no build.
- Rollback de migration que apaga ou transforma dados não recupera os dados
  perdidos: o script precisa dizer isso no cabeçalho, e o plano do PR
  precisa prever backup.
- O teste de integração só prova que o schema volta; não prova que a
  aplicação anterior funciona com ele.
- A verificação de migration intacta só roda no CI: localmente, a edição
  passa até o PR. E um PR pode tirar o passo do `ci.yml`; isso aparece no
  diff e passa pela revisão, mas o CI sozinho não impede.
- Corrigir uma migration já aplicada exige uma migration nova, mesmo para
  um erro pequeno.
