# 0019 — Imagem final com JRE

- Status: Aceita
- Data: 2026-12-11

## Contexto
O Dockerfile (ADR 0016) usava `amazoncorretto:21-alpine` nas duas
etapas. Essa imagem traz o JDK completo, com `javac`, `jlink` e outras
ferramentas de desenvolvimento, que a aplicação não usa em execução. Uma
revisão crítica do código apontou que a imagem final só precisa de um JRE.

O Corretto não publica JRE sobre alpine; a variante sem ferramentas
(`amazoncorretto:21-al2023-headless`) usa o Amazon Linux 2023, é maior
(537 MB) e não tem `wget` nem `adduser`.

## Decisão
- A etapa final usa `eclipse-temurin:21-jre-alpine`. A etapa de build
  continua no `amazoncorretto:21-alpine`, que precisa do JDK para compilar.
- O resto do Dockerfile não muda: jar em camadas, usuário `people` sem
  root, `MaxRAMPercentage=75`.
- Resultado medido: a imagem da aplicação caiu de 628 MB para 437 MB
  (−30%), com o mesmo Java (21.0.13).

## Alternativas consideradas
- **Distroless** (`gcr.io/distroless/java21-debian12:nonroot`): menor
  superfície de ataque, sem shell nem gerenciador de pacotes. Mas o
  healthcheck do compose usa `wget`, que deixaria de existir, e o
  `docker exec` para investigar um problema também. Exigiria outro jeito
  de checar a saúde da aplicação.
- **JRE próprio com `jlink`**, a partir do Corretto: menor imagem e mesma
  distribuição do CI. Mas é preciso listar os módulos que o Spring usa, e
  um módulo esquecido só aparece em tempo de execução.
- **`amazoncorretto:21-al2023-headless`**: mantém a distribuição, mas é
  maior que a imagem atual e não tem as ferramentas do healthcheck.

## Consequências
- Imagem menor e sem compilador dentro do container.
- O CI testa com Corretto (`setup-java`), e o container roda com Temurin.
  As duas são builds do OpenJDK 21 certificados, na mesma versão; o
  compose no CI prova a imagem final a cada PR.
- Distroless ou `jlink` continuam como evolução, se o healthcheck passar a
  ser feito pela plataforma (ex.: Kubernetes) e não pelo compose.
