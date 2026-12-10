---
name: domain-event
description: Cria um evento de domínio novo (gravado no outbox e publicado no Kafka/Spring Events) ou um consumidor novo de eventos de colaborador no People Service, no padrão aprovado do EmployeeCreatedEvent. Use ao fazer um caso de uso gerar evento (ex.: EmployeeStatusChangedEvent) ou ao acrescentar um consumidor. Não use para endpoints, entidades ou migrations de recurso (skill new-use-case).
---

# domain-event

Implementa um evento ou um consumidor seguindo o padrão do
`EmployeeCreatedEvent`, aprovado no PR #9. O código dele é o exemplo de
referência para evento de criação; o `EmployeeStatusChangedEvent` (PR #11)
é o exemplo para evento de **mudança de estado**: leia o arquivo correspondente antes de escrever cada um e
mantenha a mesma forma. O caso de uso que gera o evento é feito com a
skill `new-use-case`; esta skill cobre só a parte do evento.

O fluxo já existe e não muda por evento (spec, seção 3; ADRs 0003, 0008,
0014): caso de uso → `EventOutbox` (mesma transação) → `OutboxRelay` →
`EventPublisher` (Kafka no `app`, Spring Events no `standalone`) →
consumidores. Um evento novo só acrescenta peças nesse fluxo.

## 0. Antes de escrever código

1. Leia em `docs/spec.md` a seção 3 (eventos, envelope, consumidores) e a
   regra de negócio que dispara o evento.
2. Pare e pergunte se a spec não diz: quando o evento é gerado (e quando
   **não** é: ex.: inativar quem já está inativo), quais campos vão em
   `data`, ou o que cada consumidor faz com ele.
3. Confira as ADRs: 0003 (outbox), 0005 (sem dados pessoais), 0008 (falha
   e DLQ), 0013 (logs sem valores do banco), 0014 (publicação e consumo).
4. Evento de **outro agregado** (não colaborador) precisa de tópico,
   chave e mensagem próprios: o padrão atual só cobre `people.employee` e
   `EmployeeEventMessage`. Pare e proponha uma ADR antes.
5. `data` só leva ids, status e datas (ADR 0005). Campo com nome, e-mail
   ou outro dado pessoal: pare, mesmo que a spec peça.

## 1. Evento novo

Caminhos relativos a `src/main/java/com/example/people`.

| Arquivo | Exemplo | Regras |
|---|---|---|
| Evento | `domain/employee/EmployeeCreatedEvent.java` | `record` que implementa `domain/shared/DomainEvent`; `public static final String TYPE` com o nome da spec; construtor compacto com `Objects.requireNonNull` em tudo que é obrigatório; fábrica `of(..., Clock clock)` com `UUID.randomUUID()` e `Instant.now(clock)`; `aggregateId()` = employeeId (vira a chave no Kafka); status como enum do domínio |
| Caso de uso | `application/employee/CreateEmployeeUseCase.java` | Recebe o port `EventOutbox` no construtor; chama `outbox.append(Evento.of(...))` **depois** do `save`, no mesmo método `@Transactional`; nunca publica direto no Kafka nem no Spring. Se a regra diz que não há evento num caso (nada mudou), não chame o `append` |
| Transição de estado (evento de mudança) | `domain/employee/Employee.java` (`inactivate`), `domain/employee/EmployeeStatusChangedEvent.java`, `application/employee/InactivateEmployeeUseCase.java` | A entidade decide se muda: método que devolve `Optional<Entidade>` vazio quando nada muda; o caso de uso faz `ifPresent(novo -> { update; append })`. O evento leva o estado anterior e o novo, rejeita os dois iguais e tem fábrica `of(antes, depois, clock)` |
| Concorrência (evento de mudança) | `EmployeeJpaRepository.findByIdForUpdate`, ADR 0015 | Leia com `findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`) dentro da transação: sem a trava, dois pedidos simultâneos leem o mesmo estado e geram dois eventos |
| Envelope (escrita) | `infrastructure/messaging/EventEnvelopeCodec.java`, `write` | Um `case` novo no `switch` com um `record` de `data` próprio (`EmployeeCreatedData`), campos com os nomes da spec, enum como `name()`. Mudança em evento existente só **acrescenta** campos; quebra exige nova `version` (spec) |
| Envelope (leitura) | `EventEnvelopeCodec.read` e `IncomingData` | Um ramo novo por `TYPE`, que monta `EmployeeEventMessage` (`previousStatus`/`newStatus`). Campo novo de `data` entra em `IncomingData`. Campo obrigatório ausente → `InvalidEventException` (vai direto para a DLQ) |
| Spec | `docs/spec.md`, seção 3 | Linha na tabela de eventos e o JSON de `data` |

