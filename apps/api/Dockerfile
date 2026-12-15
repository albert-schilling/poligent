# Backend image. Build from the repo root:
#   docker build -f apps/api/Dockerfile .

# Stage 1: build the runnable jar with the full JDK.
FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /src

# Gradle wrapper and settings first, so this layer stays cached.
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle/ gradle/

COPY apps/api/ apps/api/
RUN ./gradlew :api:bootJar --no-daemon

# Stage 2: run it on the smaller JRE, without build tools or sources.
FROM eclipse-temurin:25-jre-noble
WORKDIR /app
COPY --from=build /src/apps/api/build/libs/*.jar app.jar

# Run as a non-root user.
USER ubuntu
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
