# Docker Deployment Guide

This guide explains how to build and run the WTHack application using Docker.

## Prerequisites

- Docker 20.10 or higher
- Docker Compose 2.0 or higher (optional, for local development with PostgreSQL)

## Quick Start with Docker Compose

The easiest way to run the application locally with a PostgreSQL database:

```bash
# Build and start all services
docker-compose up --build

# Or run in detached mode
docker-compose up -d --build

# View logs
docker-compose logs -f

# Stop services
docker-compose down

# Stop and remove volumes (clears database)
docker-compose down -v
```

The application will be available at: http://localhost:8080

## Building the Docker Image

To build just the Docker image:

```bash
docker build -t wthack:latest .
```

## Running with Docker (H2 Database)

To run the container with the embedded H2 database:

```bash
docker run -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=default \
  -e ALLOWED_ORIGINS=http://localhost:8080 \
  wthack:latest
```

## Running with Docker (PostgreSQL)

To run with an external PostgreSQL database:

```bash
docker run -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e RDS_HOSTNAME=jdbc:postgresql://your-db-host:5432/wthack \
  -e RDS_USERNAME=your-username \
  -e RDS_PASSWORD=your-password \
  -e ALLOWED_ORIGINS=http://localhost:8080 \
  wthack:latest
```

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Spring profile (default/prod) | `prod` |
| `SERVER_PORT` | Application port | `8080` |
| `RDS_HOSTNAME` | PostgreSQL JDBC URL | - |
| `RDS_USERNAME` | Database username | - |
| `RDS_PASSWORD` | Database password | - |
| `ALLOWED_ORIGINS` | CORS allowed origins (comma-separated) | - |

## Health Check

The application includes a health check endpoint:

```bash
curl http://localhost:8080/actuator/health
```

## Multi-Stage Build Details

The Dockerfile uses a multi-stage build process:

1. **Frontend Build Stage**: Builds the Quasar/Vue.js frontend
   - Uses Node.js 20 Alpine
   - Installs dependencies and builds production assets
   - Output: `dist/spa` directory

2. **Backend Build Stage**: Builds the Spring Boot backend
   - Uses Maven 3.9 with Eclipse Temurin 21
   - Compiles Java code and packages as JAR
   - Output: executable JAR file

3. **Runtime Stage**: Creates the final image
   - Uses Eclipse Temurin 21 JRE Alpine (minimal)
   - Copies frontend static files
   - Copies backend JAR
   - Configures Spring Boot to serve static files
   - Total image size: ~300MB

## Production Deployment

For production deployment:

1. Build the image:
   ```bash
   docker build -t wthack:v1.0.0 .
   ```

2. Tag for your registry:
   ```bash
   docker tag wthack:v1.0.0 your-registry/wthack:v1.0.0
   ```

3. Push to registry:
   ```bash
   docker push your-registry/wthack:v1.0.0
   ```

4. Deploy with proper environment variables for your database and CORS settings.

## Troubleshooting

### Frontend not loading
- Check that static files are being served: `curl http://localhost:8080/index.html`
- Verify CORS settings if accessing from different domain

### Database connection issues
- Ensure PostgreSQL is running and accessible
- Verify connection string format: `jdbc:postgresql://host:port/database`
- Check credentials are correct

### Port conflicts
- Change the host port: `docker run -p 9090:8080 ...`
- Or change the container port with `SERVER_PORT` environment variable

## Development Tips

- Use Docker Compose for local development with PostgreSQL
- Mount volumes for hot-reloading (not recommended for production)
- Use `docker-compose logs -f app` to view application logs
- Access H2 console in development: http://localhost:8080/h2-console
