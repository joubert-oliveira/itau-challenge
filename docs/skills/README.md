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

### postman-collection
Arquivo: [.claude/skills/postman-collection/SKILL.md](../../.claude/skills/postman-collection/SKILL.md)

- **Problema:** a collection do Postman é a forma de quem não lê o código
  (avaliador, QA, outro time) conferir a API. Ela envelhece calada: um
  endpoint novo sem request não quebra nada. E escrever uma request boa
  tem convenção que não aparece num exemplo só: numeração por contexto,
  status no nome, `runId` para rodar de novo no mesmo banco, o bloco de
  testes do problem+json em todo negativo e um cenário para cada regra da
  spec.
- **Por que esse recorte:** a garantia de que a collection acompanha a API
  é o `PostmanCollectionParityTest`, porque vale para pessoas e agentes. A
  skill cuida do que o teste não julga: se a request testa a coisa certa.
  Ficou separada da `new-use-case` porque também se usa sem endpoint novo
  (cenário novo num endpoint existente, endpoint removido) e porque a
  convenção é longa demais para um passo de outra skill. A `new-use-case`
  só aponta para ela.
- **Como foi feita:** extraída da collection feita à mão, rodada no Runner
  (381 testes, nenhuma falha) e aprovada no PR #23. Aponta para requests
  reais pelo número (`1.5`, `3.27`) em vez de copiar JSON.
- **Conexões:** spec seção 2 (status e `code` de cada cenário); ADRs 0005
  (dados fictícios), 0007 (unicidade com caixa diferente), 0009 (formato
  de erro), 0012 (422). Os testes de controller da `new-use-case` são a
  lista de cenários a cobrir. Salvaguarda: `PostmanCollectionParityTest`.
- **Como evoluir:**
  - Primeiro uso real: o próximo endpoint. O que faltar vira a segunda
    versão (AI_USAGE.md, seção 5).
  - Hoje o agente não roda a collection; a pessoa roda no Runner. Evolução
    natural: rodar a collection com o Newman no CI, contra o compose que
    o CI já sobe. Aí "a request está certa" também passa a ser verificado,
    e a seção 5 da skill troca o Runner pelo comando.
  - Parâmetro de query novo num endpoint existente não é pego pela
    paridade, que compara verbo e caminho. Se isso acontecer, o teste
    passa a comparar também os parâmetros do OpenAPI.

## Skills consideradas e não criadas

| Ideia | Por que não virou skill |
|---|---|
| Template de PR | Um arquivo do GitHub (`.github/pull_request_template.md`) aplica sempre, sem depender do agente |
| Regras de código | Valem sempre: ficam no `CLAUDE.md` e são verificadas por Checkstyle e ArchUnit |
| Testes | Testar faz parte de cada skill; separado, viraria passo esquecido |
| Docker | Feito uma vez só; não se repete |
| Migration avulsa | Toda migration até aqui nasceu dentro de um caso de uso, e a `new-use-case` já cobre nome, constraints e rollback; `MigrationRollbackConventionTest` e `MigrationRollbackIntegrationTest` pegam o que faltar |
| Escrever ADR | O formato é curto e o índice em `docs/adr/README.md` serve de exemplo. O difícil é a decisão, que é de uma pessoa, não um passo mecânico |
| Revisão de PR | O template e o CI cobrem a forma. Uma skill para o agente revisar o próprio trabalho repetiria o viés de quem escreveu; a revisão fica com uma pessoa |
| Hook que chama a `postman-collection` ao criar endpoint | Um hook não chama skill: só devolve um aviso ao agente, e só dentro do Claude Code, então quem edita à mão passaria direto. Detectar endpoint novo por regex no diff também é frágil (path na classe, constante). O `PostmanCollectionParityTest` já avisa pessoas e agentes no build, que a `new-use-case` manda rodar; o hook só repetiria o aviso |

