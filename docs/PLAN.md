# Plano

Fase atual e próximos passos. Atualizado ao fim de cada fase.
Comportamento em `docs/spec.md`; motivos em `docs/adr/`.

## Fase atual: concluído

As fases 0 a 6 estão entregues. Próximos passos possíveis, fora do
escopo desta entrega, estão nas ADRs 0014 (limpeza do outbox, várias
instâncias) e 0017 (autenticação, autorização e correlação de ponta a
ponta), e em `docs/skills/README.md` (teste real das skills).

## Fases

### 0. Contexto
- [x] Enunciado, PRD, spec, ADRs 0001–0006, decisões iniciais
- [x] CLAUDE.md, `.claude/settings.json`, template de PR, esqueleto do AI_USAGE.md
- [x] Resolver os itens **(confirmar)** da spec e alinhar com a ADR 0006
  (ADR 0007 substitui a 0006; ADR 0008 trata a DLQ)
- [x] Decidir o exemplo de busca `?department=RH` (exemplos usam o departamento "RH")
- [x] Definir resposta para `{id}` que não é UUID (400) e se `outbox.id` é o `eventId` (é)
- [x] Repositório remoto público, ruleset da main e secret scanning
  (nome `itau-challenge` mantido por decisão; só merge commit; check de CI
  entra na fase 1)

### 1. Esqueleto
- [x] Conferir versões no start.spring.io (Boot, springdoc, ArchUnit, H2)
  (Gradle 9.9.3 e springdoc 3.2.1; ver `docs/decisions.md`)
- [x] Projeto Gradle com perfis `app` (padrão) e `standalone`
- [x] ArchUnit, Checkstyle e JaCoCo (80%) falhando o build
- [x] Tarefa `integrationTest` com Testcontainers
- [x] CI no GitHub Actions como check obrigatório (job `build` no ruleset `main`)

### 2. Department, sem skill
- [x] Caso de uso completo (domain → interfaces), testes e migration
  (POST e GET por id; ADRs 0009 e 0010)
- [x] Extrair a skill `new-use-case` do padrão aprovado (PR #3 aprovado)

### 3. Position, com a skill `new-use-case`
- [x] Usar a skill e registrar o que ela errou (AI_USAGE.md, seção 5)
- [x] Ajustar a skill (AI_USAGE.md, seção 5)

### 4. Employee e EmployeeCreatedEvent
- [x] Criação, listagem e busca com a skill `new-use-case`
  (sem o evento, que entra com o outbox; ADRs 0012 e 0013)
- [x] Outbox, `EventPublisher` (Kafka e Spring Events), consumidores
  (feito à mão, sem skill; ADR 0014)
- [x] Extrair a skill `domain-event`

### 5. Inativação e EmployeeStatusChangedEvent, com a skill `domain-event`
- [x] DELETE como inativação e evento
  (skills `new-use-case` e `domain-event`; ADR 0015)
- [x] Ajustar a skill
  (`domain-event` v2 e `new-use-case` v4)

### 6. Entrega
- [x] Dockerfile e docker-compose
  (ADR 0016; CI sobe o compose e roda um teste de fumaça)
- [x] README, diagrama da arquitetura
  (Mermaid: fluxo geral no README, um diagrama por fluxo em
  `docs/arquitetura.md`)
- [x] Verificação periódica das skills
  (`SkillReferencesTest` no build; teste real com o agente fica como evolução)
- [x] Collection do Postman e evidências de ponta a ponta (PR #23)
- [x] Paridade API × collection no build e skill `postman-collection`
  (extraída da collection aprovada no PR #23)
- [x] AI_USAGE.md e `docs/skills/README.md` completos
  (e sessões em `docs/ai-sessions/`; a seção de verificação das skills
  fecha com o item anterior)
