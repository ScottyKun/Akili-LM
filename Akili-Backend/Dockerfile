# Image de production du backend Akili. Build depuis le dossier backend/ :
#   docker build -t akili-api .
#   docker run --env-file .env -p 8081:8081 akili-api

# --- Build ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# --- Runtime ---
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home akili
WORKDIR /app
COPY --from=build /build/target/akili-api.jar app.jar
USER akili
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
