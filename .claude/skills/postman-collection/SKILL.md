---
name: postman-collection
description: Acrescenta ou atualiza requests na collection do Postman do People Service (postman/people-service.postman_collection.json), no padrão aprovado da collection atual, com cenários positivos e negativos e testes em cada request. Use ao criar, mudar ou remover um endpoint, ao acrescentar um cenário a um endpoint existente, ou quando o PostmanCollectionParityTest falhar. Não use para criar o endpoint em si (skill new-use-case).
---

# postman-collection

Mantém `postman/people-service.postman_collection.json` em dia com a API.
A collection atual, aprovada no PR #23 e rodada inteira no Runner (381
testes, nenhuma falha), é o exemplo de referência: antes de escrever uma
request, leia uma parecida na collection e repita a forma.

Quem garante que a collection não fica para trás é o
`PostmanCollectionParityTest`, no `./gradlew build`. Ele compara o
`/v3/api-docs` com a collection e falha em dois casos:

- `everyApiEndpointHasARequestInTheCollection`: endpoint sem request;
- `everyRequestInTheCollectionPointsToAnExistingEndpoint`: request para
  endpoint que não existe mais (removido ou renomeado).

O teste só sabe se a request **existe**. Se ela testa a coisa certa é
com esta skill e com a revisão do PR.

## 0. Antes de escrever

1. Leia em `docs/spec.md` a seção 2 do endpoint (corpo, status, regras) e
   a tabela "Formato de erro" (códigos).
2. Leia o teste do controller, ex.: `interfaces/rest/department/DepartmentControllerTest.java`.
   Cada caso dele vira pelo menos uma request: sucesso
   (`createReturns201WithLocationAndBody`), campo inválido
   (`invalidFieldReturns400WithField`), conflito
   (`duplicateReturns409WithCode`), JSON malformado
   (`malformedJsonReturns400`), inexistente (`getMissingReturns404`), id
   que não é UUID (`idThatIsNotUuidReturns400`).
3. Pare e pergunte se a spec não diz o status ou o `code` de um cenário.
   Não descubra o comportamento chamando a API e copiando a resposta: a
   collection confere a spec, não o código.
4. Endpoint removido ou renomeado: apague ou ajuste as requests dele, sem
   renumerar as outras (seção 1).

## 1. Onde e com que nome

| Regra | Exemplo na collection |
|---|---|
| Uma pasta por contexto, numerada: `0. Setup`, `1. Departamentos`, `2. Cargos`, `3. Colaboradores`. Recurso novo ganha a pasta seguinte, antes de qualquer contexto que dependa dele | `2. Cargos` vem antes de `3. Colaboradores`, que usa o `positionId` |
| Dentro do contexto, `Cenários positivos` e `Cenários negativos`; com muitos endpoints, uma subpasta por assunto | `3. Colaboradores` → `Cenários negativos` → `Listagem` |
| Nome: `<contexto>.<n> <o que faz> → <status>` | `1.5 Nome ausente → 400`, `3.11 Inativar colaborador (Bruno) → 204` |
| Request nova recebe o **próximo número livre** do contexto, mesmo que fique fora de ordem na pasta. Nunca renumere: README, PRs e os prints de `docs/evidence` citam os números | A última de colaboradores é a `3.46`; a próxima seria a 3.47 |
| A pasta define a ordem de execução no Runner; o número só identifica. Request que usa um id criado antes fica depois da que o cria | `3.3 Buscar colaborador por id` depois da `3.1` |
| `description`: `**Resultado esperado:** HTTP <status> <texto>`, e nos negativos também o `code` e o `field` esperados | A da `1.5`: HTTP 400 Bad Request, `code` = `INVALID_FIELD`, `field` = `name` |

## 2. Cenário positivo

Exemplos: `1.1 Criar departamento → 201` (criação), `1.3` (busca por id),
`1.4 Seguir o Location do 201` (Location), `3.5` a `3.8` (listagem).

- **Dados únicos:** todo valor que tem unicidade leva `{{runId}}`
  (`"Recursos Humanos {{runId}}"`). O `runId` é gerado pela `0.1` e
  permite rodar a collection várias vezes no mesmo banco.
- **Só dados fictícios:** e-mails `@example.com`, nomes inventados
  (ADR 0005). Nunca um dado real, nem de teste de outro sistema.
