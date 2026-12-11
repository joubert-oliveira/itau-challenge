---
name: new-use-case
description: Cria um caso de uso de ponta a ponta no People Service (domain, application, infrastructure, interfaces, migration com rollback e testes), no padrão aprovado do Department. Use ao adicionar um recurso novo (ex.: Position, Employee) ou um endpoint/caso de uso novo em um recurso existente. Não use para eventos, outbox ou consumidores (skill domain-event).
---

# new-use-case

Implementa um caso de uso inteiro seguindo o padrão do Department, aprovado
no PR #3. O código do Department é o exemplo de referência: leia o arquivo
correspondente antes de escrever cada um e mantenha a mesma forma. O
Position (PR #5) é o exemplo para lista fechada (`enum`) e unicidade de par.
O Employee (PR #7) é o exemplo para referência a outro agregado (422),
listagem paginada com filtros e dados pessoais.

## 0. Antes de escrever código

1. Leia em `docs/spec.md` a seção do recurso: campos, regras, endpoints,
   status e códigos de erro.
2. Se a spec não cobre o caso (campo sem regra, status não definido, código
   de erro faltando), **pare e pergunte**. Não invente regra de negócio.
3. Se faltar código de erro, proponha-o e só siga depois de aprovado; ele
   entra na tabela "Formato de erro" da spec (ADR 0009).
4. Confira as ADRs que tocam o caso: 0001 (camadas), 0005 (sem dados
   pessoais em logs e eventos), 0007 (unicidade), 0009 (erros e validação),
   0010 (pacotes), 0011 (rollback), 0012 (referência inexistente, 422),
   0013 (logs sem valores do banco).
5. Listagem: a spec diz a ordem? Se ela não desempata, pergunte; a
   proposta padrão é chave normalizada e depois `id` (seção "Listagem
   paginada").

## 1. Arquivos, na ordem

Troque `Department`/`department` pelo nome do recurso. Pacote base:
`com.example.people`. Caminhos relativos a `src/main/java/com/example/people`.

### domain (Java puro: nada de Spring, JPA, Hibernate ou Jackson)

| Arquivo | Exemplo | Regras |
|---|---|---|
| Value object (`record`) por campo com regra | `domain/department/DepartmentName.java`, `CostCenterCode.java` | Valida no construtor compacto com `Text.required(FIELD, value, MAX_LENGTH)`; `FIELD` = nome do campo **no JSON**; `MAX_LENGTH` público (a entidade JPA usa); normaliza (trim, maiúsculas/minúsculas) antes de guardar; chave de unicidade em `key()` quando a comparação ignora maiúsculas |
| Value object de lista fechada (`enum`) | `domain/position/PositionLevel.java` | `enum` com `static of(String)` que usa `Text.required`, normaliza e lança `InvalidFieldException` com a lista de valores aceitos na mensagem; `MAX_LENGTH` = maior nome; nunca use `valueOf` direto (vira 500) |
| Entidade | `domain/department/Department.java` | `final`, campos `final`, construtor privado com `Objects.requireNonNull`; `create(..., Clock clock)` gera `UUID.randomUUID()` e `Instant.now(clock)`; `restore(...)` para reconstruir do banco; acessores sem `get` |
| Port de repositório | `domain/department/DepartmentRepository.java` | Interface; recebe e devolve tipos do domínio; `save` documenta que lança `AlreadyExistsException` na constraint |
| Erros do recurso | `domain/department/DepartmentErrors.java`, `domain/position/PositionErrors.java` | Constantes com os `code` da spec e fábricas; mensagens em inglês, sem dados pessoais. Unicidade de **um campo**: um código por campo (`DEPARTMENT_NAME_TAKEN`). Unicidade de **um par**: um código para o par (`POSITION_ALREADY_EXISTS`), porque cada campo sozinho pode repetir |
| Serviço de domínio (se houver unicidade) | `domain/department/DepartmentUniqueness.java`, `domain/position/PositionUniqueness.java` | Consulta o port e lança o erro de `*Errors`; não é bean do Spring |
| Serviço de referências (se o recurso cita outro agregado pelo id) | `domain/employee/EmployeeReferences.java` | Recebe os ports dos outros agregados e usa `existsById` (acrescente ao port e ao adapter se faltar); lança `UnprocessableReferenceException` com código `<RECURSO>_<REF>_NOT_FOUND` e `field` = campo do JSON (ADR 0012). A entidade guarda só o `UUID` da referência, nunca o outro agregado |
| Id obrigatório no corpo | `domain/shared/Ids.java` | `Ids.required(field, uuid)` antes de consultar referências: `null` vira `INVALID_FIELD`, não 500 |
| Dados pessoais (nome, e-mail...) | `domain/employee/Email.java`, `EmployeeName.java` | Sobrescreva `toString` sem o valor (ADR 0005); mensagens de erro nunca repetem o valor recebido |

Exceções base em `domain/shared`: `InvalidFieldException` (400),
`NotFoundException` (404), `AlreadyExistsException` (409) e
`UnprocessableReferenceException` (422, com `field`; ADR 0012). Não crie
outra base sem ADR. 404 é o recurso pedido no caminho; 422 é um id citado
no corpo que não existe.

### application

| Arquivo | Exemplo | Regras |
|---|---|---|
| Comando | `application/department/CreateDepartmentCommand.java` | `record` com tipos simples (`String`, `UUID`); sem validação; com dados pessoais, `toString` só com ids (`application/employee/CreateEmployeeCommand.java`) |
| Resultado | `application/department/DepartmentResult.java`, `application/position/PositionResult.java` | `record`; `static from(Entidade)` package-private; nunca exponha a entidade nem tipos do domínio: value object vira `value()`, enum vira `name()` (`String`) |
| Caso de uso | `application/department/CreateDepartmentUseCase.java`, `GetDepartmentUseCase.java` | Um por classe, sufixo `UseCase`, `@Service`; método `execute`; `@Transactional` (`readOnly = true` em leitura); cria value objects a partir do comando, chama o serviço de domínio, a entidade e o port; instancia o serviço de domínio no construtor; recebe `Clock` injetado |

### infrastructure

| Arquivo | Exemplo | Regras |
|---|---|---|
| Migration | `src/main/resources/db/migration/V1__create_departments.sql`, `V2__create_positions.sql` | Próxima versão livre (`V{n}__verbo_objeto.sql`); SQL comum a PostgreSQL e H2; **sem índice sobre expressão** (ADR 0007): use coluna `*_key`; constraints com nome explícito: `pk_<tabela>`, `uk_<tabela>_<coluna>` (par: `uk_<tabela>_<col1>_<col2>`), `fk_<tabela>_<coluna>`, `ck_<tabela>_<coluna>`; lista fechada (`enum`) ganha `CHECK (<coluna> IN (...))`; datas `TIMESTAMP WITH TIME ZONE`; nunca edite migration existente |
| Rollback da migration | `db/rollback/V1__create_departments_rollback_plan.sql` | Mesmo nome + `_rollback_plan`, na raiz em `db/rollback` (ADR 0011); desfaz o que a migration fez; termina com `DELETE FROM flyway_schema_history WHERE version = '{n}';`; cabeçalho diz se perde dados |
| Entidade JPA | `infrastructure/persistence/department/DepartmentJpaEntity.java` | Package-private, sufixo `JpaEntity`; implementa `Persistable<UUID>` com `isNew` transiente e `@PostLoad`/`@PostPersist` (o id vem do domínio); `static from(Entidade)` e `toDomain()` via `restore`; enum guardado como `String` (`name()` / `of(...)`), sem `@Enumerated` |
| Repositório Spring Data | `infrastructure/persistence/department/DepartmentJpaRepository.java` | Package-private, sufixo `JpaRepository` |
| Atualização (se o caso de uso muda um registro) | `infrastructure/persistence/employee/EmployeeRepositoryAdapter.java` (`update`, `findByIdForUpdate`) | Port com `update(Entidade)` separado do `save`; no adapter, `from(...)`, `markNotNew()` e `saveAndFlush` (merge). A entidade de domínio é imutável: a mudança é um método que devolve a nova versão (`Employee.inactivate`). Se a mudança gera evento, leia com trava (skill `domain-event`) |
| Adapter | `infrastructure/persistence/department/DepartmentRepositoryAdapter.java` | `@Component`, package-private, sufixo `Adapter`; `save` com `saveAndFlush` e `catch (DataIntegrityViolationException)` → `ConstraintViolations.translate` com o mapa `nome da constraint → *Errors::...`; **toda** constraint que o cliente pode violar entra no mapa, inclusive `fk_` (vira o mesmo 422 do serviço de referências: `infrastructure/persistence/employee/EmployeeRepositoryAdapter.java`). Constraint fora do mapa vira `UnmappedConstraintViolationException` (500) |

### interfaces

| Arquivo | Exemplo | Regras |
|---|---|---|
| Request | `interfaces/rest/department/CreateDepartmentRequest.java` | `record` com os nomes do JSON; **sem Bean Validation** (ADR 0009); `toCommand()` |
| Response | `interfaces/rest/department/DepartmentResponse.java` | `record`; `static from(Result)` |
| Controller | `interfaces/rest/department/DepartmentController.java` | `@RestController`, `@RequestMapping("/api/v1/<recurso-no-plural>")`; só traduz HTTP; POST devolve 201 com `Location` via `ServletUriComponentsBuilder`; DELETE devolve `ResponseEntity.noContent()` (204, sem corpo: `EmployeeController.inactivate`); `@PathVariable UUID id` (id inválido vira 400 sozinho) |

### Listagem paginada (se o recurso tem GET de coleção)

Exemplo: o Employee. Formato da página na spec ("Formato de página").

| Camada | Arquivo | Regras |
|---|---|---|
| domain | `domain/shared/PageRequest.java`, `Page.java` (já existem) | `PageRequest.of(Integer page, Integer size)` aplica o padrão (0 e 20) e valida (page ≥ 0, size de 1 a 100) com `INVALID_FIELD`; nunca ajusta em silêncio |
| domain | port: `EmployeeRepository.find(UUID departmentId, EmployeeStatus status, PageRequest)` | Filtros opcionais como parâmetros anuláveis, documentados ("`null` para todos"); devolve `Page<Entidade>` |
| application | `application/employee/ListEmployeesQuery.java`, `ListEmployeesUseCase.java`, `SearchEmployeesUseCase.java` | `record` *Query com `String`/`Integer` crus; o caso de uso converte (`EmployeeStatus.of`, `PageRequest.of`, `Text.required` para filtro obrigatório) e devolve `PageResult.from(page, *Result::from)` |
| infrastructure | `EmployeeJpaRepository` (`JpaSpecificationExecutor`), `EmployeeRepositoryAdapter.find` | Filtros com `Specification` montando só os predicados presentes (não use JPQL com `:param is null`: o PostgreSQL não infere o tipo do nulo); ordem fixa `Sort.by("<campo>Key", "id")` |
| infrastructure | migration | Ordenar texto sem diferenciar maiúsculas exige coluna `*_key` (mesmo se não for única: `name_key` do Employee), porque PostgreSQL e H2 ordenam texto de jeitos diferentes; índice `idx_<tabela>_<colunas>` com filtro + chave + id |
| interfaces | `EmployeeController.list`, `interfaces/rest/shared/PageResponse.java` | `@RequestParam(required = false)` com `String`/`Integer` em todos os parâmetros, mesmo os obrigatórios pela spec: a obrigatoriedade é validada no domínio e volta como `INVALID_FIELD` com `field` (ADR 0009). Com `required = true` o Spring responde 400 sem `code` |

Erros: **não** crie `@ExceptionHandler` no controller. O
`interfaces/rest/error/ApiExceptionHandler.java` já converte as exceções
do domínio. Só mexa nele se surgir um tipo novo de exceção, com ADR.

## 2. Testes

Caminhos relativos a `src/test/java/com/example/people`.

| Teste | Exemplo | Cobre |
|---|---|---|
| Value objects | `domain/department/DepartmentNameTest.java`, `CostCenterCodeTest.java` | normalização, limite exato, limite + 1, vazio/nulo/espaços, formato; `field` da exceção |
| Entidade | `domain/department/DepartmentTest.java` | `create` com `Clock.fixed`, ids diferentes, `restore`, nulos |
| Serviço de domínio | `domain/department/DepartmentUniquenessTest.java` | livre, cada conflito com seu `code` |
| Casos de uso | `application/department/CreateDepartmentUseCaseTest.java`, `GetDepartmentUseCaseTest.java` | Mockito no port, `Clock.fixed`; não salva quando inválido ou duplicado; erro do `save` (constraint) se propaga |
| Controller | `interfaces/rest/department/DepartmentControllerTest.java` | `@WebMvcTest` + `@MockitoBean`; 201 + `Location`; 400 `INVALID_FIELD` com `field`; 409; 404; JSON malformado e id não UUID → `MALFORMED_REQUEST`; `application/problem+json` |
| Adapter (integração) | `infrastructure/persistence/department/DepartmentRepositoryAdapterIntegrationTest.java` | `@IntegrationTest`; ida e volta; busca ignorando maiúsculas; cada constraint vira o `code` certo |
| API (integração) | `interfaces/rest/department/DepartmentApiIntegrationTest.java` | `@IntegrationTest`; 201 e GET no `Location` com o mesmo corpo; 409; 404 |
| Adapter no H2 | `infrastructure/persistence/department/DepartmentRepositoryAdapterH2Test.java` | `@StandaloneTest`; cada constraint vira o `code` certo também no H2, que escreve o nome da constraint de outro jeito; com listagem, a ordem por nome também. Não acrescente casos no `StandaloneProfileTest` |
| Listagem | `application/employee/ListEmployeesUseCaseTest.java`, `infrastructure/persistence/employee/EmployeeRepositoryAdapterIntegrationTest.java` | padrão de página, filtro, parâmetro inválido sem consultar o port; no adapter: ordem com nomes em caixas diferentes **e empate** (desempate por id), filtro + paginação (`totalElements`, `totalPages`). O banco não é limpo: filtre por um recurso criado no próprio teste |
| Dados pessoais no log | `EmployeeRepositoryAdapterIntegrationTest.emailConstraintBecomesAlreadyExistsWithoutLoggingTheEmail` | `@ExtendWith(OutputCaptureExtension.class)` + `CapturedOutput`: depois de violar a constraint **no adapter** (o 409 da API vem do serviço e não chega ao banco), a saída não contém o valor (ADR 0013) |

Testes com `@IntegrationTest` e `@StandaloneTest` não limpam o banco: use
dados únicos (`"Nome " + UUID.randomUUID()`). Dados de pessoas só fictícios
(`@example.com`).

## 3. Documentação

- `docs/spec.md`: códigos novos na tabela "Formato de erro"; endpoint e
  resposta, se ainda não estiverem lá.
- `README.md`: exemplo de chamada, se for endpoint novo.
- Collection do Postman: endpoint novo ou mudado ganha requests positivas
  e negativas pela skill `postman-collection`. Sem isso, o
  `PostmanCollectionParityTest` falha o build.
- Decisão nova de desenho → ADR nova (ADR aceita não se edita).

## 4. Verificação antes do PR

```bash
./gradlew build            # unitários, ArchUnit, Checkstyle, cobertura de domain/application, convenção de rollback, paridade da collection
./gradlew integrationTest  # precisa de Docker; no Windows veja "Problemas comuns" no README
```

As duas precisam passar. Se uma regra do ArchUnit ou do Checkstyle falhar,
corrija o código, nunca a regra.

## 5. Armadilhas já vistas

- `Instant.now()` com nanossegundos fazia o `createdAt` do POST diferir do
  GET. O `Clock` da aplicação já tem precisão de milissegundos; use sempre
  o `Clock` injetado.
- Sem `Persistable`, o Spring Data faz um SELECT antes de cada INSERT,
  porque o id já vem preenchido.
- Sem `saveAndFlush`, a violação de constraint só aparece no commit, fora
  do adapter, e vira 500 em vez de 409.
- O nome da constraint é comparado em minúsculas: PostgreSQL e H2 o
  escrevem de jeitos diferentes. Renomear a constraint quebra a tradução.
- O Spring omite `type` quando é `about:blank`; o tratador já o define.
  Não crie `ProblemDetail` fora do `ApiExceptionHandler`.
- `Enum.valueOf` com texto do cliente lança `IllegalArgumentException`, que
  vira 500. Converta sempre por `of(String)`, que lança `InvalidFieldException`.
- `UUID.compareTo` do Java compara com sinal; o PostgreSQL compara byte a
  byte. Para prever a ordem por id num teste, compare `id.toString()`.
- O Hibernate loga a mensagem do banco, com os valores da linha, em toda
  violação de constraint. O logger `org.hibernate.orm.jdbc.error` fica
  desligado no `application.yaml` (ADR 0013): não o religue.
- `save` com uma entidade que já existe: o `Persistable` diz `isNew = true`
  e o Spring Data faz INSERT, que falha na chave primária. Para atualizar,
  use `update` com `markNotNew()`.
- `required = true` em `@RequestParam` ou `@RequestBody` com Bean
  Validation devolvem 400 sem `code`. Deixe a validação para o domínio.

## 6. PR

Branch `feat/<recurso>`, Conventional Commits em português, template
`.github/pull_request_template.md`. No plano de rollback, cite o script de
`db/rollback`. Em "Uso de IA", diga que a skill `new-use-case` foi usada e o
que precisou ser corrigido: isso alimenta a evolução da skill
(AI_USAGE.md, seção 5).
