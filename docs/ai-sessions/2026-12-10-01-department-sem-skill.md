# Department sem skill (fase 2)

**Pessoa:**

> quero seguir para a fase 2

**Agente:**

Primeiro confiro se o PR #2 entrou na main e releio a spec com as mudanças da fase 0.

_Ferramentas: Bash ×1._

**Agente:**

O PR #2 já entrou na main e a main local está em dia. Reli a spec. Na fase 2 o Department é feito à mão e vira o padrão da skill `new-use-case`, então cada escolha aqui se repete em Position e Employee.

Encontrei duas lacunas na spec (itens 1 e 2) e seis decisões de desenho (itens 3 a 8).

## Fase 2 — Department: decisões pendentes

**1. O header `Location` aponta para um recurso que não existe** (lacuna da spec)
A spec pede `Location` no 201, mas não há `GET /departments/{id}`. Quem seguir o link recebe 404.
- **(a) Recomendo:** criar `GET /api/v1/departments/{id}`, e o mesmo para positions e employees nas fases seguintes. É pequeno, só leitura, e deixa o `Location` útil. O custo são endpoints fora da lista do enunciado.
- **(b)** Manter o `Location` sem o GET. Não acrescenta escopo, mas o link quebra, e um avaliador nota.
- **(c)** Tirar o `Location` da spec. É o mais simples, mas foge do padrão REST para o 201.

**2. `created_at` do departamento** (lacuna da spec)
A tabela tem `created_at`, mas o modelo de Department não tem esse campo.
- **Recomendo:** o domínio define `createdAt` com um `Clock` injetado, como já acontece no Employee, e o campo aparece na resposta. Os três agregados ficam iguais e o tempo fica testável. Para isso, o campo entra no modelo de Department e Position na spec.
- **Alternativa:** um `DEFAULT` no banco, sem aparecer no domínio nem na resposta. Dá menos código, mas a regra fica escondida na migration e o tratamento difere do Employee.

**3. Formato do erro e idioma das mensagens**
- **Recomendo:** `problem+json` com `type`, `title`, `status`, `detail` e `instance`, mais um campo `code` legível por máquina (ex.: `DEPARTMENT_NAME_TAKEN`). No 400 entra também `field`. Mensagens em inglês, como o código.
- **Trade-off:** o `code` estável deixa o cliente reagir sem depender do texto da mensagem, mas é um contrato a mais para manter. Mensagens em português combinariam com a documentação, mas a API é consumida por sistemas.

**4. Onde fica a validação de campos**
- **Recomendo:** só no domínio. Os value objects e a entidade validam, e a Request não usa Bean Validation. JSON malformado ou tipo errado vira 400 no tratamento de erros. A regra fica num lugar só, mas o cliente recebe um erro por vez.
- **Alternativa:** Bean Validation na Request e também no domínio. O cliente vê todos os erros de uma vez, mas a regra fica em dois lugares que podem divergir, e a skill teria de manter os dois em sincronia.

**5. Violação da constraint única vira 409 (ADR 0007)**
- **Recomendo:** o adapter JPA usa `saveAndFlush`, captura a exceção do banco e, pelo nome da constraint, lança a mesma exceção de domínio do serviço de unicidade. A mensagem fica igual nos dois caminhos.
- **Alternativa:** um 409 genérico no tratamento de erros. É mais simples, mas transformaria erros de FK, como departamento inexistente no Employee, em 409 quando deveriam ser 422.

**6. Organização dos pacotes**
- **Recomendo:** camada primeiro, depois a funcionalidade. Por exemplo `domain.department`, `application.department`, `infrastructure.persistence.department` e `interfaces.rest.department`, além de `domain.shared` e `interfaces.rest.error`. Segue a ADR 0001 e as regras do ArchUnit já existentes, mas os arquivos de uma funcionalidade ficam espalhados.
- **Alternativa:** funcionalidade primeiro (`department.domain`, …). Agrupa tudo do Department, mas exige reescrever as regras do ArchUnit e uma ADR nova.

**7. Cobertura no build local e no CI** (pendência da fase 1)
- **Recomendo:** o `./gradlew build` exige 80% em `domain` e `application` só com testes unitários, que é a ênfase do enunciado. O CI exige 80% no total, somando a integração. O build local fica útil sem Docker, mas passam a existir duas regras de cobertura.
- **Alternativa:** manter como está. O build local quebraria assim que existisse um adapter coberto só por teste de integração.

