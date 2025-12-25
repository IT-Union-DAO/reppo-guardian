# Discord Anti-Scam Bot Dockerfile
# Based on tg-admin bot patterns for deployment

FROM openjdk:21-jdk-slim

# Install curl for health checks
RUN apt-get update && apt-get install -y curl

# Set working directory
WORKDIR /app

# Copy pre-built JAR file
COPY build/libs/reppo-guardian-all.jar app.jar

# Create non-root user for security
RUN addgroup --system --gid 1001 botgroup && \
    adduser --system --uid 1001 --gid 1001 botuser

# Create directories for data persistence
RUN mkdir -p /app/data /app/dataset && \
    chown -R botuser:botgroup /app

# Switch to non-root user
USER botuser

# Expose port (if needed for health checks)
EXPOSE 8080

# Health check - first try readiness probe, fallback to basic health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/ready || curl -f http://localhost:8080/health || exit 1

# Run the application
CMD ["java", "-jar", "app.jar"]