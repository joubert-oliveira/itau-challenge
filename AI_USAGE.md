# Diário de engenharia com agentes

> Preencher durante o trabalho, não no fim. Cada erro do agente vira uma
> linha na seção 4 na hora em que acontecer.

## 1. Setup
- Ferramentas e modelos, e por que cada um:
- O que foi configurado no agente (contexto, skills, automações, integrações) e por quê:
  - `CLAUDE.md`:
  - `.claude/settings.json`:
  - Skills:

## 2. Divisão do trabalho
| Parte | Skill / agente livre / eu / ambos | Por quê |
|---|---|---|
| PRD, spec e ADRs | | |
| Esqueleto do projeto | | |
| Department | | |
| Position e Employee | | |
| Eventos e outbox | | |
| Docker e CI | | |

Início, antes das skills:

Quando cada skill foi criada:
- `new-use-case`: 2026-12-10, depois do Department feito à mão e aprovado
  (PR #3), num PR separado para o histórico mostrar a ordem.

## 3. Decisões
| # | Decisão | O que o agente sugeriu | O que eu decidi | Por quê | Referência |
|---|---|---|---|---|---|
| 1 | Unicidade ignorando maiúsculas | Nome de departamento e título + nível sem diferenciar maiúsculas, após trim; centro de custo em maiúsculas | Aceito | Evita "RH" e "rh" duplicados; coerente com o e-mail | ADR 0007 |
| 2 | Mecanismo da unicidade no banco | Coluna de chave normalizada com `UNIQUE`, em vez de índice sobre `lower(...)` (o agente não confirmou o suporte do H2) | Aceito | Mesmo SQL no PostgreSQL e no H2 (ADR 0002) | ADR 0007 |
| 3 | Falha nos consumidores | 3 tentativas + `people.employee.dlq`; standalone só loga | Aceito | Não trava a partição e não perde o evento | ADR 0008 |
| 4 | Exemplo `?department=RH` | Manter nome exato e usar "RH" nos exemplos | Aceito | Segue o enunciado sem inventar regra | spec §2 |
| 5 | `{id}` que não é UUID | 400 problem+json | Aceito | Separa erro do cliente de recurso ausente | spec §2 |
| 6 | `outbox.id` | Igual ao `eventId` | Aceito | Um id só para rastrear outbox, Kafka e histórico | spec §3 |
| 7 | Como obter o Gradle Wrapper (curl bloqueado) | Eu gerar o zip no start.spring.io e entregar ao agente | Liberar um download pontual: tirar a regra do `settings.json`, baixar e restaurar | | PR #2 |
| 8 | Módulos Gradle | Um módulo, camadas pelo ArchUnit | Aceito | Build simples; a skill gera tudo num lugar | ADR 0001 |
| 9 | Checkstyle | Configuração enxuta própria, falhando o build | Aceito | Só regras com motivo; sem ruído de formatação | `config/checkstyle` |
| 10 | Perfil padrão | `app` (PostgreSQL); `standalone` explícito | Aceito, com `bootRun` dos dois perfis no README | ADR 0002 diz PostgreSQL padrão | README |
| 11 | `Location` sem GET correspondente | Criar `GET /{id}` para os três recursos | Aceito | `Location` útil, sem link quebrado | spec §2 |
| 12 | `createdAt` de Department e Position | Definido pelo domínio com `Clock`, exposto na resposta | Aceito | Mesmo tratamento do Employee; testável | spec §1 |
| 13 | Formato de erro | problem+json com `code` estável; mensagens em inglês | Aceito | Cliente decide pelo `code`, não pelo texto | ADR 0009 |
| 14 | Onde validar | Só no domínio, sem Bean Validation na Request | Aceito | Regra num lugar só | ADR 0009 |
| 15 | Constraint violada | Adapter traduz pelo nome da constraint | Aceito | Mesma mensagem do serviço; FK não vira 409 | ADR 0009 |
| 16 | Pacotes | Camada primeiro, recurso depois | Aceito | ArchUnit sem mudança | ADR 0010 |
| 17 | Cobertura | `build`: 80% em domain e application (unitários); CI: 80% total | Aceito | Build local útil sem Docker | decisions.md |
| 18 | Rollback de migrations | (pedido meu) | Toda migration com script `_rollback_plan` em pasta separada, não executado no merge | | ADR 0011 |
| 19 | Detalhes do rollback | Pasta `db/rollback` fora do classpath; script apaga a versão em `flyway_schema_history`; testes de convenção e de execução | | | ADR 0011 |

## 4. Intervenções (mínimo 5)

### Intervenção 1
- O que o agente fez:
- Como foi detectado:
- Como corrigi:
- O que mudei para que não acontecesse de novo:

## 5. Evolução das skills

### new-use-case
- Primeira versão: extraída do Department (PR #3) em 2026-12-10. Tabelas
  de arquivos por camada apontando para o Department como exemplo, testes
  esperados, verificação e armadilhas (relógio em milissegundos,
  `Persistable`, `saveAndFlush`, nome da constraint em minúsculas, `type`
  do problem+json).
- Primeiro uso, Position (PR da fase 3):
  - Acertou: o passo 0 parou na hora certa. A spec não tinha códigos de
    erro do Position, regra de maiúsculas do `level` nem formato da
    resposta, e as três decisões foram minhas antes de qualquer código. Os
    arquivos saíram na forma do Department; build, ArchUnit, Checkstyle e
    o teste de rollback passaram de primeira.
  - Faltou:
    1. Value object de lista fechada (`PositionLevel`): a skill só descreve
       `record` com `Text.required`. Foi feito um `enum` com `of(String)`.
    2. Unicidade de par (título + nível): a skill só mostra unicidade por
       campo (`nameTaken()`); não orienta o código de erro de um par nem o
       nome da constraint composta.
    3. Constraint `CHECK`: o prefixo `ck_` não está na convenção de nomes.
    4. `*Result` com enum: a skill não diz que o resultado usa `String`
       (`name()`), e não o enum.
    5. `StandaloneProfileTest` cresce um caso por recurso; com o Employee
       vira um arquivo grande.
- Segunda versão (depois do Position, PR separado): os cinco pontos
  viraram regra na skill:
  - `enum` com `of(String)` e a armadilha do `valueOf` (vira 500);
  - um código por campo único, um código para par único;
  - convenção de constraints com par (`uk_<t>_<c1>_<c2>`) e `ck_`, e
    `CHECK` para lista fechada;
  - `*Result` só com tipos simples (`value()`, `name()`);
  - `@StandaloneTest` e um `*RepositoryAdapterH2Test` por recurso, no
    lugar de casos no `StandaloneProfileTest`. Este último também mudou no
    código: os casos de Department e Position saíram dele.
  - O Position passou a ser o segundo exemplo citado pela skill.
- Versão final:
- Por quê:

### domain-event
- Primeira versão:
- Versão final:
- Por quê:

## 6. Prompts e skills
- Funcionou 1:
- Funcionou 2:
- Falhou e como foi reescrito:

## 7. Verificação

## 8. O que eu não deleguei, e por quê

## 9. Números
- Tempo total aproximado:
- % estimada de código escrito por agentes:
- Custo estimado:

## 10. O que eu faria diferente
