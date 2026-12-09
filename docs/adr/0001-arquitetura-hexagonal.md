# 0001 — Arquitetura hexagonal em quatro camadas

- Status: Aceita
- Data: 2026-12-09

## Contexto
O serviço vai crescer com novos módulos, regras e integrações. O enunciado
exige DDD, separação em domain, application, infrastructure e interfaces e
domínio sem framework.

## Decisão
- `domain`: entidades, value objects, serviços de domínio, eventos e ports
  (interfaces de repositório e de publicação). Java puro.
- `application`: casos de uso. Pode usar `@Service` e `@Transactional`;
  recebe e devolve DTOs.
- `infrastructure`: JPA, Flyway, Kafka, outbox, configuração.
- `interfaces`: controllers REST, requests, responses, tratamento de erro.
- Dependências apontam para o domain. Regras verificadas por ArchUnit no build.
- Entidade de domínio e entidade JPA são classes separadas, com mapeamento.

## Alternativas consideradas
- Camadas tradicionais (controller, service, repository): mais rápido, mas
  mistura regra com framework e não atende o enunciado.
- Application sem Spring: mais puro, mas exige configurar transação e beans
  manualmente, custo alto para o prazo sem ganho real.

## Consequências
- Mais classes (entidade + JpaEntity + mapper).
- Domínio testável sem Spring e protegido por teste automático.
- Trocar banco ou mensageria afeta só a infrastructure.
