# Architecture Decision Records

Uma decisão por arquivo: `NNNN-titulo-curto.md`. ADR aceita não é editada;
se a decisão mudar, crie uma nova e marque a antiga como "Substituída por NNNN".

| # | Decisão | Status |
|---|---|---|
| [0001](0001-arquitetura-hexagonal.md) | Arquitetura hexagonal em quatro camadas | Aceita |
| [0002](0002-postgresql-e-h2.md) | PostgreSQL como padrão e H2 no standalone | Aceita |
| [0003](0003-eventos-com-outbox-e-kafka.md) | Eventos com outbox, Kafka e Spring Events | Aceita |
| [0004](0004-delete-como-inativacao.md) | DELETE como inativação lógica | Aceita |
| [0005](0005-eventos-sem-dados-pessoais.md) | Eventos e logs sem dados pessoais | Aceita |
| [0006](0006-unicidade-em-duas-camadas.md) | Unicidade no domínio e no banco | Substituída por 0007 |
| [0007](0007-unicidade-com-chave-normalizada.md) | Unicidade com chave normalizada | Aceita |
| [0008](0008-falha-nos-consumidores.md) | Falha nos consumidores: retentativas e DLQ | Aceita |
| [0009](0009-erros-e-validacao.md) | Erros e validação | Aceita |
| [0010](0010-pacotes-por-camada-e-funcionalidade.md) | Pacotes por camada, depois por funcionalidade | Aceita |
| [0011](0011-rollback-de-migrations.md) | Script de rollback para toda migration | Aceita |
| [0012](0012-referencia-inexistente-422.md) | Referência inexistente responde 422 | Aceita |
| [0013](0013-logs-sem-valores-do-banco.md) | Logs sem valores do banco | Aceita |
| [0014](0014-publicacao-e-consumo-de-eventos.md) | Detalhes da publicação e do consumo de eventos | Aceita |
| [0015](0015-trava-na-inativacao.md) | Trava de linha na inativação | Aceita |
| [0016](0016-execucao-com-docker-compose.md) | Execução com Docker Compose | Aceita |
| [0017](0017-seguranca-e-rastreabilidade-fora-do-escopo.md) | Segurança e rastreabilidade ficam fora desta entrega | Aceita |
| [0018](0018-pacotes-da-infraestrutura-de-eventos.md) | Pacotes da infraestrutura de eventos, sem ciclos | Aceita |
| [0019](0019-imagem-final-com-jre.md) | Imagem final com JRE | Aceita |
| [0020](0020-envio-do-outbox-em-lote.md) | Envio do outbox em lote | Aceita |

## Modelo

```markdown
# NNNN — Título

- Status: Proposta | Aceita | Substituída por NNNN
- Data: AAAA-MM-DD

## Contexto
O problema e as restrições.

## Decisão
O que foi decidido.

## Alternativas consideradas
O que foi descartado e por quê.

## Consequências
O que fica mais fácil, o que fica mais difícil.
```
