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
- `domain-event`: 2026-12-10, depois do `EmployeeCreatedEvent` feito à
  mão e aprovado (PR #9), também num PR separado.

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
| 20 | Departamento ou cargo inexistente | Exceção nova `UnprocessableReferenceException` (422, com `field`) e códigos `EMPLOYEE_DEPARTMENT_NOT_FOUND`/`EMPLOYEE_POSITION_NOT_FOUND`; FK traduzida no mesmo 422 | Aceito | Um `code` não muda de status conforme o endpoint | ADR 0012 |
| 21 | Formato do e-mail | Regex pragmática `algo@dominio.tld`, trim, minúsculas, até 254 | Aceito | Quem prova o endereço é o envio, não a regex | spec §1 |
| 22 | `departmentId` que não é UUID | Campo `UUID` na request: `MALFORMED_REQUEST`; ausente: `INVALID_FIELD` | Aceito | Igual ao `{id}` do caminho; formato não é regra de negócio | ADR 0012 |
| 23 | Resposta do colaborador | Ids planos de departamento e cargo | Aceito | Sem join nem acoplamento entre agregados | spec §2 |
| 24 | Ordem da lista e da busca | Por `name_key` (minúsculas) e depois `id` | Aceito | Mesma ordem no PostgreSQL e no H2; paginação estável | spec §2 |
| 25 | `status`, `page` e `size` inválidos | 400 `INVALID_FIELD`, sem ajuste silencioso; `status` sem diferenciar maiúsculas | Aceito | O cliente vê o erro em vez de receber outra página | spec §2 |
| 26 | Fase 4 em dois PRs | Employee agora; outbox, evento e consumidores no seguinte | Aceito | PRs revisáveis; o PLAN já separava os itens | PLAN |
| 27 | Dados pessoais em log de erro | Constraint sem tradução sem a causa original. Ao rodar os testes, o agente achou um segundo vazamento: o Hibernate loga a mensagem do banco, com o e-mail, em toda violação; logger desligado | Aceito (o segundo ponto entrou na mesma decisão) | ADR 0005 valia só no papel para o log do Hibernate | ADR 0013 |
| 28 | Várias instâncias lendo o outbox | Sem trava; duplicata tolerada pelos consumidores (sem confirmação do `SKIP LOCKED` no H2) | Aceito | Duplicar é aceitável, perder não | ADR 0014 |
| 29 | Kafka fora ao publicar | Lote de 100 a cada 1 s; para na primeira falha; timeouts do produtor de 5 a 10 s | Aceito | Mantém a ordem por colaborador | ADR 0014 |
| 30 | Formato da mensagem | Envelope JSON como texto, chave employeeId, mesmo texto no Spring Events | Aceito | Um formato para os dois consumidores | spec §3 |
| 31 | Histórico da criação | `previous_status` nulo, `new_status` = ACTIVE; consulta + constraint para repetidos | Aceito | Sem inventar status anterior | spec §3 |
| 32 | Retentativas e DLQ | 3 no total, 1 s; ilegível direto para a DLQ; tópicos com 3 partições | Aceito | Retentar ilegível não muda o resultado | ADR 0014 |
| 33 | Log estruturado | Pares chave-valor do SLF4J + JSON ECS do Boot no perfil `app` (o agente disse não ter certeza do suporte e conferiu na classe e num teste) | Aceito | Sem dependência nova | ADR 0014 |
| 34 | Teste do Kafka fora | Pausar o container num contexto próprio | Aceito | Prova o comportamento real | `KafkaOutageIntegrationTest` |
| 35 | Teste do consumidor falhando | Mock do consumidor de histórico, contexto próprio | Aceito | Conta as 3 tentativas e lê a DLQ | `ConsumerFailureIntegrationTest` |
| 36 | Limpeza do outbox | Fora desta entrega, como limitação documentada | Aceito | Fora do escopo do enunciado | ADR 0014 |
| 37 | Dois DELETE simultâneos | Trava de linha na leitura (`FOR UPDATE`), regra no domínio | Aceito | Sem migration nem erro novo; teste com 8 pedidos falha sem a trava | ADR 0015 |
| 38 | Data da inativação no colaborador | Não criar; fica no histórico | Aceito | Não inventar campo fora do enunciado | spec §1 |
| 39 | E-mail de inativo | Continua único (409) | Aceito | Liberar mexeria na ADR 0007 sem reativação | spec §1 |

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
- Segundo uso, Employee (PR da fase 4, parte 1):
  - Acertou: o passo 0 parou de novo antes do código; foram oito lacunas
    (422, e-mail, UUID inválido, resposta, ordem, paginação, divisão do PR,
    log). A nota "referência inexistente (422) ainda não tem exceção: pare
    e proponha" funcionou como planejado. Os arquivos por camada seguiram a
    forma do Department e do Position.
  - Faltou:
    1. Listagem paginada: a skill não tem padrão para `PageRequest`,
       `Page`, `PageResult`, `PageResponse`, ordenação estável nem
       `Specification` para filtros opcionais.
    2. Parâmetros de query: não diz que ficam `required = false` no
       controller e que a obrigatoriedade é validada no domínio (ADR 0009).
    3. Referência entre agregados: não orienta o serviço de domínio de
       referências (`EmployeeReferences`), o `existsById` nos ports nem a
       FK traduzida em 422 (ADR 0012).
    4. Dados pessoais: não fala de `toString` nos records com nome ou
       e-mail nem do log do Hibernate (ADR 0013).
    5. Armadilha nova: `UUID.compareTo` do Java ordena diferente do
       PostgreSQL; um teste de ordem falhou por isso.
- Terceira versão (depois do Employee, PR separado): os cinco pontos
  viraram regra na skill:
  - seção "Listagem paginada": `PageRequest`/`Page` no domínio, *Query na
    application, `Specification` com predicados só dos filtros presentes,
    ordem por chave normalizada e id, coluna `*_key` também para ordenar;
  - parâmetros de query sempre `required = false`, validados no domínio;
  - serviço de referências com `existsById`, `UnprocessableReferenceException`
    e `fk_` no mapa do adapter;
  - `toString` sem dados pessoais e teste com `OutputCaptureExtension`
    violando a constraint no adapter;
  - armadilhas: `UUID.compareTo`, logger do Hibernate desligado, 400 sem
    `code` com `required = true`.
  - O passo 0 também passou a citar as ADRs 0005, 0012 e 0013 e a pedir a
    regra de desempate da ordem.
- Versão final:
- Por quê:

### domain-event
- Primeira versão: extraída do `EmployeeCreatedEvent` (PR #9) em
  2026-12-10. Duas tarefas (evento novo, consumidor novo), cada uma com a
  tabela de arquivos apontando para o exemplo; o que não muda por evento;
  testes esperados, incluindo o padrão do sentinela; armadilhas
  (publicar fora do outbox, `@Transactional` no consumidor, perfil do
  `@KafkaListener`, mock em contexto compartilhado, log JSON,
  `UUID.compareTo`).
- Primeiro uso, `EmployeeStatusChangedEvent` (PR da fase 5), junto com o
  quarto uso da `new-use-case`:
  - Acertou: o passo 0 viu que a spec define quando o evento sai e quando
    não sai, e o `data`; o codec, os consumidores e os testes ponta a
    ponta seguiram o exemplo sem mudar outbox, relay nem `KafkaConfig`.
    Nenhum consumidor precisou mudar: o histórico já tratava
    `previousStatus`.
  - Faltou:
    1. Evento de **mudança de estado**: a skill só mostra evento de
       criação (`append` depois do `save`). Não orienta o método de
       transição na entidade (`inactivate()` devolvendo vazio quando nada
       muda) nem a validação "status anterior diferente do novo" no evento.
    2. Concorrência: nada sobre dois pedidos gerarem dois eventos; a trava
       (ADR 0015) foi decidida no passo 0 da fase, não pela skill.
    3. Teste de "não gera evento": a skill só cita o sentinela; contar o
       evento no outbox, que é síncrono, é mais simples e determinístico.
    4. (`new-use-case`) Atualização de registro existente: o `Persistable`
       com `isNew = true` faria INSERT; foi preciso `markNotNew()` antes do
       `saveAndFlush`. E o endpoint DELETE (204 sem corpo) não tem exemplo.
- Segunda versão (depois da fase 5, PR separado), nas duas skills:
  - `domain-event`: transição de estado na entidade (`Optional` vazio
    quando nada muda), evento com estado anterior e novo, leitura com
    trava, teste de concorrência (que precisa falhar sem a trava) e
    "não gera evento" contado no outbox. O `EmployeeStatusChangedEvent`
    virou o segundo exemplo.
  - `new-use-case`: atualização de registro (`update` com `markNotNew`),
    DELETE com 204 e a armadilha do INSERT no lugar do UPDATE.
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
