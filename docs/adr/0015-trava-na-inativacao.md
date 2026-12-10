# 0015 — Trava de linha na inativação

- Status: Aceita
- Data: 2026-12-10

## Contexto
Inativar quem já está inativo não gera evento (spec, regra 3; ADR 0004).
Com dois `DELETE` simultâneos no mesmo colaborador, as duas transações
leem `ACTIVE`, as duas inativam e saem dois `EmployeeStatusChangedEvent`.
Isso quebra a regra e o critério de aceite 3.

## Decisão
- O caso de uso lê o colaborador com `SELECT ... FOR UPDATE`
  (`@Lock(PESSIMISTIC_WRITE)` em `findByIdForUpdate`) dentro da transação.
- O segundo pedido espera o primeiro terminar, lê `INACTIVE`, e o domínio
  decide que nada mudou: 204, sem evento.
- A regra continua no domínio: `Employee.inactivate()` devolve vazio
  quando nada muda. O banco só serializa o acesso.
- Testes com 8 pedidos simultâneos, no PostgreSQL e no H2, conferem que
  sai um evento só. Sem a trava, o teste falha.

## Alternativas consideradas
- `UPDATE ... WHERE status = 'ACTIVE'` e contar as linhas afetadas: é
  atômico, mas a decisão "mudou ou não" passaria para o SQL.
- Trava otimista (coluna de versão): o segundo pedido falharia e
  precisaria de nova tentativa ou de um erro novo, além de uma migration.
- Nenhuma proteção: evento duplicado no histórico sempre que houver
  pedidos simultâneos.

## Consequências
- Pedidos simultâneos no mesmo colaborador esperam um pelo outro. A
  espera é curta, porque a transação só lê, grava e insere no outbox.
- No H2, a espera é limitada pelo `LOCK_TIMEOUT` padrão do banco; passado
  esse tempo, o pedido falha com 500. Para o uso local do standalone, o
  teste com 8 pedidos simultâneos passa.
- Uma operação nova que mude o colaborador e gere evento deve ler com a
  mesma trava.