## Como alguém do time usa o kit
O caminho é o mesmo para qualquer mudança. O exemplo abaixo é real: a
inativação de colaborador com o `EmployeeStatusChangedEvent` (fase 5,
PR #11).

1. **Ler o plano e a spec.** A pessoa abre o Claude Code no repositório.
   O `CLAUDE.md` carrega sozinho as regras do projeto. O pedido aponta
   para o item do `docs/PLAN.md` e para a regra da spec: o DELETE inativa
   o colaborador e gera o `EmployeeStatusChangedEvent` quando o status
   muda.
2. **Escolher as skills.** O agente usa a `new-use-case` para o endpoint
   e o caso de uso, e a `domain-event` para o evento. Se a mudança não se
   encaixa em nenhuma, ele segue a spec e as ADRs sem skill. Ele não cria
   uma skill nova.
3. **Passo 0: lacunas antes do código.** As duas skills mandam parar
   quando a spec não responde. Na fase 5, o agente trouxe, numerados e
   com trade-off: o que fazer com o e-mail de quem foi inativado, se
   guardar a data da inativação, e como evitar que dois DELETE ao mesmo
   tempo gerem dois eventos. A pessoa decidiu cada um. As respostas
   entraram na spec (regras 6 e 7 do colaborador) e numa ADR nova (0015,
   trava na inativação).
4. **Implementar pelo exemplo.** Cada linha das tabelas da skill aponta
   para um arquivo que já existe (Department, Employee,
   `EmployeeCreatedEvent`). O agente lê o exemplo e repete a forma.
5. **Deixar as salvaguardas julgarem.** `./gradlew build` roda ArchUnit,
   Checkstyle, JaCoCo e o teste de convenção do rollback.
   `./gradlew integrationTest` sobe PostgreSQL e Kafka. Na fase 5, o
   teste de concorrência foi sabotado de propósito (leitura sem a trava)
   para provar que ele falha.
6. **Abrir o PR pelo template.** O PR leva o plano de rollback e, em "Uso
   de IA", qual skill foi usada e o que ela errou ou deixou de cobrir. O
   CI precisa passar e o merge é de uma pessoa.
7. **Fechar o ciclo na skill.** O que faltou vira uma nova versão da
   skill, num PR separado (na fase 5: `domain-event` v2 e
   `new-use-case` v4), e entra na seção 5 do `AI_USAGE.md`.

**Um caso que ainda não aconteceu:** outro sistema do banco quer reagir
à inativação. Se for um consumidor novo dentro deste serviço, a
`domain-event` cobre (seção "Consumidor novo"): grupo próprio,
idempotência pelo `eventId`, testes com o sentinela. Se for um evento de
outro agregado (ex.: departamento), a mesma skill manda parar e propor
uma ADR antes, porque tópico e mensagem ainda não existem para isso.

A conversa dessa fase está em
`docs/ai-sessions/2026-12-10-02-inativacao-com-as-duas-skills.md`.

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
| `SkillReferencesTest` | skill que cita arquivo, método, teste ou ADR que não existe mais |
| `PostmanCollectionParityTest` | endpoint do `/v3/api-docs` sem request na collection do Postman, ou request para endpoint removido ou renomeado |
| CI obrigatório na main | merge com build quebrado |
| Ruleset da main | push direto, force push, PR com conversa aberta |
| Secret scanning + push protection | segredo commitado |

## Como verificar se as skills continuam funcionando
Uma skill fica velha quando o código muda e ela continua apontando para o
que não existe mais: um arquivo renomeado, um método removido, um teste
que mudou de nome, uma ADR citada errado. Como as skills ensinam pelo
exemplo, isso faz o agente copiar um padrão que já não está no código.

**O que roda:** `SkillReferencesTest`, no `./gradlew build` e no CI. Ele
lê cada `.claude/skills/*/SKILL.md` e confere:

| Citação na skill | Conferência |
|---|---|
| Arquivo (`domain/department/Department.java`, `db/rollback/...sql`) | existe na raiz, em `src/main/java/com/example/people` ou em `src/test/java/com/example/people`; nome sozinho (`EmployeeName.java`) existe em algum lugar do repositório |
| Método de classe do projeto (`EmployeeController.list`) | a classe tem um método com esse nome. Classes de fora (`UUID`, `Instant`) são ignoradas |
| Nome de teste ou identificador longo (`inactivationIsRecordedOnce`) | aparece no código |
| ADR (`ADR 0015`) | existe em `docs/adr` |
| Request do Postman pelo número (`1.5`) | a collection tem uma request cujo nome começa por esse número; renumerar ou remover a request quebra o build |

Placeholders (`V{n}__verbo_objeto.sql`, `<recurso>`) são ignorados.
Não use crase dupla (uma crase dentro da outra) numa skill: o verificador
emparelha as crases uma a uma, e o resto do arquivo passa a ser lido
desencontrado. Isso aconteceu na `postman-collection`, e o mínimo de
referências pegou.

**Por que confiar nele:**
- O teste também exige um mínimo de 20 referências conferidas por skill.
  Se o formato das tabelas mudar e o verificador deixar de entender a
  skill, ele falha em vez de passar sem conferir nada.
- Um caso de teste com referências quebradas de propósito garante que
  cada tipo de erro é apontado.
- Sabotagem feita ao criar: trocar `EventEnvelopeCodec.read` por `.reed` e
  um nome de arquivo na `domain-event` fez o build falhar apontando os
  dois.
- O `build.gradle.kts` declara `.claude/skills`, `docs/adr` e
  `db/rollback` como entradas dos testes. Sem isso, mudar só a skill
  deixava a tarefa "em dia" e o teste nem rodava.

**O que ele não pega:** a skill estar atualizada, mas levar o agente a um
resultado errado. Para isso, a evolução prevista é um teste real: pedir ao
agente uma tarefa fixa numa cópia descartável do projeto (ex.: um recurso
fictício `Location`) e conferir se o resultado passa no build, e se o
passo 0 para quando falta informação. Ficou fora desta entrega por custo:
cada execução gasta tokens. Hoje esse papel é cumprido pelo registro de
cada uso real no `AI_USAGE.md`, seção 5.