**8. Testes da camada HTTP**
- **Recomendo:** `@WebMvcTest` no controller, com o caso de uso simulado, para cobrir códigos, `Location` e formato do erro de forma rápida. Mais um teste de integração de ponta a ponta com PostgreSQL, para o 201 e o 409, incluindo a constraint.
- **Alternativa:** só testes de integração. São reais, mas lentos, e não rodam no `build`.

Responda como da outra vez: "seguir o recomendado" ou a escolha de cada item. Com as respostas, atualizo a spec (itens 1 a 3) e implemento o Department de ponta a ponta numa branch nova.

**Pessoa:**

> 1) Seguir o recomendado
> 2) Seguir o recomendado
> 3) Seguir o recomendado
> 4) Seguir o recomendado
> 5) Seguir o recomendado
> 6) Seguir o recomendado
> 7) Seguir o recomendado
> 8) Seguir o recomendado

**Agente:**

Tudo decidido. Antes de escrever, confiro nos jars os nomes de pacote do Boot 4 e do Spring 7 de que não tenho certeza: `@WebMvcTest`, `@MockitoBean`, `ResponseEntityExceptionHandler` e a exceção de constraint do Hibernate.

_Ferramentas: Bash ×2._

**Agente:**

Os pacotes estão confirmados. Falta conferir as assinaturas dos métodos que vou sobrescrever no `ResponseEntityExceptionHandler` do Spring 7.1:

_Ferramentas: Bash ×1._

**Agente:**

As assinaturas batem. Crio a branch e começo pela documentação: spec e ADRs primeiro, código depois.

_Ferramentas: Bash ×1._

**Agente:**

Atualizo a spec: `createdAt` em Department e Position, os `GET /{id}`, o formato de erro e os códigos.

_Ferramentas: Edit ×7, Bash ×1._

**Agente:**

Coloquei o critério 12 antes do 11. Corrijo a ordem:

_Ferramentas: Edit ×2, Write ×2._

**Agente:**

Agora o código, começando pelo domínio: exceções base e regras de texto comuns.

_Ferramentas: Write ×5._

**Agente:**

Agora o domínio do Department: value objects, entidade, port, serviço de unicidade e fábrica de erros.

_Ferramentas: Write ×6._

**Agente:**

Agora a camada application: comando, resultado e os dois casos de uso.

_Ferramentas: Write ×4._

**Agente:**

Agora a infrastructure: `Clock`, migration, entidade JPA, repositório Spring Data e adapter com a tradução da constraint.

_Ferramentas: Write ×6._

**Agente:**

Agora a camada interfaces: request, response, controller e o tratador de erros.

_Ferramentas: Write ×4._

**Agente:**

Agora as regras de nomenclatura do ArchUnit. As convenções do CLAUDE.md passam a valer em classes reais, então não precisam de `allowEmptyShould`:

_Ferramentas: Edit ×3._

**Agente:**

Agora a cobertura em dois níveis (item 7) no `build.gradle.kts`:

_Ferramentas: Edit ×2, Bash ×1._

**Agente:**

Agora os testes, começando pelo domínio, sem Spring:

_Ferramentas: Write ×4._

**Agente:**

Testes da application, com o port simulado e um relógio fixo:

_Ferramentas: Write ×2._

**Agente:**

Troco o `org.mockito.Mockito.doThrow` escrito por extenso por um import estático, como no resto do código:

_Ferramentas: Edit ×2._

**Agente:**

Teste da camada HTTP com `@WebMvcTest`: códigos, `Location` e formato do erro.

_Ferramentas: Write ×6._

**Agente:**

Rodo o build:

_Ferramentas: Bash ×2._

**Agente:**

O Spring não escreve o campo `type` quando ele é o padrão. Testo se, definindo `about:blank` explicitamente, ele aparece no JSON:

_Ferramentas: Edit ×2, Bash ×1._

**Agente:**

Com `about:blank` definido explicitamente, o campo aparece no JSON. Rodo o build completo:

_Ferramentas: Bash ×1._

**Agente:**

Build verde. Agora a integração com PostgreSQL de verdade, mais a cobertura total como no CI:

_Ferramentas: Bash ×1._

**Agente:**

Os 10 testes de integração passaram, incluindo a tradução das constraints no PostgreSQL. A cobertura total passou, mas vou registrar os números para o PR:

_Ferramentas: Edit ×4, Bash ×3._

**Agente:**

O H2 também traduz as duas constraints corretamente. Agora a documentação: decisions.md, README, CLAUDE.md e PLAN.md.

_Ferramentas: Edit ×6, Bash ×1._

**Agente:**

Por fim, registro as decisões das fases 1 e 2 na seção 3 do AI_USAGE.md, no mesmo formato das anteriores:

_Ferramentas: Bash ×2, Edit ×1._

