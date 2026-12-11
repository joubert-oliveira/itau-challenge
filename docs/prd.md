# PRD — Serviço de Gente & Gestão

## Problema
O time de Gente & Gestão precisa de um cadastro único de colaboradores e da
estrutura organizacional (departamentos e cargos). Hoje outros sistemas não
sabem quando alguém entra ou sai, e cada um mantém sua própria cópia.

## Objetivo
Ser a fonte oficial de colaboradores, departamentos e cargos e avisar outros
sistemas, por eventos, quando algo muda, sem que este serviço precise
conhecer quem consome.

## Quem usa
- Sistemas internos de Gente & Gestão, que chamam a API.
- Outros sistemas do banco, que consomem os eventos.
- O time de engenharia, que vai evoluir o serviço com apoio de agentes de IA.

## Escopo desta entrega
- Cadastrar departamentos e cargos.
- Cadastrar, listar, buscar por departamento e inativar colaboradores.
- Publicar evento ao criar e ao inativar colaborador.
- Manter o histórico de mudanças de cada colaborador (`employee_events`).
- Kit de skills para agentes evoluírem o serviço no mesmo padrão.

## Fora de escopo
- Autenticação e autorização (assumidas por um gateway na frente do serviço).
  Riscos e caminho de evolução, junto com a correlação entre HTTP, outbox,
  Kafka e consumidores, na ADR 0017.
- Edição e reativação de colaborador.
- Edição e exclusão de departamento e cargo.
- Hierarquia de departamentos, gestor, folha, férias e benefícios.

## Requisitos não funcionais
- Domínio sem dependência de framework.
- Nenhum evento se perde se o serviço cair depois de salvar (outbox).
- Consumidores toleram receber o mesmo evento mais de uma vez.
- Logs estruturados, sem nome nem e-mail; apenas ids.
- Executa com containers (PostgreSQL + Kafka) e sem containers (H2 + Spring Events).
- Cobertura mínima de 80% de linhas.

## Como saberemos que deu certo
- Um sistema novo reage à entrada de um colaborador só consumindo o evento,
  sem mudança neste serviço.
- Uma pessoa nova no time cria um caso de uso com o kit de skills e o CI
  aprova sem ajuste manual de arquitetura.

## Perguntas em aberto
- Existe formato padrão de código de centro de custo no banco?
- Quais sistemas vão consumir os eventos primeiro?
