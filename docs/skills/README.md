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
Arquivo: [.claude/skills/new-use-case/SKILL.md](../../.claude/skills/new-use-case/SKILL.md)

- **Problema:** um caso de uso completo toca cerca de 15 arquivos de
  produção em quatro camadas, mais migration, script de rollback e uns 8
  testes. Sem a skill, o agente acerta o comportamento, mas erra a forma:
  põe Bean Validation na Request, trata erro no controller, esquece o
  `Persistable` ou o `saveAndFlush`, ou usa índice sobre `lower(...)`. O
  build pega parte disso (ArchUnit, Checkstyle, testes de rollback), mas
  não tudo, e cada erro custa uma rodada de revisão.
- **Por que esse recorte:** um caso de uso, de ponta a ponta. É a unidade
  que se repete (Position, Employee, novos recursos) e a que se revisa num
  PR. Dividir por camada criaria skills que só funcionam juntas, e o agente
  pularia uma. Juntar com eventos (`domain-event`) faria uma skill longa
  demais para algo que só parte dos casos de uso precisa.
- **Como foi feita:** extraída do Department, feito à mão e aprovado no
  PR #3. Ela aponta para os arquivos do Department como exemplo vivo, em
  vez de copiar código: se o padrão mudar no código, o exemplo muda junto.
  A seção "Armadilhas" guarda os erros encontrados ao fazer o Department.
  Depois do primeiro uso (Position, PR #5), ganhou a segunda versão com o
  que faltou: lista fechada, unicidade de par, convenção de constraints e
  testes de H2 por recurso (AI_USAGE.md, seção 5). Depois do segundo uso
  (Employee, PR #7), ganhou a terceira: referência a outro agregado (422),
  listagem paginada, dados pessoais fora de logs e duas armadilhas novas.
  O Employee passou a ser o exemplo desses pontos.
- **Conexões:** ADR 0001 (camadas), 0005 (dados pessoais), 0007
  (unicidade e chave normalizada), 0009 (erros e validação), 0010
  (pacotes), 0011 (rollback), 0012 (referência inexistente), 0013 (logs
  sem valores do banco). Salvaguardas
  que conferem o resultado: ArchUnit, Checkstyle, JaCoCo,
  `MigrationRollback*Test`. A skill `domain-event` complementa quando o
  caso de uso gera evento.
- **Como evoluir:**
  - Cada uso registra no PR o que precisou ser corrigido; erro repetido
    vira regra ou armadilha na skill (AI_USAGE.md, seção 5).
  - Regra que dá para verificar automaticamente sai da skill e vai para o
    ArchUnit, Checkstyle ou um teste. A skill guia; a salvaguarda garante.
  - Mudança de padrão (nova ADR) muda primeiro o Department, depois a
    skill, no mesmo PR.
  - Se o Department deixar de ser o melhor exemplo de algum ponto, aponte
    para o arquivo que for.

### domain-event
Arquivo: [.claude/skills/domain-event/SKILL.md](../../.claude/skills/domain-event/SKILL.md)

- **Problema:** o fluxo de eventos tem muitas peças (outbox, publicador,
  dois publicadores por perfil, envelope, consumidores Kafka e Spring,
  DLQ) e erros que o build não pega: publicar fora do outbox, esquecer o
  Spring Events no standalone, consumidor que não é idempotente,
  `@Transactional` que transforma repetido em erro, dado pessoal no
  `data`. Sem guia, o agente refaz a infraestrutura a cada evento.
- **Por que esse recorte:** a infraestrutura de eventos é feita uma vez
  (PR #9); o que se repete é "um evento novo" e "um consumidor novo". A
  skill cobre só essas duas tarefas e diz explicitamente o que **não**
  muda (outbox, relay, publicadores, `KafkaConfig`). O caso de uso que
  gera o evento continua com a `new-use-case`.
- **Como foi feita:** extraída do `EmployeeCreatedEvent`, feito à mão e
  aprovado no PR #9. Aponta para os arquivos dele como exemplo vivo; as
  armadilhas vêm de erros reais daquele trabalho (sentinela para provar
  idempotência, log JSON, `UUID.compareTo`) e do desenho (transação no
  consumidor, perfil no `@KafkaListener`).
- **Conexões:** ADRs 0003 (outbox), 0005 (dados pessoais), 0008 (falha e
  DLQ), 0013 (logs), 0014 (publicação e consumo); skill `new-use-case`
  para o caso de uso, a migration e o adapter. Salvaguardas: ArchUnit,
  JaCoCo e os testes de falha (`KafkaOutageIntegrationTest`,
  `ConsumerFailureIntegrationTest`), que valem para qualquer evento.
- **Como evoluir:**
  - Primeiro uso: `EmployeeStatusChangedEvent` (fase 5, PR #11). Faltavam
    evento de mudança de estado, concorrência e o teste de "não gera
    evento"; viraram a segunda versão (AI_USAGE.md, seção 5).
  - Evento de outro agregado exige ADR (tópico e mensagem próprios); a
    skill ganha essa parte só depois do primeiro caso real.
  - Regra verificável automaticamente (ex.: evento sem campo com nome
    `name`/`email`) sai da skill e vira teste ou regra do ArchUnit.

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
