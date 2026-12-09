---
🧪 Desafio Técnico para Engenheiro(a) de Software Sênior – Banco

🎯 Objetivo

Este desafio tem como objetivo avaliar a sua capacidade de propor, projetar e implementar uma solução técnica completa utilizando Java com Spring Boot, aplicando princípios sólidos de arquitetura de software como DDD, Clean/Hexagonal Architecture, SOLID, testes automatizados, práticas modernas de engenharia e entrega contínua.

Você deverá demonstrar maturidade técnica, clareza arquitetural, domínio de boas práticas e visão de engenharia.

Em nível sênior, esperamos também que você saiba transformar os padrões do projeto em ferramentas para agentes de IA, de modo que o time consiga ampliar o sistema com consistência, com ou sem você por perto.

O que é avaliado: o software entregue e o kit de skills que o acompanha. Os dois fazem parte da entrega.

🤖 Desenvolvimento com Agentes de IA
O que esperamos

Partimos do princípio de que você vai usar agentes de IA. Em nível sênior, avaliamos se você:

Conduz o trabalho pela especificação, e não pelo prompt
Codifica os padrões do projeto em skills reutilizáveis, em vez de repetir instruções a cada conversa
Garante qualidade de forma sistêmica, sem depender só da sua revisão
Pensa no time e na evolução do sistema, não apenas nesta entrega
Domina o que foi entregue: consegue explicar e defender qualquer parte do código sem o agente

Use as ferramentas que preferir. A ferramenta não conta ponto; o desenho e o discernimento contam.

⚠️ Vibe coding não é o que buscamos. Em nível sênior, aceitar saída de agente sem verificação é falha de engenharia, não atalho.

📄 Artefatos (obrigatórios)
docs/prd.md
docs/spec.md
docs/adr/

O conteúdo, o formato e a relação entre eles ficam a seu critério.

🧰 Kit de Engenharia com Agentes (obrigatório)

Este serviço é o ponto de partida de um sistema que vai crescer: novos módulos, novas regras e novas integrações assíncronas com outros sistemas do banco. Quem vier depois de você, pessoa ou agente, precisa conseguir evoluí-lo sem quebrar o que foi construído.

Crie as skills que você considera necessárias para isso. Não existe lista mínima nem modelo: a escolha faz parte da avaliação.

Para cada skill, documente:

O problema que ela resolve e por que ela existe
Por que você escolheu esse recorte (e não juntar ou dividir de outro jeito)
Como ela se conecta com as outras skills e com as decisões de arquitetura do projeto
Como ela deve evoluir quando o sistema ou os padrões mudarem

Documente também:

As skills que você considerou e decidiu não criar, e por quê
Como outra pessoa do time usaria o kit para evoluir o sistema
Que dados nunca devem chegar ao modelo no contexto do banco, e que permissões o agente tem neste projeto
Prova de uso

O kit precisa ter sido usado para construir partes relevantes do próprio sistema. Guarde as evidências: PRs, commits e sessões exportadas em docs/ai-sessions/ (sem dados sensíveis). Registre o que deu errado na primeira versão das skills e como você as ajustou.

Salvaguardas

Skills ajudam o agente a acertar, mas não garantem que um erro não vai passar. Implemente as salvaguardas automáticas que você julgar necessárias para que nem pessoas nem agentes quebrem os padrões do projeto, e explique a escolha.

📓 AI_USAGE.md — Diário de engenharia com agentes (obrigatório)

A documentação do kit descreve o desenho; o AI_USAGE.md conta o que aconteceu de verdade. Use esta estrutura:

# Diário de engenharia com agentes

## 1. Setup
- Ferramentas e modelos, e por que cada um
- O que foi configurado no agente (contexto, skills, automações, integrações) e por quê

## 2. Divisão do trabalho
| Parte | Skill / agente livre / eu / ambos | Por quê |
|---|---|---|
Inclua como foi o início, antes de as skills existirem, e quando você decidiu criar cada uma.

## 3. Decisões
| # | Decisão | O que o agente sugeriu | O que eu decidi | Por quê | Referência |
|---|---|---|---|---|---|

## 4. Intervenções (mínimo 5)
- O que o agente fez:
- Como foi detectado:
- Como corrigi:
- O que mudei para que não acontecesse de novo:

