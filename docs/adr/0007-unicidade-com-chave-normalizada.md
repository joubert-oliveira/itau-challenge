# 0007 — Unicidade com chave normalizada

- Status: Aceita
- Data: 2026-12-09
- Substitui: 0006

## Contexto
A ADR 0006 decidiu verificar a unicidade no domínio e garanti-la no banco,
com índice sobre `lower(...)` para comparar nomes ignorando maiúsculas.

Dois pontos ficaram em aberto:
- Quais campos ignoram maiúsculas: só o e-mail estava confirmado.
- A ADR 0002 exige os mesmos scripts Flyway para PostgreSQL e H2. Índice
  sobre expressão funciona no PostgreSQL; no H2 não foi confirmado e,
  ao que tudo indica, não é aceito.

## Decisão
- Verificação em duas camadas, como na 0006: um serviço de domínio verifica
  antes de criar, via port de repositório, e devolve erro de negócio claro;
  uma constraint única no banco protege contra requisições simultâneas.
  Violação da constraint também vira 409.
- Comparação sem diferenciar maiúsculas, sempre após remover espaços das
  pontas (`trim`):
  - `Employee.email`: guardado em minúsculas.
  - `Department.costCenterCode`: guardado em maiúsculas.
  - `Department.name`: guardado como informado; comparado pela chave
    normalizada (minúsculas).
  - `Position.title` + `level`: título guardado como informado; comparado
    pela chave normalizada do título junto com o nível.
- A normalização é regra do domínio: o value object expõe a chave
  (`Locale.ROOT`). O adapter de persistência grava essa chave em uma coluna
  própria (`name_key`, `title_key`) com constraint `UNIQUE` simples.
- Nenhum índice sobre expressão; o mesmo SQL roda nos dois bancos.

## Alternativas consideradas
- Índice sobre `lower(...)` (ADR 0006): sem coluna extra, mas exigiria
  migrations separadas por banco, contrariando a ADR 0002.
- Migrations por banco (`{vendor}` do Flyway): resolve o índice, mas duplica
  scripts e permite que os bancos divirjam.
- Comparação exata: mais simples, mas permite "RH" e "rh" como departamentos
  diferentes, e a busca por departamento, que ignora maiúsculas, acharia os
  dois.
- Comparar o centro de custo sem normalizar: preserva o que foi digitado,
  mas "cc1001" e "CC1001" viram centros diferentes.

## Consequências
- Uma coluna a mais em `departments` e em `positions`.
- A regra de normalização vive só no domínio; o banco só garante a
  unicidade da chave que recebe.
- Mudar a normalização (ex.: ignorar acentos) exige migration nova para
  recalcular as chaves.
- A regra continua em dois lugares; o serviço de domínio e a migration
  mudam juntos.
