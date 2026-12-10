# Kit de Engenharia com Agentes

As skills ficam em `.claude/skills/<nome>/SKILL.md`. Este documento explica
por que cada uma existe. Ele é preenchido conforme as skills são criadas:
primeiro o recurso é feito sem skill, depois o padrão aprovado vira skill.

## Como o kit se organiza

| Camada | Onde | Papel |
|---|---|---|
| Contexto fixo | `CLAUDE.md` | Regras que valem em toda conversa |
| Especificação | `docs/spec.md`, `docs/adr/` | O que fazer e por quê |
| Skills | `.claude/skills/` | Como fazer tarefas que se repetem |
| Salvaguardas | ArchUnit, Checkstyle, JaCoCo, CI | Garantem as regras mesmo se o agente errar |
| Permissões | `.claude/settings.json` | O que o agente pode executar |

## Skills

### new-use-case
- **Problema:** _a preencher após o primeiro recurso (Department)_
- **Por que esse recorte:**
- **Conexões:** ADR 0001, ADR 0007, skill domain-event
- **Como evoluir:**

### domain-event
- **Problema:** _a preencher após o primeiro evento_
- **Por que esse recorte:**
- **Conexões:** ADR 0003, ADR 0005, skill new-use-case
- **Como evoluir:**

## Skills consideradas e não criadas

| Ideia | Por que não virou skill |
|---|---|
| Template de PR | Um arquivo do GitHub (`.github/pull_request_template.md`) aplica sempre, sem depender do agente |
| Regras de código | Valem sempre: ficam no `CLAUDE.md` e são verificadas por Checkstyle e ArchUnit |
| Testes | Testar faz parte de cada skill; separado, viraria passo esquecido |
| Docker | Feito uma vez só; não se repete |
| _a completar_ | |

## Como alguém do time usa o kit
_A preencher com um exemplo real, ex.: adicionar um novo campo ou consumidor._

## Dados que nunca chegam ao modelo
- Dados reais de colaboradores ou clientes (nome, e-mail, CPF, salário).
- Credenciais, tokens, connection strings e arquivos `.env`.
- Dumps de banco, logs de produção e payloads reais de eventos.
- Informação interna do banco que não esteja no enunciado.

Testes e exemplos usam só dados fictícios (`@example.com`).

## Permissões do agente
Definidas em `.claude/settings.json`:
- Pode: rodar Gradle, ler e alterar o código, comandos git de leitura,
  criar branch e preparar commit.
- Pede confirmação: commit, push, abrir PR, subir ou derrubar containers.
- Bloqueado: ler `.env`, force push, push na main, merge de PR, apagar
  repositório, acessar a internet por curl/wget.

## Salvaguardas automáticas
| Salvaguarda | O que impede |
|---|---|
| ArchUnit | domain importar framework; camadas na direção errada |
| Teste das regras do ArchUnit (`ArchitectureRulesTest`) | regra que para de verificar sem ninguém perceber (ex.: pacote renomeado): classes com violação proposital precisam fazer a regra falhar |
| Checkstyle | fugir das convenções de nome, import com `*` ou sem uso, `if` sem chaves, `System.out` e `printStackTrace` no lugar do logger |
| JaCoCo (80%) | código sem teste |
| `MigrationRollbackConventionTest` | migration sem script de rollback em `db/rollback`, ou com nome divergente |
| `MigrationRollbackIntegrationTest` (CI) | rollback que não desfaz a migration ou deixa o histórico do Flyway incoerente |
| CI obrigatório na main | merge com build quebrado |
| Ruleset da main | push direto, force push, PR com conversa aberta |
| Secret scanning + push protection | segredo commitado |

## Como verificar se as skills continuam funcionando
_A definir. Ideia: para cada skill, um pedido fixo de exemplo (ex.: criar um
recurso fictício `Location`) rodado de tempos em tempos numa branch
descartável; o resultado precisa passar no build, no ArchUnit e nos testes._
