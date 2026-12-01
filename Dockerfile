# ===== Stage 1: build =====
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copiar pom primeiro (cache de dependências)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar o restante do projeto e empacotar
COPY src ./src
RUN mvn package -DskipTests -B

# ===== Stage 2: runtime =====
FROM eclipse-temurin:21-jre
WORKDIR /app

# Criar usuário não-root para segurança
RUN groupadd -r spring && useradd -r -g spring spring

# Copiar apenas o JAR gerado
COPY --from=build /app/target/eventif-*.jar app.jar

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]