# Spec — Serviço de Gente & Gestão

Fonte da verdade do comportamento. Decisões e motivos em `docs/adr/`.

- Base da API: `/api/v1`
- JSON em camelCase; datas em ISO 8601, UTC.
- Erros em `application/problem+json` (RFC 9457).
- Id que não é UUID válido, no caminho ou no corpo, responde 400.

## 1. Modelo

### Department
| Campo | Regra |
|---|---|
| id | UUID gerado no domínio |
| name | obrigatório, até 100 caracteres, guardado como informado, único ignorando maiúsculas |
| costCenterCode | obrigatório, até 20 caracteres alfanuméricos, guardado em maiúsculas, único |
| createdAt | definido pelo serviço, UTC |

### Position
| Campo | Regra |
|---|---|
| id | UUID gerado no domínio |
| title | obrigatório, até 100 caracteres |
| level | obrigatório: `JUNIOR`, `PLENO` ou `SENIOR`; aceito sem diferenciar maiúsculas e sem espaços nas pontas, guardado e devolvido em maiúsculas |
| createdAt | definido pelo serviço, UTC |

O par `title` + `level` é único, com o título comparado ignorando maiúsculas.
O título é guardado como informado. O mesmo título pode existir em níveis
diferentes ("Analista" `JUNIOR` e "Analista" `PLENO`).

### Employee (agregado principal)
| Campo | Regra |
|---|---|
| id | UUID gerado no domínio |
| name | obrigatório, até 150 caracteres |
| email | obrigatório, até 254 caracteres, formato `algo@dominio.tld` sem espaços, único entre todos os colaboradores, guardado em minúsculas |
| departmentId | obrigatório, precisa existir (ADR 0012) |
| positionId | obrigatório, precisa existir (ADR 0012) |
| createdAt | definido pelo serviço, UTC |
| status | `ACTIVE` ao criar, `INACTIVE` após inativação |

Value objects: `Email`, `CostCenterCode`, `EmployeeStatus`, `PositionLevel`.

### Regras do colaborador
1. Nasce sempre `ACTIVE`.
2. Inativação muda o status para `INACTIVE` e registra o evento.
3. Inativar quem já está `INACTIVE` não muda nada e não gera evento (resposta 204).
4. Não existe reativação.
5. Colaborador nunca é apagado do banco.
6. O e-mail de um colaborador inativo continua ocupado: cadastrar outro com
   o mesmo e-mail responde 409.
7. A data da inativação não fica no colaborador; está no histórico
   (`occurred_at` do `EmployeeStatusChangedEvent`).

### Unicidade (ADR 0007)
Verificada por serviço de domínio (mensagem clara ao usuário) e garantida por
constraint no banco (proteção contra concorrência). Violação da constraint
também vira 409.

Campos de texto têm os espaços das pontas removidos antes de validar e
guardar. Texto vazio depois disso é inválido (400).

| Campo | Comparado por |
|---|---|
| Employee.email | valor guardado (minúsculas) |
| Department.costCenterCode | valor guardado (maiúsculas) |
| Department.name | chave em minúsculas (`name_key`) |
| Position.title + level | chave do título em minúsculas (`title_key`) + nível |

## 2. Endpoints

### POST /api/v1/departments
```json
{ "name": "RH", "costCenterCode": "CC1001" }
```
- 201 com o departamento e header `Location` (`/api/v1/departments/{id}`).
- 400 campo inválido. 409 nome ou centro de custo já existe.

Resposta:
```json
{
  "id": "uuid",
  "name": "RH",
  "costCenterCode": "CC1001",
  "createdAt": "2026-12-10T12:00:00Z"
}
```

### GET /api/v1/departments/{id}
- 200 com o departamento (mesmo formato do POST).
- 404 se não existe. 400 se `{id}` não é UUID.

### POST /api/v1/positions
```json
{ "title": "Analista", "level": "PLENO" }
```
- 201 com o cargo e header `Location` (`/api/v1/positions/{id}`).
- 400 campo inválido, inclusive nível fora da lista. 409 mesmo título e
  nível já existem.

Resposta:
```json
{
  "id": "uuid",
  "title": "Analista",
  "level": "PLENO",
  "createdAt": "2026-12-10T12:00:00Z"
}
```

### GET /api/v1/positions/{id}
- 200 com o cargo (mesmo formato do POST). 404 se não existe. 400 se `{id}`
  não é UUID.

### POST /api/v1/employees
```json
{
  "name": "Ana Teste",
  "email": "ana.teste@example.com",
  "departmentId": "uuid",
  "positionId": "uuid"
}
```
- 201 com o colaborador e header `Location` (`/api/v1/employees/{id}`):
```json
{
  "id": "uuid",
  "name": "Ana Teste",
  "email": "ana.teste@example.com",
  "departmentId": "uuid",
  "positionId": "uuid",
  "status": "ACTIVE",
  "createdAt": "2026-12-10T12:00:00Z"
}
```
  Departamento e cargo vêm só pelo id; os detalhes estão nos seus `GET`.