**Agente:**

Tudo verde. Commit, push e PR:

_Ferramentas: Bash ×3._

**Agente:**

Abri o PR #3. O CI está rodando e aviso quando terminar.

_Ferramentas: Bash ×1._

**Agente:**

A espera falhou: quando ela rodou, o GitHub ainda não tinha criado a execução do CI. Consulto agora direto:

_Ferramentas: Bash ×2._

**Agente:**

O CI do PR #3 está em andamento e o merge fica bloqueado até ele passar. Aviso assim que terminar.

_Ferramentas: Bash ×1._

**Agente:**

O Department está pronto no PR #3, com o CI verde e o merge liberado. O merge fica com você.

**O que o PR entrega**
- **API:** `POST /api/v1/departments` devolve 201 com `Location`, e `GET /api/v1/departments/{id}` lê o recurso criado.
- **Validação e unicidade:**
  - Trim, campo obrigatório e tamanho máximo em todos os campos.
  - Centro de custo alfanumérico e guardado em maiúsculas.
  - Nome e centro de custo únicos sem diferenciar maiúsculas, verificados no domínio e garantidos pelas constraints do banco.
- **Erros:** um tratador único devolve `problem+json` com `code`, como definido na ADR 0009 e na tabela de códigos da spec.
- **Documentação:**
  - spec atualizada: `createdAt` em Department e Position, `GET /{id}` para os três recursos, formato de erro.
  - ADRs novas: 0009 (erros e validação) e 0010 (organização dos pacotes).
  - CLAUDE.md, README (agora com exemplos de chamada), decisions.md, PLAN.md e AI_USAGE.md, com as decisões 7 a 17.

**Verificado**
- 53 testes unitários e 10 de integração passam localmente e no CI.
- A cobertura total é de 98% das linhas.
- O 409 vindo da constraint do banco funciona no PostgreSQL e também no H2, que escreve o nome da constraint de outro jeito.

**Duas falhas que os testes pegaram e já corrigi**
- **`type` sumia do erro:** o Spring omite o campo `type` quando o valor é `about:blank`, e a spec pede o campo. Passei a defini-lo explicitamente.
- **`createdAt` divergente:** `Instant.now()` pode ter nanossegundos, mas o PostgreSQL guarda até microssegundos. O `createdAt` do POST sairia diferente do GET. Resolvi com um relógio em milissegundos na infrastructure, sem levar esse detalhe de banco para o domínio.

**Duas lacunas que deixei de fora deste PR**
- **Erros genéricos do Spring:** 405, 415 e rota inexistente saem em `problem+json`, mas sem `code`. Não inventei códigos que não estão na spec. Se quiser, isso entra na tabela depois.
- **Log de erro inesperado:** ele grava a pilha da exceção. Se a causa for um erro SQL, a mensagem pode trazer valores, como um e-mail, o que contraria a ADR 0005. O risco só fica real com o Employee, e proponho tratar isso na fase 4.

**Próximo passo**
Pelo PLAN e pelo CLAUDE.md, a skill `new-use-case` só pode ser criada depois que você aprovar este padrão. Revise o PR, principalmente a estrutura dos arquivos, já que é ela que vai se repetir em Position e Employee.

Depois que aprovar ou pedir ajustes, eu extraio a skill?

**Pessoa:**

> quero que toda migration que for aplicada, sempre tenha um script de rollback, esse script não será executado ao mergear o PR, ele fica em uma pasta separada, e vai seguir o mesmo padrão de nome, por exemplo:
> 
> Migration original: V1__create_departments.sql
> Migration rollback: V1__create_departments_rollback_plan.sql

**Agente:**

Entendi a regra. Falta um detalhe que você não definiu: a pasta. Vou usar `db/rollback/` na raiz do repositório, fora de `src/main/resources`, por três motivos:
- O Flyway nunca vai achar esses arquivos, nem se alguém mudar `spring.flyway.locations`.
- Eles não entram no jar.
- Quem fizer o rollback roda o script direto do repositório, com `psql`.

Além do arquivo, vou garantir a regra de forma automática, como as outras salvaguardas:
- **Teste de convenção** (no `build`): toda migration precisa de um rollback com o mesmo nome mais `_rollback_plan`, e nenhum rollback pode ficar sem migration.
- **Teste de integração** (no CI): aplica todas as migrations no PostgreSQL, roda os rollbacks em ordem reversa e confere que o banco volta vazio. Depois aplica as migrations de novo, para provar que o rollback deixou o histórico do Flyway coerente.

