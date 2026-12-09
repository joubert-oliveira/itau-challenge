# 0005 — Eventos e logs sem dados pessoais

- Status: Aceita
- Data: 2026-12-09

## Contexto
Eventos ficam guardados no Kafka e podem ser lidos por vários sistemas. Logs
vão para ferramentas com acesso amplo. Nome e e-mail são dados pessoais (LGPD).

## Decisão
- Eventos levam só ids, status e datas.
- Logs levam só ids, tipo de evento e status.
- Quem precisar de dados pessoais consulta a API.

## Alternativas consideradas
- Evento completo (com nome e e-mail): consumidor não precisa chamar a API,
  mas espalha dado pessoal por sistemas que não precisam dele.

## Consequências
- Consumidores que precisam de nome ou e-mail fazem uma chamada extra.
- A regra vale também para o agente de IA: ver `docs/skills/README.md`.
