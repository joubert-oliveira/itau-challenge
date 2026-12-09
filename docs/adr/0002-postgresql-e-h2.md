# 0002 — PostgreSQL como padrão e H2 no standalone

- Status: Aceita
- Data: 2026-12-09

## Contexto
O enunciado pede JPA, migrations versionadas e execução com e sem container.

## Decisão
- Perfil `app` (padrão no Docker Compose): PostgreSQL 18.
- Perfil `standalone`: H2 em memória, em modo PostgreSQL.
- Flyway com os mesmos scripts para os dois bancos.
- Testes de integração usam PostgreSQL real via Testcontainers.

## Alternativas consideradas
- Só PostgreSQL: impede rodar sem container.
- Só H2: esconde diferenças do banco de produção.
- Liquibase: mais recursos, mas Flyway com SQL puro é mais simples de ler.

## Consequências
- Scripts precisam usar SQL comum aos dois (ex.: payload JSON como texto).
- O que só funciona no PostgreSQL é pego pelos testes com Testcontainers.
