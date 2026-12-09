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

## 3. Decisões
| # | Decisão | O que o agente sugeriu | O que eu decidi | Por quê | Referência |
|---|---|---|---|---|---|
| 1 | Unicidade ignorando maiúsculas | Nome de departamento e título + nível sem diferenciar maiúsculas, após trim; centro de custo em maiúsculas | Aceito | Evita "RH" e "rh" duplicados; coerente com o e-mail | ADR 0007 |
| 2 | Mecanismo da unicidade no banco | Coluna de chave normalizada com `UNIQUE`, em vez de índice sobre `lower(...)` (o agente não confirmou o suporte do H2) | Aceito | Mesmo SQL no PostgreSQL e no H2 (ADR 0002) | ADR 0007 |
| 3 | Falha nos consumidores | 3 tentativas + `people.employee.dlq`; standalone só loga | Aceito | Não trava a partição e não perde o evento | ADR 0008 |
| 4 | Exemplo `?department=RH` | Manter nome exato e usar "RH" nos exemplos | Aceito | Segue o enunciado sem inventar regra | spec §2 |
| 5 | `{id}` que não é UUID | 400 problem+json | Aceito | Separa erro do cliente de recurso ausente | spec §2 |
| 6 | `outbox.id` | Igual ao `eventId` | Aceito | Um id só para rastrear outbox, Kafka e histórico | spec §3 |

## 4. Intervenções (mínimo 5)

### Intervenção 1
- O que o agente fez:
- Como foi detectado:
- Como corrigi:
- O que mudei para que não acontecesse de novo:

## 5. Evolução das skills

### new-use-case
- Primeira versão:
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
