# 0004 — DELETE como inativação lógica

- Status: Aceita
- Data: 2026-12-09

## Contexto
O enunciado pede `DELETE /employees/{id}` e também o evento
`EmployeeStatusChangedEvent` ao inativar. Em um banco, dados de pessoas
precisam de histórico e rastreabilidade.

## Decisão
- `DELETE` muda o status para `INACTIVE`; o registro nunca é apagado.
- Inativar quem já está inativo responde 204 sem gerar evento.
- Não existe reativação nesta entrega.

## Alternativas consideradas
- Apagar o registro: perde histórico e quebra referências.
- Endpoint `PATCH /employees/{id}/deactivate`: mais explícito, mas o enunciado
  exige o `DELETE`.
- Responder 409 ao inativar de novo: mais rígido, sem benefício claro ao cliente.

## Consequências
- Listagens precisam do filtro de status.
- Exclusão definitiva por exigência legal (LGPD) exigirá nova decisão.
