# Etapa 1: Build da aplicação com Maven e JDK 17
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src
COPY tests ./tests
RUN mvn -B -DskipTests clean package

# Etapa 2: Imagem final leve apenas com JRE 17 (ideal para o plano gratuito do Render)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/analise-credito-api.jar app.jar

EXPOSE 8080

# Usa a variável PORT injetada pelo Render e limita uso de RAM para evitar OOM no plano Free (512 MB)
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8080} -jar app.jar"]