- 400 campo inválido (`INVALID_FIELD`, inclusive `departmentId` ou
  `positionId` ausente) ou id que não é UUID (`MALFORMED_REQUEST`).
- 409 e-mail já existe.
- 422 departamento ou cargo inexistente (UUID válido sem registro), com
  `field` dizendo qual (ADR 0012).
- Gera `EmployeeCreatedEvent`.

### GET /api/v1/employees/{id}
- 200 com o colaborador (mesmo formato do POST), em qualquer status.
- 404 se não existe. 400 se `{id}` não é UUID.

### GET /api/v1/employees
Query: `status` (opcional), `page` (padrão 0), `size` (padrão 20, máximo 100).
- 200 com página ordenada por nome, sem diferenciar maiúsculas, e depois
  por `id`, para a ordem ser estável entre páginas e igual no PostgreSQL e
  no H2.
- `status` aceito sem diferenciar maiúsculas (`active`, `ACTIVE`).
- 400 `INVALID_FIELD` (com `field`) se `status` não for `ACTIVE` ou
  `INACTIVE`, `page` < 0, ou `size` fora de 1 a 100. Não há ajuste
  silencioso. `page` ou `size` que não é número: `MALFORMED_REQUEST`.

### GET /api/v1/employees/search?department=RH
Query: `department` (obrigatório), `status` (opcional), `page`, `size`.
- Compara com o nome do departamento: igual, ignorando maiúsculas e os
  espaços das pontas. Ex.: `department=rh` acha o departamento "RH".
- Traz todos os status, a menos que `status` seja informado.
- Mesma ordem e mesmas regras de `status`, `page` e `size` da listagem.
- 400 `INVALID_FIELD` (`field` = `department`) se `department` faltar,
  vier vazio ou passar de 100 caracteres (o limite do nome).
  Departamento inexistente → página vazia.

### DELETE /api/v1/employees/{id}
- Inativa o colaborador (não apaga).
- 204, sem corpo, também quando já estava inativo. 404 se não existe
  (`EMPLOYEE_NOT_FOUND`). 400 se `{id}` não é UUID.
- Gera `EmployeeStatusChangedEvent` quando o status muda.
- Pedidos simultâneos no mesmo colaborador geram um evento só: a linha é
  lida com trava (ADR 0015).

### Formato de página
```json
{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }
```

### Formato de erro (ADR 0009)
`application/problem+json` (RFC 9457), com `type` igual a `about:blank` e
`title` igual à frase do status HTTP. Mensagens em inglês.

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

- `code`: estável, para o cliente decidir sem ler o texto. Mudar um
  `code` existente é quebra de contrato.
- `field`: só no `INVALID_FIELD` e nos códigos 422, com o nome do campo
  no JSON ou do parâmetro de query.
- Nunca traz nome, e-mail nem detalhe interno (SQL, stack trace).

| code | Status | Quando |
|---|---|---|
| `MALFORMED_REQUEST` | 400 | JSON inválido, tipo errado, id que não é UUID |
| `INVALID_FIELD` | 400 | campo obrigatório vazio, longo demais ou fora do formato |
| `DEPARTMENT_NAME_TAKEN` | 409 | nome de departamento já existe |
| `DEPARTMENT_COST_CENTER_TAKEN` | 409 | centro de custo já existe |
| `DEPARTMENT_NOT_FOUND` | 404 | departamento não existe |
| `POSITION_ALREADY_EXISTS` | 409 | cargo com o mesmo título (ignorando maiúsculas) e nível já existe |
| `POSITION_NOT_FOUND` | 404 | cargo não existe |
| `EMPLOYEE_EMAIL_TAKEN` | 409 | e-mail de colaborador já existe |
| `EMPLOYEE_NOT_FOUND` | 404 | colaborador não existe |
| `EMPLOYEE_DEPARTMENT_NOT_FOUND` | 422 | `departmentId` do colaborador sem registro (ADR 0012) |
| `EMPLOYEE_POSITION_NOT_FOUND` | 422 | `positionId` do colaborador sem registro (ADR 0012) |
| `INTERNAL_ERROR` | 500 | erro inesperado |

Cada recurso novo acrescenta seus códigos nesta tabela.

## 3. Eventos

| Evento | Quando | `data` |
|---|---|---|
| `EmployeeCreatedEvent` | colaborador criado | employeeId, departmentId, positionId, status |
| `EmployeeStatusChangedEvent` | status mudou | employeeId, previousStatus, newStatus |

Envelope:
```json
{
  "eventId": "uuid",
  "type": "EmployeeCreatedEvent",
  "version": 1,
  "occurredAt": "2026-12-10T12:00:00Z",
  "data": {}
}
```
- Sem nome nem e-mail no evento.
- Mudança de formato só adiciona campos; quebra exige nova `version`.
  Consumidores ignoram campos desconhecidos.