Esse último ponto exige uma escolha: cada rollback também apaga sua linha em `flyway_schema_history`. Sem isso, o Flyway continuaria achando que a V1 está aplicada e não a recriaria num novo deploy.

Começo pelo script da V1, no PR #3, que ainda está aberto:

_Ferramentas: Bash ×1, Write ×1._

**Agente:**

Agora os dois testes: o de convenção, que roda no `build`, e o de integração, que executa os rollbacks de verdade.

_Ferramentas: Write ×3._

**Agente:**

Deixei no teste de integração um método inútil, criado só para segurar um import. Removo os dois, já que os métodos de teste declaram `throws Exception`:

_Ferramentas: Edit ×2, Bash ×2._

**Agente:**

As duas sabotagens foram pegas, e o script voltou ao original. Agora a documentação da regra: ADR 0011, CLAUDE.md, spec, template de PR e salvaguardas.

_Ferramentas: Edit ×6, Write ×1._

**Agente:**

Inseri as linhas 18 e 19 antes da 17 e marquei a 19 como "Aceito" sem você ter visto os detalhes. Corrijo os dois: a ordem e a coluna, que fica em branco para você decidir.

_Ferramentas: Bash ×2._

**Agente:**

Meu `sed` apagou a linha 17 em vez de movê-la. Recoloco a linha no lugar certo, já com a 19 em branco:

_Ferramentas: Read ×1, Edit ×1, Bash ×1._

**Agente:**

Commit no PR #3 e atualizo o plano de rollback da descrição para citar o script:

_Ferramentas: Bash ×2._

**Agente:**

A regra do rollback já está no PR #3. O CI está rodando e aviso quando terminar.

_Ferramentas: Bash ×1._

**Agente:**

A regra do rollback já vale no PR #3, e o CI do último commit passou

**Como ficou**
- **Script da V1:** `V1__create_departments.sql` tem o rollback `db/rollback/V1__create_departments_rollback_plan.sql`. O Flyway nunca executa esse arquivo: ele é o plano pronto para rodar à mão se a versão precisar ser desfeita.
- **Pasta:** escolhi `db/rollback/` na raiz porque você não definiu uma. Assim os scripts ficam fora do jar e o Flyway não os encontra, nem se alguém mudar a configuração.
- **Histórico do Flyway:** cada script desfaz a migration e também apaga a versão em `flyway_schema_history`. Sem isso, o Flyway continuaria achando que a V1 está aplicada e não a recriaria no próximo deploy.
- **Documentação:** a regra está na `ADR 0011`, no CLAUDE.md, na spec e no template de PR, que agora pede para citar o script no plano de rollback.

**Como a regra é cobrada**
- **No `build`:** um teste exige que cada migration tenha seu rollback com o nome certo e que cada rollback tenha sua migration. Renomeei o script de propósito e o build falhou.
- **No CI, com PostgreSQL real:** um teste aplica todas as migrations e roda os rollbacks da versão mais nova para a mais antiga. Depois confere que o schema voltou vazio e aplica as migrations de novo. Tirei o `DELETE` do histórico de propósito e esse teste falhou.

**Para você revisar**
- **Rollback não devolve dados.** Ele desfaz o schema, mas não recupera o que foi apagado: o da V1 apaga a tabela inteira. A ADR exige que o script avise isso no cabeçalho e que o plano do PR preveja backup.
- **Linha 19 do AI_USAGE.md.** Registrei lá os detalhes que escolhi (pasta, `DELETE` no histórico, testes) e deixei "O que eu decidi" em branco para você preencher.

O PR #3 está pronto para você revisar o padrão do Department e fazer o merge. Depois da sua aprovação, extraio a skill `new-use-case`, que já vai incluir o script de rollback em toda migration nova.

**Pessoa:**

> está aprovado... a criação da skill será feita nesse PR ou eu já mergeio?

**Agente:**

Recomendo fazer o merge agora e criar a skill num PR separado:

- **Registro da ordem:** o enunciado pede prova de uso do kit e o histórico de como as skills evoluíram. Com dois PRs, o histórico mostra o padrão feito à mão e aprovado, e depois a skill extraída dele. Num PR só, as duas coisas se misturam.
- **Referência estável:** a skill vai apontar para os arquivos do Department como exemplo. Depois do merge, eles estão na main e não mudam mais por causa da revisão.
- **Revisão mais focada:** um PR só com a skill é curto, e você revisa a instrução do agente sem misturar com código Java.

Pelo lado contrário, num PR só você economiza uma rodada de CI e um merge. É pouco perto do que se perde em rastreabilidade.

Pode fazer o merge do PR #3. Quando terminar, me avise que eu crio a branch da skill a partir da main atualizada.
