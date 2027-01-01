# Backend image. Build from the repo root:
#   docker build -f apps/api/Dockerfile .

# Stage 1: build the runnable jar with the full JDK.
FROM eclipse-temurin:25.0.5.1_2-jdk-noble@sha256:4b8048a40721206a8880e8cd3a6a699fb3d94be4afb5c8ff587bbd8b303149a1 AS build
WORKDIR /src

# Gradle wrapper and settings first, so this layer stays cached.
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle/ gradle/
# The license check in apps/api/build.gradle.kts needs both, also when only the jar is built.
COPY buildSrc/ buildSrc/
COPY tools/allowed-licenses.json tools/

COPY apps/api/ apps/api/
RUN ./gradlew :api:bootJar --no-daemon

# Stage 2: run it on the smaller JRE, without build tools or sources.
FROM eclipse-temurin:25.0.5.1_2-jre-noble@sha256:e1f573688f5faf6da5726c0edc3a52bfd8b160f512532ba3aa5a37a79d5c9ffb
WORKDIR /app
COPY --from=build /src/apps/api/build/libs/*.jar app.jar

# Run as a non-root user.
USER ubuntu
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
