# Inativação com as skills domain-event e new-use-case, e ajuste das skills (fase 5)

**Pessoa:**

> qual o próximo passo?

_Ferramentas: Bash ×1._

**Agente:**

O PR #10 já foi mergeado. O próximo passo é a fase 5: `DELETE /api/v1/employees/{id}` como inativação e o `EmployeeStatusChangedEvent`. É o primeiro uso da skill `domain-event`, e o endpoint sai pela `new-use-case`.

Li as regras do colaborador, o endpoint DELETE, a seção de eventos e a ADR 0004. A spec cobre bem os casos principais:
- O DELETE responde 204, 404 se o colaborador não existe e 400 se o id não é UUID.
- Inativar quem já está inativo não gera evento.
- Não existe reativação.
- O evento leva `employeeId`, `previousStatus` e `newStatus`.
- O histórico grava `ACTIVE → INACTIVE` (critérios de aceite 2 e 3).

Ficaram 3 pontos em aberto:

**1) Dois DELETE ao mesmo tempo no mesmo colaborador**
Os dois leem `ACTIVE`, os dois inativam e saem dois eventos. Isso quebra a regra 3 e o critério 3.
- **A: travar a linha na leitura (`SELECT ... FOR UPDATE`).** O segundo DELETE espera o primeiro terminar, lê `INACTIVE` e não gera evento. A regra continua inteira no domínio, que decide o que muda, e não precisa de migration. O PostgreSQL e o H2 aceitam `FOR UPDATE`, mas o H2 eu confirmo num teste.
- B: UPDATE condicional (`... WHERE status = 'ACTIVE'`), que usa as linhas afetadas para saber se mudou. É atômico, mas a decisão "mudou ou não" passa para o SQL.
- C: um campo de versão para trava otimista. O segundo DELETE falharia e precisaria de uma nova tentativa ou de um erro, além de uma migration.
- **Recomendo A.** É o único que mantém a regra no domínio sem migration nem erro novo. Um teste com dois DELETE em paralelo confirma que sai um evento só.

**2) Guardar a data da inativação no colaborador**
A tabela `employees` não tem esse campo, e a resposta do GET também não.
- **Recomendo não criar.** A data já fica no histórico (`occurred_at` do evento), e criar o campo seria regra nova não pedida no enunciado. Se você quiser expô-la no GET, ela entra com uma migration nova.

**3) E-mail de colaborador inativo**
A spec diz que o e-mail é único entre todos os colaboradores, então um inativo continua bloqueando o e-mail para um cadastro novo (409).
- **Recomendo manter como está** e só deixar explícito na spec. Liberar o e-mail exigiria mudar a unicidade (ADR 0007) e cairia na falta de reativação.

Depois das suas respostas, atualizo a spec e começo pela branch `feat/employee-inactivation`.

**Pessoa:**

> siga conforme o recomendado

_Skill acionada: `domain-event` (EmployeeStatusChangedEvent gerado pela inativação (DELETE /api/v1/employees/{id}); endpoint e caso de uso pela new-use-case. Decisões: trava pessimista na leitura, sem coluna de data de inativação, e-mail de inativo continua único.)._

**Agente:**

O passo 0 da skill está coberto: a spec define quando o evento sai e quando não sai, qual o `data` e o que o histórico grava. Começo pelo domínio.

_Ferramentas: Bash ×1._

**Agente:**

O código compila. Agora os testes unitários: entidade, evento, caso de uso, controller e codec.

_Ferramentas: Bash ×1._

**Agente:**

O build passa. Agora os testes de integração: API, eventos ponta a ponta (critérios 2 e 3) e concorrência no PostgreSQL e no H2.

_Ferramentas: Bash ×1._

**Agente:**

O build passa, inclusive o teste de concorrência no H2. Para garantir que o teste de concorrência pega o problema, tiro a trava temporariamente e rodo de novo. O teste precisa falhar.

_Ferramentas: Bash ×1._

**Agente:**

Sem a trava, o teste falhou, como devia. O arquivo voltou ao original. Agora rodo a suíte inteira com o PostgreSQL e o Kafka.

_Ferramentas: Bash ×1._

**Agente:**

Tudo verde: 241 testes unitários e 54 de integração, com 98,1% de cobertura de linhas. Agora a documentação: ADR 0015, spec, README, PLAN e AI_USAGE.

