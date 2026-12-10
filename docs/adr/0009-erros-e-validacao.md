# 0009 — Erros e validação

- Status: Aceita
- Data: 2026-12-10

## Contexto
A spec pede erros em `application/problem+json` (RFC 9457), 400 para campo
inválido, 409 para duplicidade (também quando quem pega é a constraint do
banco, ADR 0007) e 422 para referência inexistente. Faltava decidir onde a
validação acontece, como o erro chega ao cliente e como diferenciar
violações do banco.

## Decisão
- **Validação só no domínio.** Value objects e entidades validam ao serem
  criados e lançam `InvalidFieldException` com o nome do campo no JSON.
  Requests não usam Bean Validation.
- **Exceções do domínio carregam um `code`** estável (ex.:
  `DEPARTMENT_NAME_TAKEN`). O tipo da exceção define o status:

  | Exceção | Status |
  |---|---|
  | `InvalidFieldException` | 400 |
  | `NotFoundException` | 404 |
  | `AlreadyExistsException` | 409 |

- **Um único tratador** em `interfaces.rest.error` converte exceções em
  `ProblemDetail`: `type` = `about:blank`, `title` = frase do status,
  `detail` = mensagem, `instance` = caminho, mais `code` e, no 400 de campo,
  `field`. JSON malformado, tipo errado e id que não é UUID viram 400
  `MALFORMED_REQUEST`. Erro inesperado vira 500 `INTERNAL_ERROR`, sem
  detalhe interno.
- **Mensagens em inglês**, como o código; a API é consumida por sistemas.
- **Violação de constraint é traduzida no adapter de persistência.** O
  adapter grava com `saveAndFlush`, identifica a constraint pelo nome e lança
  a mesma exceção que o serviço de domínio lançaria. Constraint desconhecida
  segue como erro inesperado.

## Alternativas consideradas
- Bean Validation na Request além do domínio: o cliente veria todos os erros
  de uma vez, mas a regra ficaria em dois lugares que podem divergir.
- 409 genérico para qualquer `DataIntegrityViolationException` no tratador:
  mais simples, mas transformaria violação de chave estrangeira (que deve ser
  422) em 409 e daria mensagem vaga.
- `type` com URI própria por erro: mais rico, mas exige publicar páginas para
  as URIs; o `code` resolve a identificação sem isso.
- Mensagens em português: combinariam com a documentação, mas misturariam
  idiomas no código.

## Consequências
- O cliente recebe um erro de campo por vez.
- O domínio conhece os nomes dos campos do JSON (`name`, `costCenterCode`),
  um acoplamento leve e intencional para a mensagem ser útil.
- Os nomes das constraints viram parte do contrato entre migration e adapter:
  renomear uma exige mudar os dois.
- A tabela de códigos da spec cresce a cada recurso; mudar um `code`
  existente é quebra de contrato.
