# Multi-stage Dockerfile for WTHack Full-Stack Application
# Stage 1: Build Frontend
FROM node:20-alpine AS frontend-build

WORKDIR /app/frontend

# Copy frontend package files
COPY ui/wthack/package*.json ./

# Install dependencies
RUN npm ci

# Copy frontend source
COPY ui/wthack/ ./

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

# Build backend JAR
RUN mvn clean package -DskipTests

# Stage 3: Runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install nginx for serving static files (optional, if you want separate serving)
# For this setup, we'll serve static files through Spring Boot

# Copy backend JAR from build stage
COPY --from=backend-build /app/backend/target/*.jar app.jar

# Copy frontend build from frontend-build stage to Spring Boot static resources
COPY --from=frontend-build /app/frontend/dist/spa /app/static

# Create a directory for Spring Boot to serve static files
RUN mkdir -p /app/public && cp -r /app/static/* /app/public/

# Expose port
EXPOSE 8080

# Set environment variables (can be overridden at runtime)
ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
