# 0006 — Unicidade no domínio e no banco

- Status: Substituída por [0007](0007-unicidade-com-chave-normalizada.md)
- Data: 2026-12-09

## Contexto
E-mail de colaborador, nome e centro de custo de departamento e o par
título + nível de cargo são únicos.

## Decisão
- Um serviço de domínio verifica antes de criar, via port de repositório,
  e devolve erro de negócio claro.
- Constraint única no banco garante a regra em requisições simultâneas.
- Violação da constraint também é traduzida para 409.
- Comparação ignorando maiúsculas: e-mail guardado em minúsculas; nomes com
  índice sobre `lower(...)`.

## Alternativas consideradas
- Só constraint: funciona, mas a regra some do domínio e a mensagem fica genérica.
- Só verificação no domínio: falha com duas requisições ao mesmo tempo.

## Consequências
- A regra existe em dois lugares; a migration e o serviço de domínio
  precisam mudar juntos.
