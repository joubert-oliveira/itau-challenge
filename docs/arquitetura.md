# Fluxos da aplicação

Um diagrama de sequência por fluxo. Cada participante mostra a camada e a
classe em que a chamada passa ([ADR 0001](adr/0001-arquitetura-hexagonal.md)).
O fluxo geral, simplificado, está no [README](../README.md#arquitetura).

Vale para todos os fluxos com HTTP: qualquer exceção do domínio sobe sem
tratamento até o `ApiExceptionHandler` (interfaces), que responde em
`problem+json` com um `code` estável ([ADR 0009](adr/0009-erros-e-validacao.md)).

- [Criação de departamento (e de cargo)](#criação-de-departamento-e-de-cargo)
- [Consulta por id](#consulta-por-id)
- [Listagem e busca de colaboradores](#listagem-e-busca-de-colaboradores)
- [Criação de colaborador](#criação-de-colaborador)
- [Inativação de colaborador](#inativação-de-colaborador)
- [Publicação dos eventos](#publicação-dos-eventos)
- [Consumo dos eventos](#consumo-dos-eventos)

## Criação de departamento (e de cargo)

O cargo segue o mesmo caminho, com `PositionController`,
`CreatePositionUseCase` e unicidade do par título + nível.

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>DepartmentController
    participant A as application<br/>CreateDepartmentUseCase
    participant D as domain<br/>Department e value objects
    participant N as infrastructure<br/>DepartmentRepositoryAdapter
    participant DB as PostgreSQL

    C->>I: POST /api/v1/departments
    I->>A: execute(command)
    A->>D: cria DepartmentName e CostCenterCode
    Note over D: valida e normaliza.<br/>Inválido: 400 INVALID_FIELD
    A->>D: DepartmentUniqueness.ensureUnique
    D->>N: existe nome ou centro de custo?
    N->>DB: SELECT
    Note over D: já existe: 409 DEPARTMENT_NAME_TAKEN<br/>ou DEPARTMENT_COST_CENTER_TAKEN
    A->>D: Department.create
    A->>N: save
    N->>DB: INSERT departments
    Note over N,DB: corrida: a constraint única vira o mesmo 409
    A-->>I: DepartmentResult
    I-->>C: 201 Created, com Location
```

## Consulta por id

Igual para departamento, cargo e colaborador.

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>EmployeeController
    participant A as application<br/>GetEmployeeUseCase
    participant N as infrastructure<br/>EmployeeRepositoryAdapter
    participant DB as PostgreSQL

    C->>I: GET /api/v1/employees/{id}
    Note over I: id que não é UUID: 400 MALFORMED_REQUEST
    I->>A: execute(id)
    A->>N: findById
    N->>DB: SELECT
    Note over A: não existe: 404 EMPLOYEE_NOT_FOUND
    A-->>I: EmployeeResult
    I-->>C: 200 OK
```

## Listagem e busca de colaboradores

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>EmployeeController
    participant A as application<br/>ListEmployeesUseCase<br/>SearchEmployeesUseCase
    participant D as domain<br/>PageRequest e EmployeeStatus
    participant N as infrastructure<br/>adapters de colaborador<br/>e departamento
    participant DB as PostgreSQL

    C->>I: GET /api/v1/employees?status=&page=&size=
    I->>A: ListEmployeesUseCase.execute(query)
    A->>D: valida status, page e size
    Note over D: inválido: 400 INVALID_FIELD
    A->>N: find(status, página)
    N->>DB: SELECT ordenado por nome, depois id
    A-->>I: PageResult
    I-->>C: 200 OK, página

    C->>I: GET /api/v1/employees/search?department=RH
    I->>A: SearchEmployeesUseCase.execute(query)
    A->>N: findByName do departamento
    N->>DB: SELECT departments
    Note over A: departamento não existe: página vazia
    A->>N: find(departmentId, status, página)
    N->>DB: SELECT employees
    A-->>I: PageResult
    I-->>C: 200 OK, página
```

## Criação de colaborador

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>EmployeeController
    participant A as application<br/>CreateEmployeeUseCase
    participant D as domain<br/>Employee e regras
    participant N as infrastructure<br/>adapters JPA
    participant DB as PostgreSQL

    C->>I: POST /api/v1/employees
    I->>A: execute(command)
    Note over A,DB: uma transação só
    A->>D: cria EmployeeName e Email
    Note over D: inválido: 400 INVALID_FIELD
    A->>D: EmployeeReferences.ensureExist
    D->>N: departamento e cargo existem?
    N->>DB: SELECT
    Note over D: não existe: 422 EMPLOYEE_DEPARTMENT_NOT_FOUND<br/>ou EMPLOYEE_POSITION_NOT_FOUND
    A->>D: EmployeeUniqueness.ensureUnique(email)
    D->>N: e-mail já usado?
    N->>DB: SELECT
    Note over D: já usado: 409 EMPLOYEE_EMAIL_TAKEN
    A->>D: Employee.create, status ACTIVE
    A->>N: save
    N->>DB: INSERT employees
    A->>N: outbox.append(EmployeeCreatedEvent)
    N->>DB: INSERT outbox
    Note over N,DB: commit: colaborador e evento, ou nenhum dos dois
    A-->>I: EmployeeResult
    I-->>C: 201 Created, com Location
```

O evento é enviado depois, pela [publicação](#publicação-dos-eventos).

## Inativação de colaborador

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant I as interfaces<br/>EmployeeController
    participant A as application<br/>InactivateEmployeeUseCase
    participant D as domain<br/>Employee
    participant N as infrastructure<br/>adapters JPA
    participant DB as PostgreSQL

    C->>I: DELETE /api/v1/employees/{id}
    I->>A: execute(id)
    Note over A,DB: uma transação só
    A->>N: findByIdForUpdate
    N->>DB: SELECT ... FOR UPDATE
    Note over N,DB: trava a linha: um segundo DELETE<br/>espera este terminar (ADR 0015)
    Note over A: não existe: 404 EMPLOYEE_NOT_FOUND
    A->>D: employee.inactivate()
    alt estava ACTIVE
        D-->>A: colaborador INACTIVE
        A->>N: update
        N->>DB: UPDATE employees
        A->>N: outbox.append(EmployeeStatusChangedEvent)
        N->>DB: INSERT outbox
    else já estava INACTIVE
        D-->>A: nada muda
        Note over A: sem gravação e sem evento
    end
    A-->>I: fim
    I-->>C: 204 No Content
```

## Publicação dos eventos

Roda sozinha, sem pedido do cliente ([ADR 0014](adr/0014-publicacao-e-consumo-de-eventos.md),
[ADR 0020](adr/0020-envio-do-outbox-em-lote.md)).

```mermaid
sequenceDiagram
    autonumber
    participant R as infrastructure<br/>OutboxRelay
    participant O as infrastructure<br/>OutboxRepositoryAdapter
    participant DB as PostgreSQL
    participant P as infrastructure<br/>EventPublisher
    participant K as Kafka<br/>people.employee

    loop a cada 1 s (sem esperar, enquanto o lote vier cheio)
        R->>O: pendentes, até 100
        O->>DB: SELECT outbox sem published_at, em ordem
        loop para cada evento do lote
            R->>P: publish, sem esperar
            P->>K: envia, chave employeeId
        end
        K-->>R: confirmações, esperadas na ordem do lote
        R->>O: marca publicados os confirmados antes da primeira falha
        O->>DB: um UPDATE published_at para o lote
    end
    Note over R,K: Falha num evento: ele e os seguintes ficam pendentes<br/>e a próxima rodada recomeça dele (ADR 0020)
```

No perfil `standalone`, o `EventPublisher` é o `SpringEventPublisher`: em
vez do Kafka, publica um evento do Spring, entregue aos mesmos consumidores
dentro da aplicação.

## Consumo dos eventos

Dois consumidores independentes, cada um com o seu grupo no Kafka.

```mermaid
sequenceDiagram
    autonumber
    participant K as Kafka<br/>people.employee
    participant L as infrastructure<br/>AuditLogKafkaConsumer
    participant H as infrastructure<br/>EmployeeHistoryKafkaConsumer
    participant A as application<br/>LogEmployeeEventUseCase<br/>RecordEmployeeHistoryUseCase
    participant N as infrastructure<br/>EmployeeHistoryRepositoryAdapter
    participant DB as PostgreSQL

    par grupo people-audit-log
        K->>L: mensagem
        L->>A: LogEmployeeEventUseCase.execute
        Note over A: log com eventId, eventType e employeeId,<br/>sem nome nem e-mail
    and grupo people-employee-history
        K->>H: mensagem
        H->>A: RecordEmployeeHistoryUseCase.execute
        A->>N: já existe esse eventId?
        N->>DB: SELECT
        Note over A: repetido: ignora
        A->>N: addIfAbsent
        N->>DB: INSERT employee_events
        Note over N,DB: repetido ao mesmo tempo:<br/>a constraint única descarta
    end
    Note over K,DB: consumidor falhando: 3 tentativas com 1 s entre elas,<br/>depois people.employee.dlq. Mensagem ilegível vai direto.
```
