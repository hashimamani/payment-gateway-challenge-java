# Build stage
FROM gradle:8.2.1-jdk17 AS build
COPY --chown=gradle:gradle . /home/gradle/src
WORKDIR /home/gradle/src
# Use the wrapper to ensure consistent build environment
RUN ./gradlew build --no-daemon

# Run stage
FROM eclipse-temurin:17-jre
EXPOSE 8090
COPY --from=build /home/gradle/src/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
