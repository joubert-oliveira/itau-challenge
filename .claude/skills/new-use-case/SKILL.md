---
name: new-use-case
description: Cria um caso de uso de ponta a ponta no People Service (domain, application, infrastructure, interfaces, migration com rollback e testes), no padrão aprovado do Department. Use ao adicionar um recurso novo (ex.: Position, Employee) ou um endpoint/caso de uso novo em um recurso existente. Não use para eventos, outbox ou consumidores (skill domain-event).
---

# new-use-case

Implementa um caso de uso inteiro seguindo o padrão do Department, aprovado
no PR #3. O código do Department é o exemplo de referência: leia o arquivo
correspondente antes de escrever cada um e mantenha a mesma forma. O
Position (PR #5) é o exemplo para lista fechada (`enum`) e unicidade de par.

## 0. Antes de escrever código

1. Leia em `docs/spec.md` a seção do recurso: campos, regras, endpoints,
   status e códigos de erro.
2. Se a spec não cobre o caso (campo sem regra, status não definido, código
   de erro faltando), **pare e pergunte**. Não invente regra de negócio.
3. Se faltar código de erro, proponha-o e só siga depois de aprovado; ele
   entra na tabela "Formato de erro" da spec (ADR 0009).
4. Confira as ADRs que tocam o caso: 0001 (camadas), 0007 (unicidade),
   0009 (erros e validação), 0010 (pacotes), 0011 (rollback).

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

Exceções base em `domain/shared`: `InvalidFieldException` (400),
`NotFoundException` (404), `AlreadyExistsException` (409). Não crie outra
base sem ADR. Referência inexistente (422) ainda não tem exceção: se o caso
precisar, pare e proponha.

### application

| Arquivo | Exemplo | Regras |
|---|---|---|
| Comando | `application/department/CreateDepartmentCommand.java` | `record` com tipos simples (`String`, `UUID`); sem validação |
| Resultado | `application/department/DepartmentResult.java`, `application/position/PositionResult.java` | `record`; `static from(Entidade)` package-private; nunca exponha a entidade nem tipos do domínio: value object vira `value()`, enum vira `name()` (`String`) |
| Caso de uso | `application/department/CreateDepartmentUseCase.java`, `GetDepartmentUseCase.java` | Um por classe, sufixo `UseCase`, `@Service`; método `execute`; `@Transactional` (`readOnly = true` em leitura); cria value objects a partir do comando, chama o serviço de domínio, a entidade e o port; instancia o serviço de domínio no construtor; recebe `Clock` injetado |

### infrastructure

| Arquivo | Exemplo | Regras |
|---|---|---|
| Migration | `src/main/resources/db/migration/V1__create_departments.sql`, `V2__create_positions.sql` | Próxima versão livre (`V{n}__verbo_objeto.sql`); SQL comum a PostgreSQL e H2; **sem índice sobre expressão** (ADR 0007): use coluna `*_key`; constraints com nome explícito: `pk_<tabela>`, `uk_<tabela>_<coluna>` (par: `uk_<tabela>_<col1>_<col2>`), `fk_<tabela>_<coluna>`, `ck_<tabela>_<coluna>`; lista fechada (`enum`) ganha `CHECK (<coluna> IN (...))`; datas `TIMESTAMP WITH TIME ZONE`; nunca edite migration existente |
| Rollback da migration | `db/rollback/V1__create_departments_rollback_plan.sql` | Mesmo nome + `_rollback_plan`, na raiz em `db/rollback` (ADR 0011); desfaz o que a migration fez; termina com `DELETE FROM flyway_schema_history WHERE version = '{n}';`; cabeçalho diz se perde dados |
| Entidade JPA | `infrastructure/persistence/department/DepartmentJpaEntity.java` | Package-private, sufixo `JpaEntity`; implementa `Persistable<UUID>` com `isNew` transiente e `@PostLoad`/`@PostPersist` (o id vem do domínio); `static from(Entidade)` e `toDomain()` via `restore`; enum guardado como `String` (`name()` / `of(...)`), sem `@Enumerated` |
| Repositório Spring Data | `infrastructure/persistence/department/DepartmentJpaRepository.java` | Package-private, sufixo `JpaRepository` |
| Adapter | `infrastructure/persistence/department/DepartmentRepositoryAdapter.java` | `@Component`, package-private, sufixo `Adapter`; `save` com `saveAndFlush` e `catch (DataIntegrityViolationException)` → `ConstraintViolations.translate` com o mapa `nome da constraint → *Errors::...` |

### interfaces

| Arquivo | Exemplo | Regras |
|---|---|---|
| Request | `interfaces/rest/department/CreateDepartmentRequest.java` | `record` com os nomes do JSON; **sem Bean Validation** (ADR 0009); `toCommand()` |
| Response | `interfaces/rest/department/DepartmentResponse.java` | `record`; `static from(Result)` |
| Controller | `interfaces/rest/department/DepartmentController.java` | `@RestController`, `@RequestMapping("/api/v1/<recurso-no-plural>")`; só traduz HTTP; POST devolve 201 com `Location` via `ServletUriComponentsBuilder`; `@PathVariable UUID id` (id inválido vira 400 sozinho) |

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
| Adapter no H2 | `infrastructure/persistence/department/DepartmentRepositoryAdapterH2Test.java` | `@StandaloneTest`; cada constraint vira o `code` certo também no H2, que escreve o nome da constraint de outro jeito. Não acrescente casos no `StandaloneProfileTest` |

Testes com `@IntegrationTest` e `@StandaloneTest` não limpam o banco: use
dados únicos (`"Nome " + UUID.randomUUID()`). Dados de pessoas só fictícios
(`@example.com`).

## 3. Documentação

- `docs/spec.md`: códigos novos na tabela "Formato de erro"; endpoint e
  resposta, se ainda não estiverem lá.
- `README.md`: exemplo de chamada, se for endpoint novo.
- Decisão nova de desenho → ADR nova (ADR aceita não se edita).

## 4. Verificação antes do PR

```bash
./gradlew build            # unitários, ArchUnit, Checkstyle, cobertura de domain/application, convenção de rollback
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

## 6. PR

Branch `feat/<recurso>`, Conventional Commits em português, template
`.github/pull_request_template.md`. No plano de rollback, cite o script de
`db/rollback`. Em "Uso de IA", diga que a skill `new-use-case` foi usada e o
que precisou ser corrigido: isso alimenta a evolução da skill
(AI_USAGE.md, seção 5).
