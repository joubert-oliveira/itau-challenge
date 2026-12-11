# 0018 — Pacotes da infraestrutura de eventos, sem ciclos

- Status: Aceita
- Data: 2026-12-11

## Contexto
A ADR 0010 organiza os pacotes por camada e depois por recurso, mas não diz
onde ficam o outbox, o envelope e a publicação de eventos. Eles ficaram
divididos entre `infrastructure.messaging` e
`infrastructure.persistence.outbox`, e os dois pacotes dependiam um do
outro:

- `messaging` → `persistence.outbox`: o `OutboxRelay` lia o
  `OutboxStore`, e o `EventPublisher` recebia o `OutboxMessage`, um tipo
  de persistência;
- `persistence.outbox` → `messaging`: o `OutboxRepositoryAdapter` usava o
  `EventEnvelopeCodec` para gravar o envelope.

Uma revisão crítica do código apontou o ciclo. O ArchUnit não pegava: as regras só
olhavam as camadas (ADR 0001), e os dois pacotes estão na mesma.

## Decisão
- Pacotes novos na `infrastructure`:

| Pacote | Contém |
|---|---|
| `infrastructure.outbox` | `OutboxRelay`, `OutboxStore`, `OutboxMessage`, `EventPublisher`, `EventPublishException` |
| `infrastructure.envelope` | `EventEnvelopeCodec`, `InvalidEventException` (o contrato da spec, seção 3) |
| `infrastructure.messaging` | publicadores Kafka e Spring, consumidores, `KafkaTopics`, `OutboxEventPublished` |
| `infrastructure.persistence.outbox` | `OutboxJpaEntity`, `OutboxJpaRepository`, `OutboxRepositoryAdapter` |

- O `outbox` não depende de nenhum outro pacote da `infrastructure`.
  `messaging` e `persistence` dependem de `outbox` e de `envelope`, e
  `config` depende de `messaging` e de `envelope`.
- A parte JPA do outbox fica em `persistence`, como todo JPA (ADR 0010).
  O adapter só implementa o port `OutboxStore`.
- Nova regra do ArchUnit: os pacotes de primeiro nível da `infrastructure`
  não formam ciclo
  (`slices().matching("..infrastructure.(*)..").should().beFreeOfCycles()`).
  O `ArchitectureRulesTest` prova que ela falha com duas classes de exemplo
  em ciclo.
- Esta ADR completa a ADR 0010, que continua valendo.

## Alternativas consideradas
- **Mover só o codec**: quebra o ciclo, mas `messaging` continuaria
  dependendo de `persistence`, e o `EventPublisher` continuaria recebendo
  um tipo de persistência.
- **Tudo do outbox em `infrastructure.outbox`, inclusive o JPA**: junta o
  outbox num lugar só, mas abre exceção à ADR 0010 ("JPA em
  `persistence`") e à regra do ArchUnit que exige `*JpaEntity` em
  `infrastructure.persistence`.
- **Codec dentro de `messaging`**: funciona sem ciclo, mas `persistence`
  passaria a depender de `messaging` só para gravar o envelope, que é o
  contrato, não um detalhe do Kafka.

## Consequências
- A regra impede que o ciclo volte, em qualquer pacote novo de primeiro
  nível da `infrastructure`.
- Ela não olha subpacotes: um ciclo entre `persistence.employee` e
  `persistence.outbox`, por exemplo, não é pego. Hoje não há dependência
  entre eles.
- Os caminhos do codec mudaram na skill `domain-event`.