Nada muda no outbox, no `OutboxRelay`, nos publicadores nem no
`KafkaConfig`: se parecer necessário, pare e pergunte.

## 2. Consumidor novo

| Arquivo | Exemplo | Regras |
|---|---|---|
| Lógica | `application/employee/RecordEmployeeHistoryUseCase.java`, `LogEmployeeEventUseCase.java` | `@Service`, sufixo `UseCase`, método `execute(EmployeeEventMessage)`; a regra fica aqui, não no adaptador. **Idempotente** pelo `eventId`: consulta antes e, se gravar, constraint única no banco e `addIfAbsent` devolvendo `false` no repetido. Sem `@Transactional` quando engole a violação (motivo no Javadoc do exemplo). Logs só com ids, tipo e status |
| Adaptador Kafka | `infrastructure/messaging/EmployeeHistoryKafkaConsumer.java` | `@Component`, `@Profile("app")`, sufixo `Consumer`, público; `@KafkaListener(topics = KafkaTopics.EMPLOYEE, groupId = ...)`; só chama `codec.read` e o caso de uso. Grupo novo como constante em `KafkaTopics` e na tabela de consumidores da spec |
| Adaptador Spring | `infrastructure/messaging/EmployeeEventSpringConsumer.java` | Acrescente uma chamada `run(GRUPO, useCase::execute, event)` no `on(...)`; não crie outro `@EventListener` (a falha de um consumidor não pode impedir os outros) |
| Persistência (se gravar) | `infrastructure/persistence/employee/EmployeeHistoryRepositoryAdapter.java` e `V5__create_employee_events.sql` | Port no domain, adapter com `saveAndFlush`; repetido reconhecido por `ConstraintViolations.violates(e, "uk_...")`. Migration e rollback pela skill `new-use-case` |
| Spec | `docs/spec.md`, seção 3, tabela "Consumidores" | Grupo, o que faz, como trata repetição |

A falha no Kafka já é tratada pelo `KafkaConfig` (3 tentativas, DLQ;
`InvalidEventException` e `InvalidFieldException` sem retentativa). Erro
determinístico novo, que repetir não resolve: acrescente-o em
`addNotRetryableExceptions` e registre numa ADR nova (ADR aceita não se
edita).

## 3. Testes

Caminhos relativos a `src/test/java/com/example/people`.

