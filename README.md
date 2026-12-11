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
| [docs/arquitetura.md](docs/arquitetura.md) | Diagramas de sequência de cada fluxo |
| [docs/skills/README.md](docs/skills/README.md) | Kit de skills para agentes de IA |
| [AI_USAGE.md](AI_USAGE.md) | Diário de engenharia com agentes |
| [docs/ai-sessions/](docs/ai-sessions/README.md) | Sessões com o agente exportadas, como prova de uso do kit |
| [postman/](postman/) | Collection do Postman com cenários positivos e negativos de cada endpoint |
| [docs/evidence/](docs/evidence/) | Prints do fluxo de ponta a ponta: tabelas, outbox, Kafka e consumidores |

## Arquitetura

Hexagonal, em quatro camadas sob `com.example.people`
([ADR 0001](docs/adr/0001-arquitetura-hexagonal.md)).

O caminho geral de um pedido, camada por camada. O que está depois do
`201` acontece sem o cliente esperar:

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>Controller
    participant A as application<br/>UseCase
    participant D as domain<br/>entidades e regras
    participant N as infrastructure<br/>adapters
    participant DB as PostgreSQL
    participant K as Kafka

    C->>I: requisição HTTP
    I->>A: comando
    A->>D: valida e aplica a regra
    A->>N: grava, pelo port do domínio
    N->>DB: dados e evento no outbox, mesma transação
    A-->>I: resultado
    I-->>C: resposta, ou erro em problem+json
    N->>DB: publicador lê o outbox
    N->>K: envia o evento
    K->>N: consumidor recebe
    N->>A: caso de uso do consumidor
    A->>N: grava o histórico
    N->>DB: INSERT employee_events
```

O detalhe de cada fluxo (criação, consulta, listagem, inativação,
publicação e consumo de eventos), com as classes e os erros de cada passo,
está em [docs/arquitetura.md](docs/arquitetura.md).

| Camada | Contém | Pode depender de |
|---|---|---|
| `domain` | entidades, value objects, serviços de domínio, eventos, ports | nada (Java puro) |
| `application` | casos de uso | `domain` |
| `infrastructure` | JPA, Flyway, Kafka, outbox, configuração | `domain`, `application` |
| `interfaces` | controllers REST, requests, responses, erros | `domain`, `application` |

As regras são verificadas pelo ArchUnit a cada build, inclusive a de que os
pacotes da `infrastructure` não formam ciclo entre si
([ADR 0018](docs/adr/0018-pacotes-da-infraestrutura-de-eventos.md)).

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
  (JaCoCo; relatório em `build/reports/jacoco`);
- um endpoint do `/v3/api-docs` não tiver request na collection do
  Postman, ou uma request apontar para endpoint que não existe
  (`PostmanCollectionParityTest`).

O CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)) roda unitários e
integração e exige 80% de cobertura no total, somando os dois:

```bash
./gradlew build integrationTest jacocoTestCoverageVerification
```

## Executar localmente

Sem perfil informado, a aplicação usa o perfil `app`.

### Docker Compose (PostgreSQL 18, Kafka e a aplicação)

O banco padrão é o PostgreSQL (perfil `app`). Precisa só de Docker
([ADR 0016](docs/adr/0016-execucao-com-docker-compose.md)).

1. Crie um arquivo `.env` na raiz (o Git o ignora) com uma senha sua para
   o banco:

   ```
   POSTGRES_PASSWORD=<sua senha>
   ```

2. Suba tudo; o `--wait` espera os três serviços ficarem saudáveis:

   ```bash
   docker compose up -d --build --wait
   ```

A API fica em http://localhost:8080. Só essa porta é exposta; banco e
Kafka ficam na rede interna.

| Para | Comando |
|---|---|
| Ver os logs da aplicação (JSON) | `docker compose logs -f app` |
| Abrir o banco | `docker compose exec postgres psql -U people -d people` |
| Parar, mantendo os dados | `docker compose down` |
| Parar e apagar os dados | `docker compose down -v` |

Sem o `.env`, o compose para antes de subir, com a mensagem
"defina POSTGRES_PASSWORD no .env".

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

Todos os endpoints, com cenários positivos e negativos e testes em cada
request, estão na collection do Postman: importe
[postman/people-service.postman_collection.json](postman/people-service.postman_collection.json)
e o environment `People Service - local`, e rode a collection inteira no
Runner. Abaixo, os principais com `curl`.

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

Inativar (o registro nunca é apagado; repetir também responde `204`):

```bash
curl -i -X DELETE http://localhost:8080/api/v1/employees/<id>
```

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

## Eventos

Criar um colaborador grava um `EmployeeCreatedEvent` no outbox, e inativar
grava um `EmployeeStatusChangedEvent`, sempre na mesma transação ([spec, seção 3](docs/spec.md#3-eventos)). Um publicador
agendado o envia, a cada 1 s. No `standalone`, o Spring Events (`@Async`)
entrega aos mesmos consumidores no lugar do Kafka. Os diagramas estão em
[docs/arquitetura.md](docs/arquitetura.md#publicação-dos-eventos).

| Perfil | Publicação | Consumidores |
|---|---|---|
| `app` | Kafka, tópico `people.employee`, chave = employeeId | grupos `people-audit-log` e `people-employee-history`; falha: 3 tentativas e `people.employee.dlq` |
| `standalone` | Spring Events `@Async` | os mesmos dois, na própria aplicação; falha só gera log |

Para ver o resultado:

- Log: uma linha `Employee event received` com `eventId`, `eventType` e
  `employeeId`. No perfil `app`, sai em JSON (ECS).
- Histórico: `SELECT * FROM employee_events WHERE employee_id = '<id>';`
- Outbox: `published_at` nulo indica evento ainda pendente.

Configuração (em `application.yaml`): `people.outbox.publish-interval-ms`,
`people.outbox.batch-size` e `people.kafka.retry-interval-ms`.
Detalhes e limites (sem limpeza do outbox, duplicata com várias instâncias)
na [ADR 0014](docs/adr/0014-publicacao-e-consumo-de-eventos.md).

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
