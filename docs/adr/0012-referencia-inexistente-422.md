# 0012 — Referência inexistente responde 422

- Status: Aceita
- Data: 2026-12-10

## Contexto
O `POST /api/v1/employees` recebe `departmentId` e `positionId`. A spec diz
que um UUID válido sem registro responde 422, mas o domínio só tinha
exceções para 400 (campo inválido), 404 (recurso pedido não existe) e 409
(unicidade). O 404 não serve: o recurso pedido é o colaborador novo, não o
departamento. E o cliente precisa saber qual dos dois ids falhou.

## Decisão
- Nova exceção base no domínio: `UnprocessableReferenceException`, com
  `code` e `field` (nome do campo no JSON). O `ApiExceptionHandler` a
  converte em 422, com `field` no corpo, como o `INVALID_FIELD`.
- Códigos próprios, um por referência:
  - `EMPLOYEE_DEPARTMENT_NOT_FOUND` (`field` = `departmentId`);
  - `EMPLOYEE_POSITION_NOT_FOUND` (`field` = `positionId`).
- Duas camadas, como na unicidade (ADR 0007):
  - serviço de domínio `EmployeeReferences` confere antes de criar, pelos
    ports de departamento e cargo (`existsById`);
  - chaves estrangeiras `fk_employees_department_id` e
    `fk_employees_position_id`, que o adapter traduz nos mesmos códigos.
- Id ausente (`null`) é `INVALID_FIELD` (400). Id que não é UUID falha na
  leitura do JSON: `MALFORMED_REQUEST` (400).

## Alternativas consideradas
- Reusar `DEPARTMENT_NOT_FOUND` e `POSITION_NOT_FOUND` com status 422: o
  mesmo `code` teria dois status, conforme o endpoint; o cliente não
  poderia decidir só pelo `code` (ADR 0009).
- Um código genérico `REFERENCE_NOT_FOUND`: o cliente teria de ler o
  `field` para saber o que aconteceu.
- Só a chave estrangeira, sem verificação prévia: funciona, mas a ordem
  das verificações ficaria a cargo do banco, e a mensagem dependeria de
  qual constraint ele checa primeiro.
- `departmentId` como `String`, convertido no domínio, para o UUID
  inválido virar `INVALID_FIELD` com `field`: a conversão de formato
  passaria a ser regra de negócio, e o comportamento ficaria diferente do
  `{id}` no caminho.

## Consequências
- Cada referência nova entre agregados ganha um código `<RECURSO>_<REF>_NOT_FOUND`
  e uma chave estrangeira nomeada.
- O domínio do colaborador depende dos ports de departamento e cargo,
  só para `existsById`.
- A chave estrangeira também impede apagar departamento ou cargo em uso;
  hoje nada os apaga.
