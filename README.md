# People Service

Serviço backend de colaboradores, departamentos e cargos, com eventos
assíncronos. Java 21, Spring Boot 4.2, Gradle (Kotlin DSL), PostgreSQL,
Kafka e Flyway.

> Em construção. Fase atual e próximos passos em [docs/PLAN.md](docs/PLAN.md).

**Banco padrão: PostgreSQL** (perfil `app`). O H2 em memória só é usado no
perfil `standalone`, para rodar sem containers ([ADR 0002](docs/adr/0002-postgresql-e-h2.md)).

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/spec.md](docs/spec.md) | Comportamento esperado (fonte da verdade) |
| [docs/adr/](docs/adr/README.md) | Decisões de arquitetura e seus motivos |
| [docs/prd.md](docs/prd.md) | Problema, escopo e requisitos |
| [docs/skills/README.md](docs/skills/README.md) | Kit de skills para agentes de IA |
| [AI_USAGE.md](AI_USAGE.md) | Diário de engenharia com agentes |

## Arquitetura

Hexagonal, em quatro camadas sob `com.example.people`
([ADR 0001](docs/adr/0001-arquitetura-hexagonal.md)):

| Camada | Contém | Pode depender de |
|---|---|---|
| `domain` | entidades, value objects, serviços de domínio, eventos, ports | nada (Java puro) |
| `application` | casos de uso | `domain` |
| `infrastructure` | JPA, Flyway, Kafka, outbox, configuração | `domain`, `application` |
| `interfaces` | controllers REST, requests, responses, erros | `domain`, `application` |

As regras são verificadas pelo ArchUnit a cada build.

## Pré-requisitos

- Java 21. O Gradle vem pelo wrapper (`./gradlew`).
- Docker, para os testes de integração e para o perfil `app` local.

## Build e testes

```bash
./gradlew build            # compila, testes unitários, ArchUnit, Checkstyle, JaCoCo
./gradlew integrationTest  # testes com a tag "integration" (Testcontainers, precisa de Docker)
```

O `build` falha se:
- uma regra de arquitetura for quebrada (ArchUnit);
- o código violar as convenções em [config/checkstyle/checkstyle.xml](config/checkstyle/checkstyle.xml);
- a cobertura de linhas ficar abaixo de 80% (JaCoCo; relatório em `build/reports/jacoco`).

O CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)) roda unitários e
integração e mede a cobertura somando os dois.

## Executar localmente

Sem perfil informado, a aplicação usa o perfil `app`.

### Perfil `standalone` (sem containers)

H2 em memória; os dados somem ao parar a aplicação.

```bash
./gradlew bootRun --args='--spring.profiles.active=standalone'
```

No PowerShell:

```powershell
./gradlew bootRun --args="--spring.profiles.active=standalone"
```

### Perfil `app` (PostgreSQL e Kafka)

A conexão vem só de variáveis de ambiente; nada fica no código. Sem
`SPRING_DATASOURCE_URL`, a aplicação não sobe (de propósito: nunca cai no H2).

| Variável | Valor |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host>:<porta>/<banco>` |
| `SPRING_DATASOURCE_USERNAME` | usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | senha do banco |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `<host>:<porta>` do Kafka |

Com PostgreSQL e Kafka já rodando e as variáveis definidas:

```bash
./gradlew bootRun
```

Para subir o PostgreSQL e o Kafka em containers automaticamente, sem definir
variáveis (usa Testcontainers):

```bash
./gradlew bootTestRun
```

### Swagger

Com a aplicação no ar: http://localhost:8080/swagger-ui.html

## Problemas comuns

**Testcontainers não encontra o Docker no Windows** ("Could not find a valid
Docker environment"). O Docker Desktop pode atender em um pipe diferente do
padrão. Confira o endpoint com `docker context ls` e aponte o Testcontainers
para ele:

```powershell
$env:DOCKER_HOST = "npipe:////./pipe/dockerDesktopLinuxEngine"
./gradlew integrationTest
```

Para não repetir, coloque `docker.host=npipe:////./pipe/dockerDesktopLinuxEngine`
em `~/.testcontainers.properties`.
