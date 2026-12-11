# Diário de engenharia com agentes

## 1. Setup
- Ferramentas e modelos, e por que cada um: trabalhei com dois agentes,
  cada um com um papel.
  - Agente de codificação: Claude Code (modelo Claude Opus 5.5) dentro do
    VS Code, com o `gh` para PRs e CI. Ele escreveu código, testes e
    documentação e levantou as lacunas da spec em cada fase.
  - Agente de contexto: Claude Sonnet 5.5. Usei para pensar as
    decisões antes de responder ao agente de codificação: comparar os
    trade-offs que ele trazia, questionar as recomendações e chegar à
    minha escolha.
  - Por que um modelo diferente: quis que a segunda opinião viesse de
    outro modelo, e não de outra instância do mesmo. O mesmo modelo nos
    dois papéis tenderia a repetir o raciocínio e a concordar com as
    próprias recomendações; com outro modelo, as discordâncias apareciam
    e me obrigavam a pensar no porquê de cada escolha. O Sonnet também é
    mais rápido e mais barato, o que combina com o vai e vem de uma
    conversa de decisão, enquanto o Opus ficava com o trabalho mais
    pesado de implementar e manter o padrão em muitos arquivos.
  - Os dois são da mesma família (Claude), então a independência não é
    total: separei também o contexto. O agente de contexto via a spec,
    as ADRs, o enunciado e as pendências levantadas, mas não o código,
    para julgar as decisões pelo problema, e não pela implementação.
- O que foi configurado no agente (contexto, skills, automações, integrações) e por quê:
  - `CLAUDE.md`: as regras que valem em qualquer conversa: onde está a
    fonte da verdade (spec e ADRs), a arquitetura em camadas, convenções
    de nome, testes, Git e, principalmente, "se a spec não cobre, pare e
    pergunte" e "não invente regra de negócio". Ele foi crescendo com o
    projeto: entraram a regra de pacotes (ADR 0010), a de erros (ADR 0009)
    e a do script de rollback de migration, que foi pedido meu.
  - `.claude/settings.json`: o agente roda Gradle e comandos de leitura do
    Git sem pedir; commit, push, PR e `docker compose up/down` pedem minha
    confirmação; e algumas coisas são bloqueadas de vez: ler `.env` e
    segredos, force push, push na main, `git reset --hard`, merge de PR,
    apagar o repositório e acessar a internet por `curl`/`wget`. O merge
    ficou sempre comigo. Depois de uma revisão crítica, o agente também
    deixou de poder editar o próprio `settings.json`, e mudar os arquivos
    de build passou a pedir minha confirmação, porque o `./gradlew`
    liberado sem pergunta, junto com o build editável, era um jeito de
    rodar qualquer coisa (intervenção 7).
  - `docs/decisions.md`: as decisões gerais tomadas antes de qualquer
    código: stack (Java 21, Spring Boot, PostgreSQL com H2 no standalone,
    Kafka com Spring Events como alternativa), arquitetura hexagonal,
    outbox para os eventos, estratégia de testes e cobertura, e quais
    skills o projeto teria. Com isso definido de partida, o agente não
    escolhia stack nem arquitetura por conta própria; o trabalho dele era
    implementar dentro dessas escolhas e apontar quando algo não fechasse.
    As versões exatas das bibliotecas foram conferidas e registradas ali
    na fase 1.
  - Skills: três, `new-use-case`, `domain-event` e `postman-collection`. A regra que eu impus foi
    que skill só nasce depois que o padrão foi feito sem ela e aprovado
    por mim, e que cada uso registra o que faltou (seção 5).