- `data` do `EmployeeCreatedEvent`:
  `{ "employeeId": "uuid", "departmentId": "uuid", "positionId": "uuid", "status": "ACTIVE" }`.
- `data` do `EmployeeStatusChangedEvent`:
  `{ "employeeId": "uuid", "previousStatus": "ACTIVE", "newStatus": "INACTIVE" }`.

### Publicação (outbox)
1. O caso de uso salva o colaborador e grava o evento na tabela `outbox`
   na mesma transação. `outbox.id` é o próprio `eventId`.
2. Um publicador agendado (a cada 1 s, lotes de até 100) lê os pendentes
   ordenados por `occurred_at` e depois `id`, entrega o lote inteiro pela
   interface `EventPublisher` e só depois espera as confirmações. Marca
   `published_at`, numa escrita só, nos eventos confirmados antes da
   primeira falha; a partir dela, tudo fica pendente e a próxima rodada
   recomeça do mesmo evento. Com lote cheio, lê o próximo sem esperar o
   intervalo (ADRs 0014 e 0020).
   - Sem falha, a ordem por colaborador se mantém. Com falha, um evento
     posterior do mesmo colaborador pode já ter chegado ao destino e chega
     de novo depois: os consumidores toleram ordem trocada e repetição
     (ADR 0020).
3. Implementações de `EventPublisher`:
   - perfil `app`: Kafka, tópico `people.employee`, chave = employeeId,
     valor = envelope JSON;
   - perfil `standalone`: Spring Events com `@Async`, com o mesmo envelope.
4. Com várias instâncias, um evento pode ser publicado mais de uma vez
   (nunca perdido). Eventos publicados não são apagados (ADR 0014).

### Consumidores
| Consumidor | Grupo Kafka | Faz | Repetição |
|---|---|---|---|
| Log | `people-audit-log` | log estruturado com eventId, eventType, employeeId (JSON ECS no perfil `app`) | logar duas vezes é aceitável |
| Histórico | `people-employee-history` | grava linha em `employee_events`; na criação, `previous_status` nulo e `new_status` = status inicial | `event_id` único: repetido é ignorado |

- A lógica do consumidor fica na aplicação; Kafka e Spring Events são só
  adaptadores de entrada que a chamam.
- Falha (ADR 0008):
  - Kafka: 3 tentativas no total, com 1 s entre elas, depois
    `people.employee.dlq` (mesma chave) e log de erro só com ids.
    Mensagem ilegível (JSON inválido, campo faltando, `type` ou status
    desconhecido) vai direto para a DLQ. Reprocessamento manual (ADR 0014).
  - Spring Events (standalone): só log de erro, sem nova tentativa.

## 4. Tabelas
| Tabela | Colunas principais |
|---|---|
| departments | id, name, name_key (único), cost_center_code (único), created_at |
| positions | id, title, title_key, level, created_at; (title_key, level) único |
| employees | id, name, name_key (ordenação), email (único), department_id (FK), position_id (FK), status, created_at |
| outbox | id (= eventId), aggregate_id, event_type, payload (texto JSON, até 4000), occurred_at, published_at (nulo = pendente) |
| employee_events | id, event_id (único), employee_id, event_type, previous_status, new_status, occurred_at, recorded_at |

Migrations Flyway em `src/main/resources/db/migration`, compatíveis com
PostgreSQL e com H2 em modo PostgreSQL, sem índice sobre expressão
(ADR 0007). Migration aplicada nunca é editada.

Toda migration tem script de rollback em `db/rollback`, com o mesmo nome
mais `_rollback_plan`, que não é executado pelo Flyway (ADR 0011).

## 5. Critérios de aceite
1. Criar colaborador retorna 201 e, após a publicação, existe uma linha em
   `employee_events` com `EmployeeCreatedEvent`.
2. Inativar grava linha com `previousStatus=ACTIVE` e `newStatus=INACTIVE`.
3. Inativar de novo não grava nova linha.
4. E-mail repetido, com maiúsculas diferentes, retorna 409. O mesmo vale
   para nome de departamento, centro de custo e título + nível de cargo.
5. Departamento ou cargo inexistente retorna 422.
6. Com o Kafka fora do ar, o colaborador é salvo e o evento é publicado
   quando o Kafka volta.
7. O mesmo evento entregue duas vezes gera uma única linha no histórico.
8. Uma classe do domain que importe Spring, JPA ou Jackson faz o build falhar.
9. A aplicação sobe com `docker compose up` (com a senha do banco num
   `.env`, ADR 0016) e com o perfil `standalone`.
10. Id que não é UUID retorna 400.
11. Com o consumidor de histórico falhando sempre, a mensagem vai para
    `people.employee.dlq` depois de 3 tentativas.
12. O `Location` devolvido no 201 responde 200 com o recurso criado.