_Ferramentas: Bash ×1._

**Agente:**

Na ADR 0015 eu cravei que o tempo limite de trava do H2 é de 1 s, sem ter conferido. Tiro o número e deixo a afirmação genérica.

_Ferramentas: Bash ×1._

**Agente:**

Abri o PR #11 com a fase 5 (inativação e `EmployeeStatusChangedEvent`), feita como você aprovou. O CI passou. Localmente passaram 241 testes unitários e 54 de integração, e a cobertura total de linhas ficou em 98,1%.

**O que entrou:**
- **`DELETE /api/v1/employees/{id}`:** inativa o colaborador sem apagá-lo e responde 204, inclusive quando ele já está inativo. Responde 404 se o colaborador não existe e 400 se o id não é UUID.
- **Evento:** só sai quando o status muda. O domínio decide isso, e o histórico grava `ACTIVE → INACTIVE` (critério 2). Inativar de novo não gera evento (critério 3); o teste confere isso contando o evento no outbox.
- **Dois pedidos ao mesmo tempo:** a linha é lida com trava, registrado na nova ADR 0015. Um teste com 8 inativações simultâneas confirma que sai um evento só, no PostgreSQL e no H2. Tirei a trava de propósito e o teste falhou, então ele detecta o problema de fato.
- **E-mail de inativo:** continua ocupado. Um novo cadastro com o mesmo e-mail responde 409, e a spec agora diz isso.

**Correção minha:** na ADR 0015 eu tinha escrito que o tempo limite de trava do H2 é de 1 s, sem conferir. Tirei o número.

**O que faltou nas skills:** no primeiro uso da `domain-event` e no quarto uso da `new-use-case`, registrei 4 lacunas no AI_USAGE.md, seção 5:
- **Evento de mudança de estado:** a skill só mostra o evento de criação.
- **Concorrência:** a skill não fala de dois pedidos simultâneos gerando dois eventos.
- **Teste de "não gera evento":** contar no outbox é mais simples que o sentinela que a skill indica.
- **Atualizar registro existente (`new-use-case`):** sem um ajuste, o JPA tentaria um INSERT. A skill também não tem exemplo de endpoint DELETE.

Depois do merge, o próximo passo é ajustar as duas skills com essas lacunas, num PR separado. Esse ajuste fecha a fase 5. Em seguida vem a fase 6, a entrega: Dockerfile, docker-compose, README com diagrama, verificação periódica das skills e AI_USAGE completo.

**Pessoa:**

> siga para o próximo passo

_Ferramentas: Bash ×4._

**Agente:**

Abri o PR #12 com o ajuste das duas skills, o que fecha a fase 5. O build local e o CI passaram.

**`domain-event`, versão 2:**
- O `EmployeeStatusChangedEvent` passa a ser o exemplo de evento de mudança de estado.
- A entidade decide se algo muda. Quando nada muda, não há gravação nem evento.
- O evento leva o status anterior e o novo.
- Um evento de mudança exige ler o registro com trava (ADR 0015).
- Um teste de concorrência é obrigatório e precisa falhar quando a trava é removida.
- O caso "não gera evento" é provado contando o evento no outbox.

**`new-use-case`, versão 4:**
- Atualizar um registro existente tem um caminho próprio. Sem ele, o JPA tentaria um INSERT e falharia na chave primária.
- O DELETE responde 204 sem corpo.

Conferi com um script que todo arquivo e teste citado nas duas skills existe. Também atualizei o AI_USAGE.md (seção 5), o docs/skills/README e o PLAN.md, onde a fase atual passou a ser a 6.

Depois do merge vem a fase 6, a entrega:
- Dockerfile e docker-compose: PostgreSQL 18, Kafka e a aplicação no perfil `app`.
- README com o diagrama da arquitetura.
- Uma forma de verificar de tempos em tempos que as skills continuam funcionando.
- AI_USAGE.md e docs/skills/README completos.

Como nas outras fases, trago antes as decisões com os trade-offs. Algumas partes do AI_USAGE dependem de você e eu não vou preencher por conta própria:
- seção 1: as ferramentas e o setup que você escolheu e por quê;
- seção 4: as intervenções, contadas do seu ponto de vista;
- seção 9: tempo e custo;
- seção 10: o que você faria diferente.

Posso montar um rascunho com o que está registrado nos PRs, para você corrigir.