| Teste | Exemplo | Cobre |
|---|---|---|
| Evento | `domain/employee/EmployeeCreatedEventTest.java` | campos, `TYPE`, `aggregateId`, data do `Clock`, ids diferentes, nulos; `toString` sem dados pessoais |
| Caso de uso que gera | `application/employee/CreateEmployeeUseCaseTest.java` (`appendsCreatedEventWithIdsOnly`, `doesNotAppendEventWhenSaveFails`), `InactivateEmployeeUseCaseTest.java` | `append` com os campos certos; nenhum `append` quando o `save`/`update` falha ou quando a regra diz que não há evento |
| Concorrência | `EmployeeEventsIntegrationTest.concurrentInactivationsGenerateOneEvent`, `EmployeeEventsStandaloneTest.concurrentInactivationsGenerateOneEventInH2`, `infrastructure/messaging/Concurrently.java` | N pedidos simultâneos → um evento no outbox, no PostgreSQL e no H2. Confira que o teste **falha** sem a trava antes de confiar nele |
| Envelope | `infrastructure/messaging/EventEnvelopeCodecTest.java` | JSON igual à spec (`data` com exatamente os campos), ida e volta, campo desconhecido ignorado, ilegível → `InvalidEventException` |
| Consumidor (lógica) | `application/employee/RecordEmployeeHistoryUseCaseTest.java` | grava; repetido pela consulta; repetido pela constraint; valor inválido não grava |
| Consumidor Spring | `infrastructure/messaging/EmployeeEventSpringConsumerTest.java` | entrega a todos; falha de um não para os outros; ilegível só loga |
| Ponta a ponta (app) | `infrastructure/messaging/EmployeeEventsIntegrationTest.java` | `@IntegrationTest` + Awaitility: a ação gera a linha esperada; outbox com `published_at`; log com os campos e sem dados pessoais; repetido com o padrão do **sentinela** (mesma chave, mesma partição). "Não gera evento" se prova contando no `outbox`, que é gravado na transação: determinístico, sem esperar o Kafka (`inactivationIsRecordedOnce`) |
| Ponta a ponta (standalone) | `infrastructure/messaging/EmployeeEventsStandaloneTest.java` | `@StandaloneTest`: o mesmo resultado no H2 |
| Persistência | `EmployeeHistoryRepositoryAdapterIntegrationTest.java`, `EmployeeHistoryRepositoryAdapterH2Test.java` | repetido devolve `false` no PostgreSQL e no H2 |

Não crie contexto Spring novo sem precisar: `@MockitoBean`,
`@TestPropertySource` e pausa de container separam contexto e containers
(cada um custa segundos na suíte). Os testes de falha
(`KafkaOutageIntegrationTest`, `ConsumerFailureIntegrationTest`) valem para
qualquer evento: não os duplique por evento.

## 4. Documentação e verificação

- `docs/spec.md`: evento, `data`, consumidor (seções 3 e 4).
- `README.md`, seção "Eventos": só se mudar o que o usuário vê.
- Decisão nova de desenho → ADR nova.

```bash
./gradlew build
./gradlew integrationTest  # precisa de Docker; no Windows veja "Problemas comuns" no README
```

## 5. Armadilhas já vistas

- Publicar fora do outbox (direto no `KafkaTemplate` ou no
  `ApplicationEventPublisher` dentro do caso de uso) perde o evento se o
  Kafka cair, ou publica algo que sofreu rollback (ADR 0003).
- `@Transactional` no consumidor que ignora repetido: a violação da
  constraint marca a transação para rollback e o commit falha com
  `UnexpectedRollbackException`.
- `@KafkaListener` em perfil errado: sem `@Profile("app")`, o standalone
  tenta conectar no Kafka.
- Teste com mock do consumidor no contexto compartilhado: o mock vale para
  todos os testes daquele contexto. Mock fica em classe própria.
- Contar linhas logo depois de enviar duas mensagens não prova
  idempotência: a segunda pode não ter chegado. Use o sentinela.
- O log do perfil `app` é JSON (ECS): procure `"campo":"valor"`, não o
  texto da mensagem.
- `UUID.compareTo` ordena diferente do PostgreSQL: compare `toString()`.
- Evento de mudança sem trava na leitura: dois pedidos ao mesmo tempo
  viram dois eventos (ADR 0015).

## 6. PR

Branch `feat/<descricao>`, Conventional Commits em português, template
`.github/pull_request_template.md`. Em "Uso de IA", diga que a skill
`domain-event` foi usada e o que precisou ser corrigido (AI_USAGE.md,
seção 5).
