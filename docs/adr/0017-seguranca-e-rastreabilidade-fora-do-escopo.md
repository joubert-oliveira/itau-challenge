# 0017 — Segurança e rastreabilidade ficam fora desta entrega

- Status: Aceita
- Data: 2026-12-11

## Contexto
O enunciado não pede autenticação, autorização nem rastreamento
distribuído. O PRD põe autenticação e autorização fora do escopo,
"assumidas por um gateway na frente do serviço", mas a decisão não tinha
ADR, e o serviço não tem nenhuma defesa própria.

Uma revisão crítica do código apontou dois riscos para um serviço de RH de banco:

1. **Acesso.** Qualquer cliente que alcance a porta 8080 lê e altera tudo.
   `GET /api/v1/employees` devolve nome e e-mail de todos os
   colaboradores, e `DELETE` inativa qualquer um. Se o gateway falhar, for
   mal configurado ou for contornado pela rede interna, nada mais protege
   os dados pessoais (LGPD).
2. **Correlação.** Não há id que ligue o pedido HTTP, a linha do outbox, a
   mensagem no Kafka e o trabalho de cada consumidor. O envelope (spec,
   seção 3) não tem `traceparent` nem `correlationId`, e os logs não têm
   id de requisição. Hoje só o `eventId` e o `employeeId` ligam as
   pontas, e só depois que o evento existe: um pedido que falhou antes
   disso não deixa rastro que o junte aos outros logs.

## Decisão
- Autenticação, autorização e rastreamento distribuído continuam fora do
  escopo desta entrega, como no PRD. Esta ADR registra a decisão, os
  riscos e o caminho para quem evoluir o serviço.
- O serviço só pode rodar atrás de um gateway que autentique o chamador e
  numa rede onde a porta 8080 não seja alcançável por outro caminho. No
  `docker compose` local isso não vale: ele é só para desenvolvimento.
- Nada muda no código nem na spec agora.

## Caminho de evolução (não implementado)
A ordem sugere prioridade. Versões e APIs de bibliotecas precisam ser
conferidas na hora de implementar.

1. **Validar o token no próprio serviço** (defesa em profundidade), mesmo
   com o gateway: Spring Security como OAuth2 Resource Server, validando
   JWT emitido pelo provedor de identidade do banco. A configuração fica
   em `infrastructure`; o domínio não muda (ADR 0001).
2. **Autorização por escopo ou papel**: leitura separada de escrita, e
   `DELETE` com permissão própria. Quais papéis existem e quem pode o quê é
   regra de negócio: precisa vir da área de RH e entrar na spec antes.
3. **Menos dado pessoal na leitura em lista**: avaliar se a listagem e a
   busca precisam devolver o e-mail, ou se ele fica só no `GET` por id ou
   sob um escopo próprio. Também é decisão de negócio, e muda o contrato da
   API (spec, seção 2).
4. **Correlação de ponta a ponta**: propagar o contexto W3C Trace Context
   (`traceparent`) do HTTP até o consumidor, com Micrometer Tracing e
   OpenTelemetry:
   - guardar o contexto numa coluna nova do outbox (migration nova, com
     rollback, ADR 0011), porque a publicação roda depois, em outra thread;
   - enviá-lo como header da mensagem no Kafka, não dentro do envelope,
     para o envelope continuar só com dados do negócio;
   - pôr o trace id nos logs (ECS), que continuam sem nome nem e-mail
     (ADR 0005).
5. **Auditoria de quem fez**: com o usuário autenticado, registrar o id de
   quem inativou no histórico. Muda o evento (campo novo, compatível pela
   regra de versão da spec) e a tabela `employee_events`.

## Alternativas consideradas
- **Implementar autenticação agora**: o enunciado não pede, não há
  provedor de identidade nem papéis definidos, e inventar papéis seria
  inventar regra de negócio. Uma chave fixa de API daria falsa sensação de
  segurança e mais um segredo para gerir.
- **Pôr `correlationId` no envelope já**: é compatível (só acrescenta
  campo), mas sem tracing no HTTP e nos logs o id não teria de onde vir
  nem onde ser procurado.
- **Não registrar**: o risco continuaria implícito numa linha do PRD.

## Consequências
- Quem for pôr o serviço em produção sabe o que falta e em que ordem.
- Até lá, o serviço depende inteiramente do gateway e da rede.
- Investigar um problema entre HTTP e consumidor exige cruzar logs pelo
  `employeeId` e pelo `eventId`, à mão.
