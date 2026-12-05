# Stage 1: Build the jar with Maven
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run the compiled application in a lightweight JRE image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/bond-pricing-engine-1.0.0-jar-with-dependencies.jar app.jar
COPY sample-input.json sample-input.json

# One-command execution routine per Yubi mandates
ENTRYPOINT ["java", "-jar", "app.jar", "sample-input.json"]

