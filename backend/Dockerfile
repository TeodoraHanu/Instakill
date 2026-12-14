# Stage 1: Build the application
FROM docker.io/library/gradle:jdk23-jammy AS build
WORKDIR /build

COPY gradlew gradlew
COPY build.gradle.kts settings.gradle.kts ./
COPY gradle/ gradle
COPY src src
COPY media media

RUN gradle assemble --no-daemon

# Stage 2: Run the application
FROM docker.io/library/eclipse-temurin:23-jre
WORKDIR /app

COPY --from=build /build/build/libs/*.jar app.jar
COPY --from=build /build/media media

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]