## 5. Evolução das skills
O que mudou em cada skill entre a primeira versão e a final, e por quê.

## 6. Prompts e skills
- 2 instruções de skill ou prompts que funcionaram (na íntegra) e por quê
- 1 que falhou e como foi reescrito

## 7. Verificação
Como você garante a correção do que o agente entrega, além dos testes gerados por ele mesmo.

## 8. O que eu não deleguei, e por quê

## 9. Números
- Tempo total aproximado
- % estimada de código escrito por agentes
- Custo estimado (tokens ou US$), se souber

## 10. O que eu faria diferente
📘 Cenário

O time de Gente & Gestão do banco precisa de um serviço backend responsável por:

Gerenciar colaboradores
Controlar a estrutura organizacional (departamentos e cargos)
Disparar eventos assíncronos a partir das ações internas (ex: novo colaborador cadastrado)
Permitir extensibilidade futura com mínimo acoplamento

🧱 Requisitos funcionais
Entidades obrigatórias:

Employee

id, name, email, departmentId, positionId, createdAt, status

Department

id, name, costCenterCode

Position

id, title, level (ex: Junior, Pleno, Sênior)

Endpoints obrigatórios:
GET /employees
POST /employees
DELETE /employees/{id}
GET /employees/search?department=RH
POST /departments
POST /positions

🔄 Comunicação assíncrona (obrigatória)

Implemente eventos de domínio assíncronos utilizando pelo menos uma das abordagens abaixo:

Spring Events com @Async
Spring Cloud Stream
Apache Kafka (preferido)
RabbitMQ

Eventos obrigatórios:
Ao criar um colaborador, dispare um evento EmployeeCreatedEvent
Ao inativar um colaborador, dispare EmployeeStatusChangedEvent
Crie consumidores (internos) que escutam esses eventos para:
Gerar logs customizados
Atualizar uma tabela de histórico de mudanças (ex: employee_events)

🧠 Arquitetura obrigatória
Aplicar DDD real com entidades ricas, agregados, value objects e services de domínio
Utilizar Clean Architecture ou Hexagonal Architecture
Separar claramente as camadas: domain, application, infrastructure, interfaces
O domínio não deve depender de frameworks

💾 Persistência
A aplicação deve utilizar JPA
Pode ser usada uma das seguintes opções de banco de dados:
PostgreSQL (preferencial para produção ou uso real)
H2 (em memória) para testes e execução local simplificada
Migrations obrigatórias com Flyway ou Liquibase
Scripts versionados na pasta resources/db/migration

🧪 Testes
Testes unitários obrigatórios com alta cobertura na camada de domínio e serviços de aplicação
Testes de integração com banco real (recomenda-se Testcontainers)
Testes de eventos (publicação e consumo)
Cobertura mínima sugerida: 80%

🐳 Containerização
A aplicação deve estar pronta para execução via Docker
Forneça um Dockerfile funcional
Forneça um docker-compose.yml com PostgreSQL configurado (mesmo que opcional)
Deve ser possível rodar a aplicação localmente com ou sem o container

📚 README.md (obrigatório)

Deve conter:

Explicação da arquitetura adotada
Instruções para build, testes e execução local
Como rodar com Docker e Docker Compose
Exemplos de chamadas da API
Link para Swagger
Descrição do funcionamento dos eventos assíncronos
Indicação clara de qual banco de dados está sendo usado por padrão (H2 ou PostgreSQL)
Onde está a documentação do kit de skills
Link para o AI_USAGE.md

💡 Diferenciais técnicos (bem avaliados)
Implementação de Outbox Pattern
Observabilidade com Spring Actuator e logs estruturados
Mensageria desacoplada via interfaces de publicação/consumo
Versionamento de API com URI ou headers
Integração contínua (GitHub Actions, GitLab CI, etc.)
Diagrama da arquitetura (em PlantUML, Markdown ou imagem)
Uma forma de verificar se as suas skills continuam produzindo resultado correto ao longo do tempo

📦 Entrega
Suba o projeto completo em um repositório Git público (GitHub, GitLab, etc.), com histórico de commits e PRs preservados
Envie o link do repositório para a equipe técnica avaliadora do banco

❓Dúvidas?

Entre em contato com o responsável técnico do banco.
