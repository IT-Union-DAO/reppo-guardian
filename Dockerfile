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
# Using UID 1000 which is more common for host systems
RUN addgroup -S -g 1000 botgroup && \
    adduser -S -u 1000 -G botgroup botuser

# Create directories for data persistence with proper permissions
RUN mkdir -p /app/data /app/dataset && \
    chown -R botuser:botgroup /app && \
    chmod -R 755 /app

# Switch to non-root user
USER botuser

# Expose port (if needed for health checks)
EXPOSE 8080

# Run the application
CMD ["java", "-jar", "app.jar"]