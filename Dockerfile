# ---- Build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copia só o wrapper e o pom primeiro para aproveitar o cache de dependências
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

COPY src src
# Os testes usam Testcontainers (exigem Docker), por isso ficam fora do build da imagem
RUN ./mvnw -q -DskipTests package

# ---- Runtime ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
COPY --from=build --chown=app:app /workspace/target/oficinatrack-*.jar app.jar
# UID numérico: o Kubernetes só valida "runAsNonRoot" quando o usuário é um número
USER 10001:10001

EXPOSE 8080
# Heap até 60% do limite de memória do container (sobra espaço para metaspace e threads).
# Em OutOfMemoryError o processo encerra e o orquestrador reinicia o container.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=60 -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