- **Ids entre requests:** guarde com `pm.collectionVariables.set(...)` e
  declare a variável na lista `variable` da collection, vazia
  (`departmentId`, `employeeId`...).
- **Testes, no mínimo:** status; `Location` apontando para
  `/api/v1/<recurso>/{id}` (criação); formato de `id` (UUID) e
  `createdAt` (ISO 8601 UTC); o corpo devolve o que foi enviado, já
  normalizado pela regra da spec (`1.2`: trim e centro de custo em
  maiúsculas).
- **Criação nova:** acrescente também uma request `Seguir o Location do
  201`, que guarda o caminho em `<recurso>LocationPath`.
- **Listagem:** confira os campos de página da spec (seção "Formato de
  página") e o filtro, não só o status.

## 3. Cenário negativo

Exemplos: `1.5` (campo inválido), `1.11` (409), `1.13` (JSON inválido),
`1.15` (404 com `{{$randomUUID}}`), `1.16` (id que não é UUID), `3.27`
(422, referência inexistente, ADR 0012).

Todo negativo leva o mesmo bloco de testes da `1.5`, copiado e com o
status e o `code` trocados (ADR 0009; tratador
`interfaces/rest/error/ApiExceptionHandler.java`):

1. `status <n>`;
2. `corpo é application/problem+json`;
3. `formato RFC 9457 (type, title, status, instance)`;
4. `code = <CODIGO>`, com o código da tabela da spec;
5. `field = <campo>` quando a spec diz qual campo, ou `sem field` quando
   não há campo (404, 409, JSON malformado, id que não é UUID);
6. `não vaza detalhe interno` (sem `exception`, `sql`, `stacktrace`,
   `org.springframework`, `org.hibernate` no corpo).

Cubra cada regra da spec do endpoint: ausente, só espaços, limite + 1,
formato, lista fechada, duplicado (com caixa diferente, ADR 0007),
referência inexistente, id inexistente, id inválido. Parâmetro de query
também: ausente, vazio, fora da lista, não numérico, fora do limite
(`3.34` a `3.46`).

## 4. Formato do arquivo

- Collection v2.1. Edite o JSON direto ou edite no Postman e exporte por
  cima do mesmo arquivo (Export → Collection v2.1).
- `url` com `raw`, `host` e `path` preenchidos; query também em `query`.
  O `PostmanCollectionParityTest` lê o `path`: request só com `raw` não
  conta como cobertura.
- Recuo de 2 espaços, UTF-8, sem escapar acentos, quebra de linha CRLF
  (como o arquivo já está): diff pequeno no PR.
- Não mude o environment `postman/people-service-local.postman_environment.json`:
  ele só tem `baseUrl`, sem credencial nem dado real.

## 5. Verificação

```bash
./gradlew test --tests 'com.example.people.postman.*'   # paridade API × collection
./gradlew build
```

Depois, rode a collection inteira no Runner do Postman contra
`./gradlew bootRun --args='--spring.profiles.active=standalone'` ou
`docker compose up`. O agente não roda o Runner: a pessoa roda e anota no
PR o total de testes e de falhas. Request nova que falha no Runner é um
teste errado **ou** um bug: confira contra a spec antes de mudar a
request.

## 6. Armadilhas já vistas

- `/api/v1/employees/search` casa com `/api/v1/employees/{id}` se a
  comparação ignorar a rota literal; o teste de paridade prefere o literal
  (`PostmanCollection.compare`). Uma busca não cobre o GET por id.
- Request com caminho montado só em variável (`{{employeeLocationPath}}`)
  não entra na paridade: ela cobre o Location, não o endpoint. O endpoint
  precisa de uma request com o caminho escrito.
- Valor fixo onde há unicidade (`"name": "RH"`) passa na primeira
  execução e dá 409 na segunda. Use `{{runId}}`.
- Copiar a resposta real da API para o teste transforma bug em
  comportamento esperado. O esperado vem da spec.

## 7. PR

Junto com o endpoint, no mesmo PR da skill `new-use-case`, ou num PR
`test/<descricao>` quando só a collection muda. Template
`.github/pull_request_template.md`; em "Critérios de aceitação", o
resultado do Runner (testes e falhas); em "Uso de IA", diga que a skill
`postman-collection` foi usada e o que precisou ser corrigido
(AI_USAGE.md, seção 5).
