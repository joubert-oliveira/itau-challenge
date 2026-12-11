# People Service

Serviço backend de colaboradores, departamentos e cargos, com eventos
assíncronos. Java 21, Spring Boot 4, Gradle (Kotlin DSL), PostgreSQL,
Kafka, Flyway.

## Leia antes de implementar
- docs/spec.md: comportamento esperado. É a fonte da verdade.
- docs/adr/: decisões e seus motivos.
- docs/PLAN.md: fase atual e próximos passos.
- docs/decisions.md: decisões iniciais de stack e processo.
- docs/challenge.md: enunciado original.

Se a spec não cobre o caso, ou contradiz o enunciado, pare e pergunte.
Não invente regra de negócio. Se não tiver certeza de uma versão ou API
de biblioteca, diga isso em vez de assumir.

## Comandos
- Build e testes unitários: ./gradlew build
- Testes de integração: ./gradlew integrationTest (precisa de Docker)
- Rodar sem container: ./gradlew bootRun --args='--spring.profiles.active=standalone'
- Rodar com containers: docker compose up

## Arquitetura (hexagonal, ver docs/adr/0001)
- domain: entidades, value objects, serviços de domínio, eventos e ports.
  Não importa Spring, JPA nem Jackson.
- application: casos de uso. Pode usar @Service e @Transactional.
  Recebe e devolve DTOs, nunca entidades JPA.
- infrastructure: JPA, Flyway, Kafka, outbox, configuração.
- interfaces: controllers REST, requests, responses, tratamento de erro.

Dependências apontam para o domain. O ArchUnit faz o build falhar se isso
for quebrado.

Pacotes: camada primeiro, recurso depois (`domain.department`,
`infrastructure.persistence.department`...), ver docs/adr/0010.
Erros: exceções do domain com `code` estável, convertidas em problem+json
num tratador só; validação só no domain (docs/adr/0009).

## Regras de código
- Código em inglês; documentação, commits e PRs em português.
- Java Naming Conventions. Sufixos: UseCase, Controller, Request, Response,
  JpaEntity, JpaRepository, Adapter, Event, Consumer.
- Regra de negócio só no domain. Controller não decide nada.
- Entidade se valida ao ser criada; estado inválido não existe.
- Entidade de domínio e entidade JPA são classes separadas.
- Schema só muda com migration nova. Nunca edite migration existente.
- Toda migration tem script de rollback em db/rollback, com o mesmo nome
  mais `_rollback_plan` (ex.: V1__create_departments_rollback_plan.sql).
  Ele desfaz a migration e apaga a versão em flyway_schema_history; não é
  executado pelo Flyway (docs/adr/0011).

## Testes
- Todo comportamento novo tem teste.
- domain e application: testes unitários, sem Spring.
- Banco e Kafka: Testcontainers, tag "integration".
- Cobertura mínima de 80% (JaCoCo). Não escreva teste só para subir número.

## Skills
- new-use-case: novo caso de uso de ponta a ponta.
- domain-event: novo evento ou consumidor.
- postman-collection: requests da collection do Postman para endpoint
  novo, mudado ou removido.
Use a skill em vez de improvisar o padrão. Se ela estiver errada ou
incompleta, avise em vez de contornar. Detalhes em docs/skills/README.md.

Uma skill só existe depois que o padrão é feito à mão e aprovado
(ver docs/PLAN.md). Se a skill ainda não está em .claude/skills/, siga a
spec e as ADRs sem ela. Não crie a skill por conta própria.

## Git
- Branch: <tipo>/<descricao-em-kebab-case>
- Conventional Commits, em português.
- PR pelo template .github/pull_request_template.md.
- Nunca faça push na main, force push ou merge.

## Dados e segurança
- Nunca use dados reais de pessoas. Só dados fictícios (@example.com).
- Nunca escreva senha, token ou connection string em código ou docs;
  use variáveis de ambiente.
- Logs e eventos levam só ids, nunca nome nem e-mail (docs/adr/0005).
- Não leia .env nem arquivos de credenciais.
