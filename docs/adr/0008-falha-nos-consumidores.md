# 0008 — Falha nos consumidores: retentativas e DLQ

- Status: Aceita
- Data: 2026-12-09

## Contexto
A ADR 0003 define consumidores idempotentes, mas não diz o que acontece
quando um consumidor falha (ex.: banco fora ao gravar `employee_events`, ou
payload que não pode ser lido). O PRD exige que nenhum evento se perca.

## Decisão
- Perfil `app` (Kafka): até 3 tentativas com espera fixa entre elas. Se
  todas falharem, a mensagem vai para o tópico `people.employee.dlq`, com
  a mesma chave (employeeId), e o consumo segue.
- O envio para a DLQ gera log de erro com eventId, type e employeeId,
  sem dados pessoais (ADR 0005).
- Reprocessar a DLQ é manual nesta entrega: como os consumidores são
  idempotentes, a mensagem pode ser republicada no tópico principal.
- Perfil `standalone` (Spring Events): sem retentativa nem DLQ; a falha
  gera só log de erro. O perfil é para execução local, não para produção.

## Alternativas consideradas
- Retentar sem fim: nada vai para a DLQ, mas um evento com defeito trava a
  partição para sempre.
- Logar e seguir: o mais simples, mas o evento se perde sem rastro, contra
  o PRD.
- Retentativa no standalone: mais código para um perfil que não vai para
  produção.

## Consequências
- Um tópico a mais para criar e monitorar.
- Um evento que vai para a DLQ fica fora de ordem em relação aos seguintes
  do mesmo colaborador, até ser reprocessado.
- No standalone, uma falha do consumidor de histórico deixa o evento sem
  linha em `employee_events`.
