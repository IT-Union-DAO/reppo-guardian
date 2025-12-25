# Discord Anti-Scam Bot Dockerfile
# Based on tg-admin bot patterns for deployment

FROM eclipse-temurin:21-jdk-alpine

# Install curl for health checks
RUN apk add --no-cache curl

# Set working directory
WORKDIR /app

# Copy pre-built JAR file
COPY build/libs/reppo-guardian-all.jar app.jar

# Create non-root user for security
RUN addgroup -S -g 1001 botgroup && \
    adduser -S -u 1001 -G botgroup botuser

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