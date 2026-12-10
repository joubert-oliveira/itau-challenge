# 0016 — Execução com Docker Compose

- Status: Aceita
- Data: 2026-12-10

## Contexto
O critério de aceite 9 pede que a aplicação suba com `docker compose up`,
com PostgreSQL 18, Kafka e a aplicação no perfil `app` (ADR 0002). O
PostgreSQL exige uma senha, e o projeto proíbe senha em código ou
documentação (`CLAUDE.md`).

## Decisão
- **Senha:** vem de `POSTGRES_PASSWORD`, num `.env` fora do Git (o
  `.gitignore` já ignora `.env`). Sem ela, o compose para antes de subir,
  com uma mensagem que aponta para o README. Não há valor padrão.
- **Imagem da aplicação** (`Dockerfile`), em duas etapas:
  - a primeira compila com o Gradle Wrapper dentro do Docker, sem testes,
    que rodam no CI;
  - a segunda separa o jar em camadas (`-Djarmode=tools extract --layers`)
    e roda como usuário sem root, com o heap proporcional ao limite de
    memória do container.
- **Kafka:** `apache/kafka:4.4.0` (imagem JVM), um nó em modo KRaft. É a
  mesma versão dos testes de integração.
- **Rede:** só a porta 8080 da aplicação fica exposta. PostgreSQL e Kafka
  ficam na rede interna do compose; o Kafka tem um listener só.
- **Ordem de subida:** healthcheck nos três serviços; a aplicação só sobe
  com PostgreSQL e Kafka saudáveis, e fica saudável pelo
  `/actuator/health`.
- **Dados:** volume nomeado para o PostgreSQL. `down` mantém os dados;
  `down -v` apaga.
- **Verificação contínua:** o CI sobe o compose com uma senha aleatória e
  roda `scripts/compose-smoke.sh`. O script confere o health, cria
  departamento, cargo e colaborador, inativa o colaborador e espera as
  duas linhas no histórico, que só chegam pelo Kafka.

## Alternativas consideradas
- Senha padrão no compose (`${POSTGRES_PASSWORD:-...}`): sobe com um
  comando só, mas é senha escrita no código.
- PostgreSQL sem senha (`trust`) na rede interna: também sobe com um
  comando só, mas é um mau exemplo num serviço de dados pessoais.
- Copiar um jar compilado no host: build mais rápido, mas exige Java na
  máquina, e o `docker compose up` deixa de bastar.
- Expor também PostgreSQL e Kafka: facilita ferramentas no host, mas o
  Kafka precisaria de dois listeners e mais portas ficariam abertas.

## Consequências
- Antes do primeiro `docker compose up`, é preciso criar o `.env` com a
  senha. O critério 9 passa a ser "um arquivo e um comando".
- Para olhar o banco: `docker compose exec postgres psql -U people -d people`.
- O CI fica alguns minutos mais longo, em troca de o compose não quebrar
  sem ninguém perceber.
- O primeiro build da imagem baixa o Gradle e as dependências. Os
  seguintes reaproveitam a camada das dependências enquanto o build
  não muda.
