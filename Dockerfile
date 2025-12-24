# Build stage - has both Java and Node.js
FROM node:20-alpine AS builder

# Install OpenJDK for Gradle and pnpm for the frontend build
RUN apk add --no-cache openjdk21 && \
    npm install -g pnpm

WORKDIR /app

# Copy everything
COPY . .

# Make gradlew executable
RUN chmod +x ./gradlew

# Build the app
# This triggers the 'buildFrontend' task which requires pnpm
RUN ./gradlew build -x test

# Runtime stage - smaller, only Java runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the built JAR from builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

# Run the jar
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
