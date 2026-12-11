# Decisões iniciais

## Stack
- Java 21 (Amazon Corretto)
- Spring Boot 4.2.0, starters modulares
- Gradle 9.9.3, Kotlin DSL
- PostgreSQL 18 (padrão) e H2 2.5 (perfil standalone)
- springdoc 3.2.1 (Swagger gerado do código)
- Apache Kafka (padrão) e Spring Events com @Async (perfil standalone)
- Flyway, scripts em src/main/resources/db/migration
- Versões conferidas no start.spring.io e nas páginas de release em 2026-12-09

## Arquitetura
- Hexagonal: domain, application, infrastructure, interfaces
- domain sem framework, verificado pelo ArchUnit
- application pode usar @Service e @Transactional, devolve DTOs
- UUID gerado no domínio
- Unicidade: serviço de domínio + constraint no banco
- API versionada na URI: /api/v1

## Regras de negócio
- DELETE de colaborador = inativação lógica
- Status ACTIVE e INACTIVE, sem reativação
- Inativar quem já está inativo não gera evento
- E-mail único entre todos os colaboradores, ignorando maiúsculas
- Busca por departamento: nome exato ignorando maiúsculas, paginada,
  todos os status, filtro de status opcional
- Nível do cargo: JUNIOR, PLENO, SENIOR

## Eventos
- EmployeeCreatedEvent e EmployeeStatusChangedEvent
- Outbox: evento gravado na mesma transação do colaborador
- Publicação atrás de uma interface: Kafka no padrão, Spring Events
  no standalone
- Tópico people.employee, chave = id do colaborador
- Envelope: eventId, type, version, occurredAt, data
- Sem nome nem e-mail no evento
- Consumidores: log estruturado e tabela employee_events
- Evento repetido (mesmo eventId) é ignorado

## Testes e salvaguardas
- Unitários: JUnit 5 + Mockito
- Integração: Testcontainers na versão gerenciada pelo Boot (PostgreSQL 18
  e Kafka), tag "integration", mesma pasta src/test,
  roda local e no CI
- Testes de publicação e consumo de eventos
- ArchUnit 1.5.1 e Checkstyle 14.5.0 (configuração própria e enxuta)
- JaCoCo 0.8.16, mínimo de 80% de linhas, sem main e config, em dois níveis:
  - `./gradlew build`: domain e application, só com testes unitários
    (não precisa de Docker);
  - CI: total, somando unitários e integração
- Secret scanning e push protection no GitHub

## Execução
- Dockerfile em duas etapas, amazoncorretto:21-alpine, sem root
  (imagem final trocada por `eclipse-temurin:21-jre-alpine` na ADR 0019)
- docker-compose: PostgreSQL 18, Kafka e a aplicação no perfil "app"
- Sem container: ./gradlew bootRun com perfil standalone

## Git e GitHub
- Branches: <tipo>/<descricao-em-kebab-case>
- Conventional Commits
- Merge commit (preserva o histórico)
- main protegida: PR obrigatório, 0 aprovações, conversas resolvidas,
  sem force push, CI obrigatório
- PR pelo template .github/pull_request_template.md: Descrição,
  Mudança realizada, Plano de rollback, Critérios de aceitação

## Skills (proposta inicial)
- new-use-case: entidade, validação, repositório, caso de uso,
  endpoint e testes no mesmo padrão
- domain-event: evento, outbox, publicação, consumidor e testes
- Não serão skills:
  - template de PR (arquivo do GitHub resolve)
  - regras de código (vão no CLAUDE.md e no Checkstyle/ArchUnit)

## Idioma
- Código em inglês
- Documentação, PRs e commits em português
