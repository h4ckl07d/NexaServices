# ── Build stage ──────────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /build

# Copy dependency manifest first for layer caching
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Copy source and build
COPY src ./src
RUN mvn package -DskipTests -q

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:25-jre-noble AS runtime

WORKDIR /app

# Create a non-root user to run the application. The Compose healthcheck uses
# bash's built-in TCP support, so no extra runtime packages are required.
RUN addgroup --system nexaapp && adduser --system --ingroup nexaapp nexaapp

# Document storage directory — populated by Docker volume at runtime
# Instructor-only synthetic fixture for the bounded path-resolution scenario.
RUN mkdir -p /app/documents /tmp/nexa-lab-fixtures \
    && printf '%s\n' 'Synthetic Nexa Services laboratory fixture.' > /tmp/nexa-lab-fixtures/traversal-target.txt \
    && chown -R nexaapp:nexaapp /app/documents /tmp/nexa-lab-fixtures \
    && chmod 0644 /tmp/nexa-lab-fixtures/traversal-target.txt

COPY --from=build /build/target/*.jar app.jar
RUN chown nexaapp:nexaapp app.jar

USER nexaapp

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
