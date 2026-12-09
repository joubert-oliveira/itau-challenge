# 0003 — Eventos com outbox, Kafka e Spring Events

- Status: Aceita
- Data: 2026-12-09

## Contexto
Criar e inativar colaborador precisa gerar eventos para outros sistemas.
Publicar direto no Kafka dentro do caso de uso pode perder o evento (Kafka
fora) ou publicar algo que não foi salvo (rollback). Também é preciso rodar
sem containers.

## Decisão
- O caso de uso grava o evento na tabela `outbox` na mesma transação.
- Um publicador agendado envia os pendentes pela interface `EventPublisher`.
- Perfil `app`: Kafka, tópico `people.employee`, chave = employeeId.
- Perfil `standalone`: Spring Events com `@Async`.
- A lógica dos consumidores fica na application; Kafka e Spring Events são
  adaptadores que a chamam.
- Consumidores são idempotentes pelo `eventId`.

## Alternativas consideradas
- Só Spring Events: simples, mas não sai do processo e perde eventos em queda.
- Publicar direto no Kafka: risco de inconsistência entre banco e mensagem.
- RabbitMQ: atenderia, mas Kafka é o preferido no enunciado e guarda histórico.
- Debezium (CDC): robusto, mas pesado demais para o escopo.

## Consequências
- Entrega "pelo menos uma vez": consumidores precisam tolerar repetição.
- Pequeno atraso entre salvar e publicar (intervalo do publicador).
- Dois adaptadores de publicação para manter e testar.
