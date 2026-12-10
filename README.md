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
- a cobertura de linhas de `domain` e `application` ficar abaixo de 80%
  (JaCoCo; relatório em `build/reports/jacoco`).

O CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)) roda unitários e
integração e exige 80% de cobertura no total, somando os dois:

```bash
./gradlew build integrationTest jacocoTestCoverageVerification
```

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

## Exemplos de chamadas

Criar departamento:

```bash
curl -i -X POST http://localhost:8080/api/v1/departments \
  -H 'Content-Type: application/json' \
  -d '{ "name": "RH", "costCenterCode": "CC1001" }'
```

Resposta `201`, com `Location: /api/v1/departments/{id}`:

```json
{ "id": "…", "name": "RH", "costCenterCode": "CC1001", "createdAt": "2026-12-10T12:00:00.123Z" }
```

Criar cargo (o nível aceita qualquer caixa e volta em maiúsculas):

```bash
curl -i -X POST http://localhost:8080/api/v1/positions \
  -H 'Content-Type: application/json' \
  -d '{ "title": "Analista", "level": "pleno" }'
```

```json
{ "id": "…", "title": "Analista", "level": "PLENO", "createdAt": "2026-12-10T12:00:00.123Z" }
```

Criar colaborador, com os ids devolvidos acima (o e-mail é guardado em
minúsculas; o colaborador nasce `ACTIVE`):

```bash
curl -i -X POST http://localhost:8080/api/v1/employees \
  -H 'Content-Type: application/json' \
  -d '{ "name": "Ana Teste", "email": "Ana.Teste@example.com",
        "departmentId": "<id do departamento>", "positionId": "<id do cargo>" }'
```

```json
{
  "id": "…", "name": "Ana Teste", "email": "ana.teste@example.com",
  "departmentId": "…", "positionId": "…", "status": "ACTIVE",
  "createdAt": "2026-12-10T12:00:00.123Z"
}
```

Departamento ou cargo inexistente devolve `422`, com `field` dizendo qual.

Listar (ordem por nome; `status`, `page` e `size` opcionais, `size` até 100)
e buscar pelo nome do departamento, sem diferenciar maiúsculas:

```bash
curl 'http://localhost:8080/api/v1/employees?status=active&page=0&size=20'
curl 'http://localhost:8080/api/v1/employees/search?department=rh'
```

```json
{ "content": [ { "id": "…", "name": "Ana Teste", "…": "…" } ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
```

Erros seguem `application/problem+json` com um `code` estável
([spec](docs/spec.md#formato-de-erro-adr-0009)). Repetir o nome com outra
caixa (`"rh"`) devolve `409`:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "A department with this name already exists.",
  "instance": "/api/v1/departments",
  "code": "DEPARTMENT_NAME_TAKEN"
}
```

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
