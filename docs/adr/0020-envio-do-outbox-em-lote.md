# 0020 — Envio do outbox em lote

- Status: Aceita
- Data: 2026-12-11

## Contexto
A ADR 0014 definiu que o `OutboxRelay` publica um evento por vez: envia,
espera a confirmação do Kafka (`.get()`), grava `published_at` e só então
passa ao próximo. Uma revisão crítica do código apontou a vazão baixa. Havia dois
limites:

1. **Uma ida e volta por evento**: a espera pela confirmação do Kafka mais
   um `UPDATE` no banco, para cada evento.
2. **Teto fixo**: um lote de até 100 por rodada e 1 s entre as rodadas, ou
   seja, no máximo cerca de 100 eventos por segundo, mesmo com envio
   instantâneo.

Medido com PostgreSQL e Kafka reais (Testcontainers), mil eventos
pendentes levavam **25,5 s** para sair.

## Decisão
- **Envio sem espera**: `EventPublisher.publish` devolve um
  `CompletableFuture`. O relay entrega o lote inteiro e só depois espera as
  confirmações, na ordem do lote. O produtor do Kafka agrupa as mensagens
  por partição.
- **Para de entregar num envio que já volta com falha**: com o Kafka fora
  do ar, cada envio fica até 5 s preso no `max.block.ms` (ADR 0014);
  insistir no resto do lote multiplicaria essa espera.
- **Uma escrita por lote**: `published_at` é gravado num único
  `UPDATE ... WHERE id IN (...)`, só nos eventos confirmados antes da
  primeira falha. Daí em diante, tudo fica pendente e a próxima rodada
  recomeça do mesmo evento, como antes.
- **Fila sem espera**: se o lote vem cheio, o relay lê o próximo na hora,
  até 50 lotes por execução; só espera o intervalo de 1 s quando o outbox
  esvazia. O limite deixa o desligamento da aplicação acontecer sem esperar
  uma fila inteira.
- **Ordem**: sem falha, a ordem por colaborador se mantém (mesma chave,
  mesma partição). Com falha no meio do lote, um evento posterior do mesmo
  colaborador pode já ter sido aceito pelo Kafka; ele continua pendente e é
  enviado de novo na próxima rodada. O consumidor pode ver o evento 2, o 1
  e o 2 de novo. Isso substitui a promessa da ADR 0014 de manter a ordem
  também na falha.
- Resultado medido, no mesmo teste: mil eventos em cerca de **1,4 s**.

## Alternativas consideradas
- **Ordem estrita na falha**, com `max.in.flight.requests.per.connection=1`:
  menos vazão, e não ficou provado que garantiria a ordem quando um lote
  expira no produtor. Os consumidores já toleram a troca: os dois descartam
  repetidos pelo `eventId`, e cada linha do histórico guarda o próprio
  `occurred_at`.
- **Só aumentar o lote ou diminuir o intervalo**: mexe no teto, mas não na
  espera de uma confirmação por evento.
- **Ajuste fino do produtor** (`linger.ms`, `batch.size`): sem medição
  que mostre a necessidade, fica como está.

## Consequências
- Mil eventos pendentes saem em cerca de 1,4 s, em vez de 25,5 s. O
  `OutboxRelayIntegrationTest` falha se voltarem a levar mais de 5 s.
- Numa falha no meio do lote, o Kafka recebe cópias de eventos que vieram
  depois dela. É entrega duplicada, que a ADR 0003 já prevê.
- Uma falha num evento ainda segura os que vêm depois dele, de todos os
  colaboradores: isso continua como na ADR 0014.
- No log de falha, o campo `error` passa a trazer a causa (ex.:
  `RecordTooLargeException`), em vez de `EventPublishException`.