## 2. Divisão do trabalho
| Parte | Skill / agente livre / eu / ambos | Por quê |
|---|---|---|
| PRD, spec e ADRs | ambos | O agente redigiu e levantou as lacunas com trade-offs; eu decidi cada uma |
| Esqueleto do projeto | agente livre, com minha revisão | Trabalho de configuração (Gradle, ArchUnit, Checkstyle, JaCoCo, CI), onde as salvaguardas dizem se ficou certo |
| Department | agente livre, sem skill, com minha revisão | Era o padrão de referência: precisava nascer revisado nas decisões de desenho, que passaram todas por mim, antes de virar skill |
| Position e Employee | skill `new-use-case` | O padrão já estava aprovado; a skill evitava refazer as mesmas escolhas e mostrou o que ainda faltava nela |
| Eventos e outbox | agente livre (criação), depois skill `domain-event` (inativação) | Mesma lógica do Department: primeiro o padrão revisado, depois a skill |
| Docker e CI | agente livre | CI feito no esqueleto; Docker é feito uma vez só e não justifica skill |
| Collection do Postman e evidências | ambos | O agente montou o roteiro de evidência e conferiu cada print; eu rodei a collection e tirei os prints (PR #23) |
| Paridade API × collection | agente livre, com minha revisão, depois skill `postman-collection` | Mesma lógica do Department: a collection foi feita e aprovada antes; a skill saiu dela |

Início, antes das skills: as fases 0 a 2 foram sem skill. Na fase 0 o
agente montou spec, ADRs e plano, e eu respondi uma pendência de cada vez
(unicidade, DLQ, formato de erro, nome do repositório...). Na fase 1 veio
o esqueleto com as salvaguardas já falhando o build. Na fase 2 o
Department foi escrito pelo agente, mas cada decisão de desenho passou por
mim, e foi nesse PR que pedi o script de rollback para toda migration.

Quando cada skill foi criada:
- `new-use-case`: 2026-12-10, depois do Department feito à mão e aprovado
  (PR #3), num PR separado para o histórico mostrar a ordem.
- `domain-event`: 2026-12-10, depois do `EmployeeCreatedEvent` feito à
  mão e aprovado (PR #9), também num PR separado.
- `postman-collection`: 2026-12-11, depois da collection feita, rodada no
  Runner sem falhas e aprovada (PR #23), junto com o teste de paridade
  que a torna obrigatória.

## 3. Decisões
Cada decisão passou por três passos: o agente de codificação levantava
a lacuna com as opções e uma recomendação; eu discutia os trade-offs
com o agente de contexto, que não via o código; e só então eu
respondia.

| # | Decisão | O que o agente sugeriu | O que eu decidi | Por quê | Referência |
|---|---|---|---|---|---|
| 1 | Unicidade ignorando maiúsculas | Nome de departamento e título + nível sem diferenciar maiúsculas, após trim; centro de custo em maiúsculas | No lugar da comparação exata, que deixaria "RH" e "rh" como departamentos diferentes | Evita "RH" e "rh" duplicados; coerente com o e-mail | ADR 0007 |
| 2 | Mecanismo da unicidade no banco | Coluna de chave normalizada com `UNIQUE`, em vez de índice sobre `lower(...)` (o agente não confirmou o suporte do H2) | No lugar do índice sobre `lower(...)`, que exigiria migrations separadas por banco | Mesmo SQL no PostgreSQL e no H2 (ADR 0002) | ADR 0007 |
| 3 | Falha nos consumidores | 3 tentativas + `people.employee.dlq`; standalone só loga | No lugar de retentar sem fim (trava a partição) ou só logar (perde o evento) | Não trava a partição e não perde o evento | ADR 0008 |
| 4 | Exemplo `?department=RH` | Manter nome exato e usar "RH" nos exemplos | Filtro pelo nome exato, sem criar sigla nem apelido de departamento | Segue o enunciado sem inventar regra | spec §2 |
| 5 | `{id}` que não é UUID | 400 problem+json | 400 para `{id}` mal formado, e não 404 | Separa erro do cliente de recurso ausente | spec §2 |
| 6 | `outbox.id` | Igual ao `eventId` | Um id só, sem chave própria no outbox | Um id só para rastrear outbox, Kafka e histórico | spec §3 |
| 7 | Módulos Gradle | Um módulo, camadas pelo ArchUnit | Um módulo, com as camadas garantidas pelo ArchUnit, e não por módulos Gradle separados | Build simples; a skill gera tudo num lugar | ADR 0001 |
| 8 | Checkstyle | Configuração enxuta própria, falhando o build | Só regras com motivo, sem regras de formatação | Só regras com motivo; sem ruído de formatação | `config/checkstyle` |
| 9 | Perfil padrão | `app` (PostgreSQL); `standalone` explícito | Com o `bootRun` dos dois perfis no README | ADR 0002 diz PostgreSQL padrão | README |
| 10 | `Location` sem GET correspondente | Criar `GET /{id}` para os três recursos | `GET /{id}` nos três recursos, para o `Location` não apontar para o vazio | `Location` útil, sem link quebrado | spec §2 |
| 11 | `createdAt` de Department e Position | Definido pelo domínio com `Clock`, exposto na resposta | `createdAt` vem do `Clock` do domínio, não do banco | Mesmo tratamento do Employee; testável | spec §1 |
| 12 | Formato de erro | problem+json com `code` estável; mensagens em inglês | No lugar de URI própria por erro em `type` e de mensagens em português | Cliente decide pelo `code`, não pelo texto | ADR 0009 |
| 13 | Onde validar | Só no domínio, sem Bean Validation na Request | No lugar de Bean Validation na Request além do domínio | Regra num lugar só | ADR 0009 |
| 14 | Constraint violada | Adapter traduz pelo nome da constraint | No lugar de um 409 genérico para qualquer violação, que transformaria FK em 409 | Mesma mensagem do serviço; FK não vira 409 | ADR 0009 |
| 15 | Pacotes | Camada primeiro, recurso depois | No lugar de recurso primeiro (`department.domain`), que exigiria reescrever o ArchUnit | ArchUnit sem mudança | ADR 0010 |
| 16 | Cobertura | `build`: 80% em domain e application (unitários); CI: 80% total | Só unitários no build local, e o total na CI | Build local útil sem Docker | decisions.md |
| 17 | Rollback de migrations | (pedido meu) | Toda migration com script `_rollback_plan` em pasta separada, não executado no merge | Flyway só anda para frente; o plano de volta tem de existir antes de precisar dele | ADR 0011 |
| 18 | Detalhes do rollback | Pasta `db/rollback` fora do classpath; script apaga a versão em `flyway_schema_history`; testes de convenção e de execução | Aprovado no PR #3, no lugar de undo migrations do Flyway (edição paga) e de rollback só descrito no PR | O script fica fora do jar, e os testes garantem que ele existe e funciona | ADR 0011 |
| 19 | Departamento ou cargo inexistente | Exceção nova `UnprocessableReferenceException` (422, com `field`) e códigos `EMPLOYEE_DEPARTMENT_NOT_FOUND`/`EMPLOYEE_POSITION_NOT_FOUND`; FK traduzida no mesmo 422 | No lugar de reusar `DEPARTMENT_NOT_FOUND` com 422 ou de um `REFERENCE_NOT_FOUND` genérico | Um `code` não muda de status conforme o endpoint | ADR 0012 |
| 20 | Formato do e-mail | Regex pragmática `algo@dominio.tld`, trim, minúsculas, até 254 | Regex simples, sem tentar validar o endereço por completo | Quem prova o endereço é o envio, não a regex | spec §1 |
| 21 | `departmentId` que não é UUID | Campo `UUID` na request: `MALFORMED_REQUEST`; ausente: `INVALID_FIELD` | No lugar de receber `departmentId` como texto e converter no domínio | Igual ao `{id}` do caminho; formato não é regra de negócio | ADR 0012 |
| 22 | Resposta do colaborador | Ids planos de departamento e cargo | Só os ids, sem embutir departamento e cargo na resposta | Sem join nem acoplamento entre agregados | spec §2 |
| 23 | Ordem da lista e da busca | Por `name_key` (minúsculas) e depois `id` | Nome normalizado e depois `id` como desempate | Mesma ordem no PostgreSQL e no H2; paginação estável | spec §2 |
| 24 | `status`, `page` e `size` inválidos | 400 `INVALID_FIELD`, sem ajuste silencioso; `status` sem diferenciar maiúsculas | Erro explícito, sem corrigir o parâmetro em silêncio | O cliente vê o erro em vez de receber outra página | spec §2 |
| 25 | Fase 4 em dois PRs | Employee agora; outbox, evento e consumidores no seguinte | Dois PRs na fase 4 | PRs revisáveis; o PLAN já separava os itens | PLAN |
| 26 | Dados pessoais em log de erro | Constraint sem tradução sem a causa original. Ao rodar os testes, o agente achou um segundo vazamento: o Hibernate loga a mensagem do banco, com o e-mail, em toda violação; logger desligado | Estendi a decisão ao segundo vazamento (logger do Hibernate desligado), no lugar de mascarar valores no padrão de log | ADR 0005 valia só no papel para o log do Hibernate | ADR 0013 |
| 27 | Várias instâncias lendo o outbox | Sem trava; duplicata tolerada pelos consumidores (sem confirmação do `SKIP LOCKED` no H2) | No lugar de `SKIP LOCKED`, sem suporte confirmado no H2 | Duplicar é aceitável, perder não | ADR 0014 |
| 28 | Kafka fora ao publicar | Lote de 100 a cada 1 s; para na primeira falha; timeouts do produtor de 5 a 10 s | No lugar de pular o evento que falhou e seguir o lote, que embaralharia a ordem | Mantém a ordem por colaborador | ADR 0014 |
| 29 | Formato da mensagem | Envelope JSON como texto, chave employeeId, mesmo texto no Spring Events | Um envelope só para Kafka e Spring Events | Um formato para os dois consumidores | spec §3 |
| 30 | Histórico da criação | `previous_status` nulo, `new_status` = ACTIVE; consulta + constraint para repetidos | `previous_status` nulo na criação, sem inventar status anterior | Sem inventar status anterior | spec §3 |
| 31 | Retentativas e DLQ | 3 no total, 1 s; ilegível direto para a DLQ; tópicos com 3 partições | No lugar de retentar também a mensagem ilegível | Retentar ilegível não muda o resultado | ADR 0014 |
| 32 | Log estruturado | Pares chave-valor do SLF4J + JSON ECS do Boot no perfil `app` (o agente disse não ter certeza do suporte e conferiu na classe e num teste) | Depois de o agente conferir o suporte na classe e num teste | Sem dependência nova | ADR 0014 |
| 33 | Teste do Kafka fora | Pausar o container num contexto próprio | Kafka pausado de verdade, não simulado | Prova o comportamento real | `KafkaOutageIntegrationTest` |
| 34 | Teste do consumidor falhando | Mock do consumidor de histórico, contexto próprio | Mock num contexto próprio, para não afetar os outros testes | Conta as 3 tentativas e lê a DLQ | `ConsumerFailureIntegrationTest` |
| 35 | Limpeza do outbox | Fora desta entrega, como limitação documentada | Fora desta entrega, no lugar de um job de limpeza | Fora do escopo do enunciado | ADR 0014 |
| 36 | Dois DELETE simultâneos | Trava de linha na leitura (`FOR UPDATE`), regra no domínio | No lugar de trava otimista (pediria migration e erro novo) ou de `UPDATE ... WHERE` (regra no SQL) | Sem migration nem erro novo; teste com 8 pedidos falha sem a trava | ADR 0015 |
| 37 | Data da inativação no colaborador | Não criar; fica no histórico | A data fica só no histórico, sem campo novo no colaborador | Não inventar campo fora do enunciado | spec §1 |
| 38 | E-mail de inativo | Continua único (409) | O e-mail continua único mesmo com o colaborador inativo | Liberar mexeria na ADR 0007 sem reativação | spec §1 |
| 39 | Senha do PostgreSQL no compose | Vem de `.env` fora do Git, sem valor padrão; o compose para sem ela | No lugar de senha padrão no compose ou de PostgreSQL sem senha | Senha no código é proibida; custa um passo antes do `up` | ADR 0016 |
| 40 | Imagem do Kafka no compose | `apache/kafka:4.4.0` (JVM), um nó KRaft | A mesma imagem e versão dos testes | Mesma versão dos testes, imagem padrão | ADR 0016 |
| 41 | Portas expostas | Só a 8080; banco e Kafka na rede interna | No lugar de expor também PostgreSQL e Kafka | Menos portas abertas e um listener só no Kafka | ADR 0016 |
| 42 | Ordem de subida e dados | Healthcheck nos três serviços, app depois dos outros, volume nomeado | Subida em ordem por healthcheck | `up --wait` só termina com tudo pronto | ADR 0016 |
| 43 | Build da imagem | Compila dentro do Docker, jar em camadas, sem root | No lugar de copiar um jar compilado no host | Só Docker na máquina; camadas aceleram rebuild | ADR 0016 |
| 44 | Prova contínua do critério 9 | CI sobe o compose e roda um teste de fumaça | A CI sobe o compose em todo PR | Sem isso, o compose quebra sem ninguém ver | ADR 0016 |
| 45 | Verificação periódica das skills | Três opções: só conferência de referências no build; essa conferência mais um teste real com o agente, rodado à mão; ou o teste real mensal no CI | Só a conferência no build | Sem custo e roda sempre; o teste real fica como evolução | docs/skills/README.md |
| 46 | Autenticação, autorização e correlação | Implementar agora; pôr só um `correlationId` no envelope; ou registrar fora do escopo, com riscos e caminho de evolução | Registrar fora do escopo | O enunciado não pede, e papéis e acesso ao e-mail são regra de negócio que não está na spec | ADR 0017 |
| 47 | Ciclo entre `messaging` e `persistence.outbox` | Mover só o codec; pacote `outbox` com relay, store e publicador, e codec em `envelope`; ou tudo do outbox, inclusive o JPA, num pacote só | Pacote `outbox` e codec em `envelope`, com regra de ciclos no ArchUnit | Quebra o ciclo sem tirar o JPA de `persistence` (ADR 0010); a regra impede a volta | ADR 0018 |
| 48 | Imagem final do Docker com o JDK completo | JRE alpine (Temurin); distroless; JRE próprio com `jlink` | `eclipse-temurin:21-jre-alpine` | 628 MB → 437 MB sem mexer no healthcheck do compose; distroless e `jlink` ficam como evolução | ADR 0019 |
| 49 | Vazão baixa do outbox, um envio síncrono por vez | Envio do lote sem espera, aceitando ordem trocada só na falha; o mesmo com ordem estrita (`max.in.flight=1`); ou só aumentar lote e intervalo | Envio sem espera, marcação em lote e fila sem intervalo; ordem trocada aceita na falha | Mil eventos: 25,5 s → 1,4 s; os consumidores já toleram ordem trocada e repetição | ADR 0020 |
| 50 | Manter a collection do Postman em dia com a API | Eu pedi um hook que chamasse uma skill a cada endpoint novo. O agente mostrou que hook não chama skill, só avisa o agente e só no Claude Code, e propôs teste de paridade no build, skill para a forma da request e hook opcional | Teste de paridade (`/v3/api-docs` × collection) e skill `postman-collection`; sem hook | O teste vale para pessoas e agentes; o agente já roda o build, então o hook só repetiria o aviso | docs/skills/README.md |

## 4. Intervenções (mínimo 5)

### Intervenção 1: perguntas num formato que eu não queria
- O que o agente fez: no começo, levava as decisões em caixas de múltipla
  escolha, uma atrás da outra.
- Como foi detectado: na hora. Eu queria ver o trade-off de cada item
  antes de escolher, e a caixa escondia o raciocínio.
- Como corrigi: recusei a caixa e pedi as pendências em texto, numeradas,
  com o trade-off e uma recomendação em cada.
- O que mudei para que não acontecesse de novo: virou o jeito de trabalhar
  do projeto. Cada fase começa com as lacunas numeradas e eu respondo item
  a item; o passo 0 das duas skills formaliza isso ("pare e pergunte").

### Intervenção 2: migration sem plano de volta
- O que o agente fez: entregou o Department com a migration, mas sem
  nenhum caminho para desfazê-la.
- Como foi detectado: na revisão do PR #3. Flyway Community só anda para
  frente, e eu não queria descobrir isso com produção quebrada.
- Como corrigi: pedi que toda migration tivesse um script de rollback em
  pasta separada, com o mesmo nome mais `_rollback_plan`, sem rodar no
  merge.
- O que mudei para que não acontecesse de novo: ADR 0011, regra no
  `CLAUDE.md`, linha no template de PR e dois testes:
  `MigrationRollbackConventionTest` quebra o build se faltar o script, e
  `MigrationRollbackIntegrationTest` roda os rollbacks no PostgreSQL de
  verdade. Testamos as duas salvaguardas sabotando de propósito.

### Intervenção 3: o agente escrevendo por mim
- O que o agente fez: preencheu a coluna "O que eu decidi" de uma decisão
  que eu ainda não tinha aprovado (decisão 18) e, na descrição do PR #1,
  atribuiu a si mesmo uma proposta (índice sobre `lower(...)`) que ele
  não tinha feito.
- Como foi detectado: lendo o diário e a descrição do PR antes de aprovar.
- Como corrigi: a coluna foi limpa e a descrição do PR corrigida.
- O que mudei para que não acontecesse de novo: a coluna de decisão só é
  preenchida com o que eu disse de fato; quando a decisão é minha, o
  registro diz "pedido meu".

### Intervenção 4: afirmações sem verificação
- O que o agente fez: em dois momentos afirmou coisas que não tinha
  conferido. Na ADR 0015 cravou que o `LOCK_TIMEOUT` padrão do H2 é 1 s;
  antes, um teste esperava um texto de erro que não era o que o Spring
  realmente produz.
- Como foi detectado: nenhum dos dois chegou à main. O texto de erro
  errado fez o teste falhar no build. O número da ADR o próprio agente
  apontou antes do commit, porque a regra do `CLAUDE.md` manda dizer
  quando não há certeza sobre versão ou API, e a correção ficou
  registrada na descrição do PR #11, que li antes do merge.
- Como corrigi: o teste passou a verificar a mensagem real, e o número
  saiu da ADR, que ficou só com o que foi comprovado.
- O que mudei para que não acontecesse de novo: a lição foi que a regra
  precisa estar escrita para o agente se policiar; sem ela, o número
  teria entrado na ADR como fato. A regra ficou no `CLAUDE.md` e passou a
  ser cobrada nas revisões. Nos eventos ela funcionou: o agente avisou
  que não sabia se o log JSON do Spring Boot incluía os campos e conferiu
  na classe e num teste antes de depender disso (decisão 32).

### Intervenção 5: vazamento de e-mail no log
- O que o agente fez: no passo 0 da fase 4 (PR #7), aprovei tirar a
  causa original das violações de constraint desconhecidas, para não
  levar o e-mail ao log (item 8; ADR 0005). Isso fechava só um caminho.
  O Hibernate também loga a mensagem do banco, com o valor da linha, em
  toda violação, e ninguém tinha previsto isso, nem eu nem o agente.
- Como foi detectado: ao fechar o item 8, o agente procurou o e-mail de
  teste na saída dos testes e o encontrou nesse log. A busca nasceu do
  item que eu tinha aprovado e da regra do `CLAUDE.md` de que logs só
  levam ids.
- Como corrigi: o agente propôs desligar o logger e me pediu
  confirmação, e eu estendi a decisão a esse segundo vazamento (decisão
  26). O erro continua chegando ao nosso tratador, que loga só o nome da
  constraint, então desligar o logger não esconde a falha. Entraram
  testes que capturam a saída e falham se o e-mail aparecer, no
  PostgreSQL e no H2. Depois, nas evidências de ponta a ponta (PR #23),
  conferi eu mesmo, com a aplicação rodando no compose, que o log do
  consumidor e o payload do outbox só levam ids (prints 08 e 12).
- O que mudei para que não acontecesse de novo: ADR 0013 e uma armadilha
  na skill `new-use-case`, para ninguém religar esse logger.

### Intervenção 6: a sabotagem que não falhou
- O que o agente fez: escreveu o teste que confere as referências das
  skills e, para provar que funcionava, quebrou uma referência numa skill
  real. O build continuou verde.
- Como foi detectado: o próprio agente, porque a regra do projeto é que
  toda salvaguarda é testada por sabotagem.
- Como corrigi: o Gradle não sabia que o teste lê os arquivos das skills
  e pulava a tarefa. As pastas das skills, das ADRs e dos rollbacks
  passaram a ser entradas dos testes; a sabotagem seguinte fez o build
  falhar.
- O que mudei para que não acontecesse de novo: nada novo; foi a regra da
  sabotagem que pegou. Sem ela, o teste de convenção dos rollbacks também
  teria a mesma falha escondida.

### Intervenção 7: permissões que o agente podia contornar
- O que o agente fez: trabalhou com permissões que ele mesmo podia
  contornar. O `./gradlew` rodava sem pergunta e o `build.gradle.kts` era
  editável, então uma tarefa no build rodava qualquer código, com rede;
  bloquear `curl` e `wget` não impedia nada. O agente também podia editar
  o próprio `settings.json`.
- Como foi detectado: na revisão crítica que pedi depois de fechar o
  plano.
  Eu tinha tratado o `deny` como limite real, sem testar outro caminho.
- Como corrigi: pedi as mudanças ao agente sem commit, para revisar
  antes. Ele bloqueou a edição de `.claude/settings.json` e
  `settings.local.json` (`deny`) e passou a exigir minha confirmação para
  mudar os arquivos de build e do wrapper (`ask`). A regra de `ask` das
  migrations (intervenção 8) eu acrescentei à mão, porque o `deny` já
  valia e o agente não podia mais editar o arquivo. Antes do commit,
  testei numa sessão nova: o pedido para editar o `settings.json` foi
  recusado, e os pedidos para editar o `build.gradle.kts` e uma
  migration pararam para pedir minha confirmação. O `./gradlew` segue
  liberado: o que ele roda só muda com o meu aval.
- O que mudei para que não acontecesse de novo: trato as permissões como
  atrito, não como isolamento; um comando de shell ainda escreve arquivo.
  O que segura de fato está fora do alcance do agente: revisão de todo
  PR, CI obrigatório e o merge comigo. O próximo passo seria um sandbox
  com rede restrita.

### Intervenção 8: regra crítica só no papel
- O que o agente fez: seguiu a regra "nunca edite migration existente",
  mas ela só existia no `CLAUDE.md`. O CI sobe um banco vazio a cada
  execução, então editar a V3 passaria sem erro e só falharia no deploy,
  com erro de checksum do Flyway.
- Como foi detectado: na mesma revisão crítica da intervenção 7.
- Como corrigi: um passo no CI compara o PR com a branch base e falha se
  uma migration existente for alterada, removida ou renomeada. Preferi
  isso a um manifesto de checksums, que quem edita a migration atualiza
  no mesmo PR. Mexer em `db/migration` também passa a pedir minha
  confirmação no `settings.json`.
- O que mudei para que não acontecesse de novo: regra que o agente pode
  quebrar sem perceber precisa de verificação automática, não só de texto
  no `CLAUDE.md` (ADR 0011). O limite registrado: um PR ainda pode tirar o
  passo do `ci.yml`, e isso depende da minha revisão.

### Intervenção 9: commit antes da minha revisão
- O que o agente fez: em três momentos foi direto para o commit depois de
  terminar: o AI_USAGE (10/12), os diagramas (10/12) e a paridade da
  collection com o Postman (11/12).
- Como foi detectado: na hora; o commit pede minha confirmação no
  `settings.json`.
- Como corrigi: recusei os três ("Não faça o commit, quero revisar
  primeiro"). Na paridade, antes de liberar, testei a salvaguarda eu
  mesmo com um endpoint temporário (seção 7).
- O que mudei para que não acontecesse de novo: o commit continua em
  `ask`, e nada vai para o PR sem eu ter lido o diff.

### Intervenção 10: refactor de 32 arquivos sem prova de que nada mudou
- O que o agente fez: entregou a quebra do ciclo entre pacotes (ADR
  0018), com 32 arquivos movidos, validada só pelo build local.
- Como foi detectado: na revisão do diff. Perguntei se mudava alguma
  lógica e se corria risco de quebrar.
- Como corrigi: pedi a prova antes do commit. O agente confirmou que o
  diff só mexia em `package` e `import` e procurou nomes de classe usados
  como texto (logger, cabeçalhos do Kafka). Com o Docker aberto, rodou o
  build, a integração e o compose com o teste de fumaça.
- O que mudei para que não acontecesse de novo: refactor estrutural só
  entra com a integração rodada, não só os unitários.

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
- Quarta versão (depois da fase 5, junto com a `domain-event` v2):
  atualização de registro existente e DELETE (ver a seção da
  `domain-event`).
- Versão final: v4. Arquivos por camada com Department, Position e
  Employee como exemplos, lista fechada, unicidade por campo e por par,
  referência entre agregados (422), listagem paginada, dados pessoais,
  atualização de registro e dez armadilhas reais.
- Por quê: cada recurso trouxe um tipo de problema que o anterior não
  tinha, e cada versão saiu do que faltou de verdade, nunca de
  imaginação. Da segunda versão em diante, o passo 0 foi o que mais
  valeu: a skill parou antes do código em todos os usos e as decisões
  ficaram comigo.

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
- Versão final: v2, a do fim da fase 5. Tem as duas tarefas (evento novo
  e consumidor novo), os dois exemplos (criação e mudança de estado), a
  trava na leitura, o teste de concorrência e o que **não** muda por
  evento.
- Por quê: o primeiro uso mostrou que "evento" não é uma coisa só. Criar e
  mudar estado têm riscos diferentes, e o de mudar estado (dois pedidos
  gerando dois eventos) não aparece em teste comum. Coloquei na skill a
  exigência de que o teste de concorrência falhe sem a trava, porque um
  teste que nunca falha não prova nada.

### postman-collection
- Primeira versão: extraída da collection do PR #23 em 2026-12-11.
  Onde e com que nome (pastas, numeração sem renumerar, status no nome),
  cenário positivo (`runId`, variáveis, Location), cenário negativo (o
  bloco de seis testes do problem+json), formato do arquivo e
  armadilhas. Nasceu junto com o `PostmanCollectionParityTest`, sabotado
  ao criar: um `PUT` sem request e uma request para caminho inexistente
  fizeram o build falhar apontando os dois.
- O que deu errado ao criar, antes do primeiro PR:
  1. O `SkillReferencesTest` reprovou a skill: 13 referências
     conferidas, abaixo do mínimo de 20. Ela cita as requests pelo número
     (`1.5`, `3.27`), e o verificador não sabia conferir isso. Em vez de
     encher a skill de citações para passar, o verificador passou a
     conferir que a request citada existe na collection. Assim,
     renumerar ou remover uma request também quebra a skill no build.
  2. Mesmo assim ficou em 15. A causa: um exemplo com crase dupla
     (uma crase dentro da outra) desalinhou a leitura das crases do resto
     do arquivo, e o verificador passou a ler trechos errados. Reescrevi
     o exemplo sem crase aninhada. O mínimo de 20 existe para isso: sem
     ele, a skill passaria com metade das citações sem conferência.
  3. A primeira versão dava `3.47` como exemplo de "próxima request". O
     verificador novo apontaria isso como request inexistente, e com
     razão; virou texto comum.
- Primeiro uso, no teste manual da paridade: a request do endpoint
  temporário seguiu a convenção (pasta nova no fim, `4.1`, nome com
  status, testes de status e corpo) e o diff ficou só com as linhas novas.
  Não precisou de correção. O passo 0 manda parar quando a spec não cobre
  o endpoint; aqui não se aplicou, porque o endpoint era temporário e o
  comportamento foi definido no pedido. Uso real, com endpoint da spec,
  continua pendente.

## 6. Prompts e skills
- Funcionou 1: "para cada pendência que tiver, me mostre o trade-off;
  sempre atualizando spec e ADR quando necessário e marcando o item no
  PLAN.md". Foi o prompt da fase 0 e virou o contrato do projeto inteiro:
  toda fase começou com a lista de lacunas, e nenhuma regra de negócio
  entrou sem eu ver.
- Funcionou 2: a sequência de prompts com que testei, eu mesmo, a
  paridade entre a API e a collection do Postman, além da sabotagem que o
  agente já tinha feito:
  1. "Agora eu quero que crie um endpoint de teste só para eu rodar
     manualmente o build e testar"
  2. "Agora quero que atualize o arquivo .json do postman com esse novo
     endpoint para eu rodar manualmente dnv e ver que resolveu"
  3. "passou, pode desfazer a alteração no arquivo .json e apagar esse
     endpoint de teste"

  Por que funcionou: o pedido era de verificação, não de implementação,
  e eu rodava o build. Prompts curtos bastaram porque o resto já estava
  no projeto: o teste dizia o que quebrava, e a skill
  `postman-collection` dizia como escrever a request. O agente criou o
  endpoint numa classe separada, marcada como temporária, e confirmou que
  só a paridade falhava antes de me entregar. No passo 2 ele usou a skill
  sem eu pedir, e esse foi o primeiro uso dela. O build falhou apontando
  o endpoint sem request e voltou a passar com a request. No fim, o
  `git status` não mostrava nada do teste.
- Falhou e como foi reescrito: "agora vamos seguir para o próximo item do plan"
  sozinho gerou uma sequência de caixas de múltipla escolha que eu recusei
  (intervenção 1). Reescrevi pedindo as pendências em texto, numeradas,
  com trade-off e recomendação, e o pedido curto passou a funcionar porque
  o formato já estava combinado.

## 7. Verificação
- CI obrigatório na main (ruleset), com build, testes de integração com
  Testcontainers e cobertura mínima de 80%.
- Salvaguardas testadas por sabotagem, não só confiadas: uma violação de
  Checkstyle quebrou o build; um rollback renomeado quebrou o teste de
  convenção; um `DELETE` removido do rollback quebrou o teste de execução;
  a trava da inativação removida fez o teste de concorrência falhar; uma
  referência quebrada numa skill fez o `SkillReferencesTest` falhar; um
  comentário acrescentado na V3 fez o passo "Migrations existentes
  intactas" do CI falhar (ADR 0011).
- Permissões do agente, testadas numa sessão nova: o pedido para editar o
  `settings.json` foi recusado, e o pedido para editar o
  `build.gradle.kts` e uma migration parou para pedir minha confirmação
  (intervenções 7 e 8).
- `ArchitectureRulesTest`: as regras do ArchUnit são testadas contra
  classes que as violam de propósito, para uma regra não parar de
  verificar sem ninguém perceber.
- Dados pessoais: testes que capturam a saída e falham se o e-mail
  aparecer no log, no PostgreSQL e no H2.
- Skills: até a fase 5, um script rodado à mão conferia, a cada versão,
  que todo arquivo e teste citado existia. Na fase 6 isso virou o
  `SkillReferencesTest`, que roda em todo build e falha se uma skill
  citar arquivo, método, teste ou ADR que não existe mais.
- Paridade da collection, conferida à mão além da sabotagem do agente: com
  um endpoint temporário (`GET /api/v1/parity-check`) o `./gradlew build`
  falhou apontando o endpoint sem request; com a request acrescentada na
  collection, voltou a passar. Endpoint e request foram apagados depois.
- Critérios de aceite da spec com teste nomeado no PR (ex.: Kafka pausado
  no meio do teste, consumidor que sempre falha indo para a DLQ).
- Em todo PR li a lógica de domínio e de aplicação, as decisões de
  desenho, os testes de aceite e os pontos de risco. Código repetitivo
  que segue um padrão já aprovado (adapters, mapeamentos, configuração)
  eu li por amostra, porque as salvaguardas (ArchUnit, Checkstyle,
  JaCoCo, testes de convenção) quebram o build se ele sair do padrão. O
  merge é bloqueado para o agente.

## 8. O que eu não deleguei, e por quê
- Regras de negócio e decisões de desenho: as 50 decisões da tabela
  "Decisões" foram todas minhas, mesmo quando segui a recomendação do
  agente. O enunciado é meu problema; o agente propõe, eu decido.
- Merge: bloqueado no `settings.json`. É o último ponto em que eu olho o
  que vai para a main.
- Permissões do agente: o que ele pode, o que pede e o que é proibido.
  O agente não edita as próprias regras, e mudança no build passa por
  mim (intervenção 7).
- Quando uma skill nasce e quando muda: só depois de um padrão aprovado
  ou de um uso real que mostrou o que faltava.
- Regras novas de processo, como o rollback de migration: vieram da minha
  experiência com o que dá errado em produção.

## 9. Números
- Tempo total aproximado: cerca de 17,5 horas, entre 09/12 e 11/12, da
  fase 0 ao ajuste final (PR #24).
  - Medido: 15,4 horas de sessão ativa com o agente de codificação, pela
    data e hora de cada mensagem nos registros locais do Claude Code.
    Intervalos de mais de 30 minutos sem mensagem contam como pausa e
    ficam de fora. Até o fim da fase 6 foram 10,0 horas; as outras 5,4
    vieram depois: a revisão crítica (ADRs 0017 a 0020), a collection do
    Postman com as evidências e o teste de paridade com a skill
    `postman-collection` (PRs #18 a #24).
  - Estimado: umas 2 horas a mais, fora das sessões, revisando PRs e
    conversando com o agente de contexto. O tempo fora das sessões em
    11/12 (prints, Runner do Postman, revisão) não foi medido.
- % estimada de código escrito por agentes: praticamente todo, perto de
  100% do código e da maior parte da documentação. A minha parte foi
  decidir, revisar e corrigir o rumo.
- Custo estimado: cerca de US$ 92 em preço de API, somando os dois
  agentes, da fase 0 ao ajuste final (PR #24).
  - Agente de codificação (Claude Code): cerca de US$ 77, medido. Até o
    fim da fase 6 foram US$ 40,84; o resto veio depois, nos PRs #18 a
    #24.
    - Como calculei: somei os tokens que cada resposta registra nas
      sessões locais (entrada, saída, gravação e leitura de cache) e
      multipliquei pela tabela de preços de cada modelo. Conferi o método
      numa sessão curta, em que o próprio Claude Code registra o custo:
      deu o mesmo valor.
    - Quase tudo é Opus 5.5 (US$ 76,35). O resto são chamadas internas do
      Claude Code em modelos Haiku (US$ 0,42).
    - A maior parte vem da releitura do contexto em cache: 155 milhões de
      tokens lidos do cache, contra 1,02 milhão de tokens gerados.
    - Preços usados, por milhão de tokens: Opus 5.5 a US$ 4 de entrada,
      US$ 20 de saída e US$ 0,20 de leitura de cache; gravação de cache a
      1,25× a entrada (5 minutos) e 2× (1 hora). Haiku 5.5 a US$ 0,10 e
      US$ 0,50; Haiku 4.5 a US$ 1 e US$ 5.
  - Agente de contexto (Sonnet 5.5, no claude.ai): cerca de US$ 15. Seguindo o mesmo modelo de cálculo citado acima.

## 10. O que eu faria diferente
- Combinaria o formato das perguntas logo no primeiro prompt, em vez de
  descobrir no meio da fase 0.
- Colocaria o rollback de migration e o cuidado com dados pessoais em log
  já na fase 0. Os dois apareceram depois, e o segundo só porque o agente
  procurou o e-mail na saída dos testes.
- Pediria a verificação das skills antes da última fase. Até a fase 5 ela
  dependia de eu lembrar de rodar o script, e o teste no build só veio no
  fim.
- Pensaria mais cedo no custo dos testes de integração: cada contexto
  Spring separado sobe containers novos, e a suíte foi ficando mais lenta
  a cada fase.
