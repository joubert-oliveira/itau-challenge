# 0013 — Logs sem valores do banco

- Status: Aceita
- Data: 2026-12-10

## Contexto
A ADR 0005 proíbe nome e e-mail em logs e eventos. Com o colaborador, a
tabela passa a ter dados pessoais, e as mensagens de erro do banco trazem
os valores da linha. Por exemplo, o PostgreSQL responde
`Key (email)=(...) already exists`. Dois caminhos levavam esse texto ao log:
1. o Hibernate loga a mensagem do banco em WARN (logger
   `org.hibernate.orm.jdbc.error`) em toda violação de constraint, até nas
   que viram 409 ou 422;
2. constraint sem tradução era relançada com a causa original, e o
   tratador de erro inesperado loga a pilha.

## Decisão
- `logging.level.org.hibernate.orm.jdbc.error: off` no `application.yaml`
  comum aos perfis.
- `ConstraintViolations.translate` devolve, para constraint desconhecida,
  `UnmappedConstraintViolationException` só com o nome da constraint
  informado pelo Hibernate, ou `unknown`, sem a causa original.
- Records com nome ou e-mail (`Email`, `EmployeeName`, command, result,
  request, response, entidade JPA) sobrescrevem `toString` para não
  expô-los num log acidental.
- Testes capturam a saída (`OutputCaptureExtension`) e conferem que o
  e-mail não aparece depois de uma violação, no PostgreSQL e no H2.

## Alternativas consideradas
- Filtro ou máscara no padrão de log: depende de regex sobre texto livre e
  falha em formatos novos de mensagem.
- Manter o log do Hibernate e só cuidar do tratador: o vazamento
  continuaria em toda violação, inclusive nas esperadas.

## Consequências
- Erros de SQL deixam de aparecer pelo logger do Hibernate. A exceção
  continua subindo, e o tratador de erro inesperado loga o tipo e a pilha.
- Para investigar uma constraint sem tradução, o log mostra o nome dela;
  o valor da linha só aparece no banco.
- Se o Hibernate renomear o logger, o teste de captura de saída falha.
