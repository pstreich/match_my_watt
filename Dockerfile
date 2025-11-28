# Multi-stage Dockerfile for WTHack Full-Stack Application
# Stage 1: Build Frontend
FROM node:20-alpine AS frontend-build

WORKDIR /app/frontend

# Copy entire frontend project (Quasar needs full project structure for prepare script)
COPY ui/wthack/ ./

# Install dependencies
RUN npm ci

# Build frontend for production
RUN npm run build

# Stage 2: Build Backend
FROM maven:3.9-eclipse-temurin-21-alpine AS backend-build

WORKDIR /app/backend

# Copy backend pom.xml and download dependencies (for caching)
COPY backend/wthack/pom.xml ./
RUN mvn dependency:go-offline -B

# Copy backend source
COPY backend/wthack/src ./src

# Build backend JAR (skip tests for faster builds)
RUN mvn clean package -DskipTests

# Stage 3: Runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy backend JAR from build stage
COPY --from=backend-build /app/backend/target/*.jar app.jar

# Copy frontend build from frontend-build stage to Spring Boot static resources
COPY --from=frontend-build /app/frontend/dist/spa /app/static

# Expose port
EXPOSE 8080

# Set environment variables (can be overridden at runtime)
ENV SPRING_PROFILES_ACTIVE=default
ENV SERVER_PORT=8080
ENV ALLOWED_ORIGINS=*

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
