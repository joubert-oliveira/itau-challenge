# 0014 — Detalhes da publicação e do consumo de eventos

- Status: Aceita
- Data: 2026-12-10

## Contexto
As ADRs 0003 e 0008 definem o outbox, o Kafka, o Spring Events, as
retentativas e a DLQ, mas deixam em aberto como o publicador se comporta
com o Kafka fora do ar, com mais de uma instância, com mensagens
ilegíveis e com o crescimento da tabela `outbox`.

## Decisão
- **Publicador** (`OutboxRelay`): roda a cada 1 s e lê até 100 pendentes
  por `occurred_at` e `id`. Publica um evento por vez e só o marca como
  publicado depois da confirmação do destino.
- **Falha ao publicar**: o lote para no primeiro erro, e a próxima rodada
  recomeça do mesmo evento. Isso mantém a ordem por colaborador. Para a
  falha aparecer em segundos, o produtor usa `max.block.ms` de 5 s,
  `request.timeout.ms` de 5 s e `delivery.timeout.ms` de 10 s.
- **Várias instâncias**: sem trava no outbox. Duas instâncias podem
  publicar o mesmo evento. Isso vira entrega duplicada, que os
  consumidores já toleram (ADR 0003), e nunca perda.
- **Mensagem**: o valor é o envelope JSON da spec, como texto, e a chave
  é o employeeId. O Spring Events leva o mesmo texto. Os dois
  consumidores leem um formato só.
- **Consumo no Kafka**: são 3 tentativas no total, a primeira mais 2, com
  1 s de espera entre elas, e depois `people.employee.dlq`. A partição da
  DLQ é escolhida pela chave.
- **Mensagem ilegível**: JSON inválido, campo obrigatório faltando, `type`
  desconhecido ou status fora da lista vão direto para a DLQ, sem nova
  tentativa, porque tentar de novo não muda o resultado. Cada grupo de
  consumidores manda a sua cópia, então uma mensagem ilegível aparece uma
  vez por grupo na DLQ.
- **Tópicos**: `people.employee` e `people.employee.dlq` são criados pela
  aplicação, com 3 partições cada.
- **Histórico**: na criação, `previous_status` fica nulo e `new_status`
  recebe o status inicial. Evento repetido é ignorado pela consulta e, se
  duas entregas chegarem juntas, pela constraint `event_id` único. O caso
  de uso não abre transação própria, porque a violação marcaria a
  transação para rollback e o "ignorar" viraria erro.
- **Log estruturado**: no perfil `app`, o log sai em JSON (ECS, do Spring
  Boot), com `eventId`, `eventType` e `employeeId` como campos. No
  standalone, o log sai em texto.
- **Limpeza**: eventos publicados não são apagados nesta entrega.

## Alternativas consideradas
- `SELECT ... FOR UPDATE SKIP LOCKED`: evita a publicação duplicada entre
  instâncias, mas o suporte no H2 não foi confirmado, e o SQL poderia
  divergir entre os perfis.
- Pular o evento que falhou e seguir o lote: publica mais rápido, mas
  embaralha a ordem por colaborador.
- Retentar também a mensagem ilegível: gasta 3 tentativas para chegar ao
  mesmo resultado.
- Job de limpeza do outbox: mais código, fora do escopo do enunciado.

## Consequências
- O atraso entre salvar e publicar é de até cerca de 1 s com o Kafka no
  ar. Com o Kafka fora, cada rodada fica presa até 10 s no primeiro
  evento, e os outros esperam atrás dele.
- A tabela `outbox` cresce sem limite. Para produção, falta uma rotina
  que apague eventos publicados há mais de N dias.
- Com várias instâncias, a mesma mensagem pode chegar mais de uma vez ao
  Kafka; o histórico continua com uma linha por evento.
- A DLQ pode ter duas cópias da mesma mensagem ilegível, uma por grupo.
