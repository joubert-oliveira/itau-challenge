# Execução em container (ADR 0016). Duas etapas: compila e separa o jar em
# camadas; a imagem final leva só a aplicação e roda sem root.

FROM amazoncorretto:21-alpine AS build
WORKDIR /workspace

# Wrapper e scripts do build primeiro: as dependências ficam em cache e só
# baixam de novo quando o build muda.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY config config
RUN ./gradlew dependencies --no-daemon --console=plain > /dev/null

# Os testes rodam no CI; aqui só o jar.
COPY src src
RUN ./gradlew bootJar --no-daemon --console=plain \
    && JAR=$(find build/libs -name '*.jar' ! -name '*-plain.jar') \
    && java -Djarmode=tools -jar "$JAR" extract --layers --launcher --destination extracted

# Só o JRE na imagem final, sem compilador nem jlink (ADR 0019). Alpine
# mantém o wget do healthcheck do compose e o adduser.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S people && adduser -S people -G people

# Uma camada por grupo, da que menos muda para a que mais muda: uma mudança
# no código não refaz a camada das dependências.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER people
EXPOSE 8080
# Heap proporcional ao limite de memória do container.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
