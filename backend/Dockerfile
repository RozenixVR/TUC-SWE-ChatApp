# ---------- Build-Stufe: kompiliert das Spring-Boot-Projekt mit Maven ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Erst nur die pom.xml kopieren -> Abhaengigkeiten werden gecacht
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Laufzeit-Stufe: nur die Java-Runtime + fertige JAR ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home messenger
COPY --from=build /app/target/messenger.jar app.jar
USER messenger
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
