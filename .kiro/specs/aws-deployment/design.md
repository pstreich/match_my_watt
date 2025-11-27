# AWS Deployment Design

## Overview

This design outlines the deployment architecture for a full-stack application consisting of a Spring Boot backend and Quasar frontend to AWS. The architecture uses AWS managed services to provide a scalable, reliable, and maintainable deployment with minimal operational overhead.

**Architecture Components:**
- **Frontend**: Quasar SPA hosted on S3 and distributed via CloudFront
- **Backend**: Spring Boot application running on Elastic Beanstalk
- **Database**: PostgreSQL database on RDS
- **Networking**: VPC, security groups, and CORS configuration for secure communication

## Architecture

### High-Level Architecture Diagram

```
┌─────────────┐
│   Users     │
└──────┬──────┘
       │
       ▼
┌─────────────────┐
│   CloudFront    │ (CDN for Frontend)
│   Distribution  │
└────────┬────────┘
         │
         ├──────────────────┐
         │                  │
         ▼                  ▼
┌─────────────┐    ┌──────────────────┐
│  S3 Bucket  │    │ Elastic Beanstalk│
│  (Frontend) │    │    (Backend)     │
└─────────────┘    └────────┬─────────┘
                            │
                            ▼
                   ┌─────────────────┐
                   │   RDS Instance  │
                   │   (PostgreSQL)  │
                   └─────────────────┘
```

### Component Responsibilities

**S3 + CloudFront (Frontend)**
- Hosts static files (HTML, CSS, JS, images)
- Provides HTTPS access
- Handles client-side routing
- Caches content globally

**Elastic Beanstalk (Backend)**
- Runs Spring Boot JAR file
- Auto-scales based on load
- Manages application health
- Provides load balancing

**RDS (Database)**
- Persistent data storage
- Automated backups
- High availability option
- Managed updates

## Components and Interfaces

### Frontend Build Configuration

**Build Output**: `ui/wthack/dist/spa/`

**Environment Configuration**: 
- API base URL must be configured at build time
- Create environment-specific configuration files

**File**: `ui/wthack/src/config/api.js`
```javascript
export const API_BASE_URL = process.env.VUE_APP_API_URL || 'http://localhost:8080'
```

### Backend Build Configuration

**Build Command**: `mvn clean package -DskipTests=false`

**Build Output**: `backend/wthack/target/wthack-0.0.1-SNAPSHOT.jar`

**Application Properties**:
- Database connection configured via environment variables
- Server port configuration
- CORS configuration for frontend domain

**File**: `backend/wthack/src/main/resources/application-prod.properties`
```properties
spring.datasource.url=${RDS_HOSTNAME}
spring.datasource.username=${RDS_USERNAME}
spring.datasource.password=${RDS_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
server.port=5000
```

### AWS Service Configurations

#### S3 Bucket Configuration

**Bucket Name**: `wthack-frontend-{unique-id}`

**Settings**:
- Static website hosting enabled
- Index document: `index.html`
- Error document: `index.html` (for SPA routing)
- Public read access via bucket policy

**Bucket Policy**:
```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Sid": "PublicReadGetObject",
    "Effect": "Allow",
    "Principal": "*",
    "Action": "s3:GetObject",
    "Resource": "arn:aws:s3:::wthack-frontend-{unique-id}/*"
  }]
}
```

#### CloudFront Distribution Configuration

**Origin**: S3 bucket website endpoint

**Settings**:
- Default root object: `index.html`
- Custom error responses: 403, 404 → `/index.html` (200 status)
- HTTPS only
- Compress objects automatically

#### Elastic Beanstalk Configuration

**Platform**: Java 21 running on Amazon Linux 2023

**Environment Type**: Load balanced, auto-scaling

**Instance Type**: t3.small (minimum)

**Environment Variables**:
```
RDS_HOSTNAME=jdbc:postgresql://{rds-endpoint}:5432/wthack
RDS_USERNAME={db-username}
RDS_PASSWORD={db-password}
SPRING_PROFILES_ACTIVE=prod
```

**Health Check**: `/actuator/health` endpoint

#### RDS Configuration

**Engine**: PostgreSQL 15

**Instance Class**: db.t3.micro (for development/testing)

**Storage**: 20 GB General Purpose SSD

**Settings**:
- Multi-AZ: No (for cost savings, enable for production)
- Public accessibility: No
- VPC security group: Allow access from Elastic Beanstalk security group
- Automated backups: 7 days retention

## Data Models

### Database Migration

The application currently uses H2 embedded database. For AWS deployment:

**Migration Steps**:
1. Add PostgreSQL driver dependency to pom.xml
2. Configure production profile with RDS connection
3. Use Hibernate auto-update for schema creation (development)
4. Consider Flyway or Liquibase for production schema management

**Updated pom.xml dependency**:
```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*


### Property Reflection

After reviewing the prework analysis, most deployment-related criteria are AWS infrastructure configuration steps rather than code properties. The testable properties focus on:
- Build scripts producing correct outputs
- Upload scripts preserving structure and setting correct metadata
- Application configuration using environment variables correctly
- CORS and routing configuration

Many criteria marked as "example" tests are actually verification steps for the deployment process rather than properties that need property-based testing.

### Correctness Properties

Property 1: Content-type headers for file uploads
*For any* file with extension .html, .css, .js, or .json, when uploaded to S3, the content-type header should be set to the appropriate MIME type
**Validates: Requirements 2.4**

Property 2: Directory structure preservation in S3
*For any* file path in the build output directory, the corresponding S3 object key should preserve the same relative path structure
**Validates: Requirements 3.2**

Property 3: SPA routing support for non-existent paths
*For any* non-existent path requested from the deployed frontend, the response should serve index.html to enable client-side routing
**Validates: Requirements 4.5**

## Error Handling

### Build Errors

- **Frontend Build Failure**: Display clear error messages from Quasar build process, check for Node.js version compatibility
- **Backend Build Failure**: Display Maven compilation errors, verify Java 21 is installed
- **Test Failures**: Prevent JAR creation if tests fail, display test failure details

### Deployment Errors

- **AWS Authentication Failure**: Verify AWS credentials are configured correctly, check IAM permissions
- **S3 Upload Failure**: Check bucket exists and is accessible, verify file permissions
- **Elastic Beanstalk Deployment Failure**: Check JAR file size limits, verify platform version compatibility
- **RDS Connection Failure**: Verify security group rules, check database credentials, ensure VPC configuration

### Runtime Errors

- **Database Connection Errors**: Application should log connection failures and retry with exponential backoff
- **CORS Errors**: Verify allowed origins are configured correctly in Spring Boot
- **Health Check Failures**: Elastic Beanstalk will restart unhealthy instances automatically

## Testing Strategy

### Unit Testing

Since this is primarily an infrastructure and deployment feature, traditional unit tests are limited. However, we can test:

- Configuration file parsing and validation
- Environment variable reading logic
- Build script functions (if modularized)
- CORS configuration in Spring Boot

### Property-Based Testing

Property-based testing is limited for deployment features, but we can test:

- Property 1: File upload content-type mapping for various file extensions
- Property 2: Path preservation logic for various directory structures

We will use fast-check for JavaScript/TypeScript property tests.

Property-based testing requirements:
- Each property test must run a minimum of 100 iterations
- Each test must be tagged with: `// Feature: aws-deployment, Property X: [property text]`

### Integration Testing

Integration tests will verify:
- Complete build process for both frontend and backend
- Upload scripts successfully transfer files to S3
- Deployed application is accessible via CloudFront URL
- Backend API is accessible via Elastic Beanstalk URL
- Frontend can successfully make API calls to backend
- Database connectivity from backend

### Manual Verification Steps

After deployment, manually verify:
1. Frontend loads correctly from CloudFront URL
2. All routes work (test SPA routing)
3. API endpoints respond correctly
4. Database operations work (create, read, update, delete)
5. CORS allows frontend-backend communication
6. HTTPS is enforced
7. Health check endpoint returns healthy status

## Implementation Notes

### AWS CLI Requirements

The deployment scripts will use AWS CLI v2. Required commands:
- `aws s3 sync` - Upload frontend files
- `aws s3api put-bucket-policy` - Configure bucket policy
- `aws cloudfront create-invalidation` - Clear CDN cache
- `aws elasticbeanstalk create-application-version` - Upload backend
- `aws elasticbeanstalk update-environment` - Deploy new version
- `aws rds describe-db-instances` - Get database endpoint

### Deployment Scripts Structure

**Frontend Deployment** (`scripts/deploy-frontend.sh`):
```bash
#!/bin/bash
# Build frontend
cd ui/wthack
npm install
npm run build

# Upload to S3
aws s3 sync dist/spa/ s3://wthack-frontend-${BUCKET_ID}/ --delete

# Invalidate CloudFront cache
aws cloudfront create-invalidation --distribution-id ${DISTRIBUTION_ID} --paths "/*"
```

**Backend Deployment** (`scripts/deploy-backend.sh`):
```bash
#!/bin/bash
# Build backend
cd backend/wthack
./mvnw clean package

# Create application version
aws elasticbeanstalk create-application-version \
  --application-name wthack-backend \
  --version-label v${VERSION} \
  --source-bundle S3Bucket="elasticbeanstalk-artifacts",S3Key="wthack-${VERSION}.jar"

# Update environment
aws elasticbeanstalk update-environment \
  --environment-name wthack-backend-prod \
  --version-label v${VERSION}
```

### Environment Variables Configuration

**Frontend** (`.env.production`):
```
VUE_APP_API_URL=https://wthack-backend.elasticbeanstalk.com
```

**Backend** (Elastic Beanstalk environment):
```
RDS_HOSTNAME=jdbc:postgresql://wthack-db.xxxxx.us-east-1.rds.amazonaws.com:5432/wthack
RDS_USERNAME=admin
RDS_PASSWORD=<secure-password>
SPRING_PROFILES_ACTIVE=prod
ALLOWED_ORIGINS=https://d1234567890.cloudfront.net
```

### CORS Configuration

**Spring Boot** (`backend/wthack/src/main/java/com/wthack/config/WebConfig.java`):
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    @Value("${allowed.origins}")
    private String allowedOrigins;
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins.split(","))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

### Database Configuration

**Production Profile** (`application-prod.properties`):
```properties
spring.datasource.url=${RDS_HOSTNAME}
spring.datasource.username=${RDS_USERNAME}
spring.datasource.password=${RDS_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Connection pool settings
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
```

### Security Considerations

1. **Secrets Management**: Use AWS Secrets Manager or Parameter Store for sensitive values
2. **IAM Roles**: Use IAM roles for Elastic Beanstalk instead of hardcoded credentials
3. **Security Groups**: Restrict RDS access to only Elastic Beanstalk security group
4. **HTTPS Only**: Enforce HTTPS on CloudFront and Elastic Beanstalk
5. **Bucket Policies**: Limit S3 bucket access to CloudFront origin access identity

### Cost Optimization

- Use t3.micro/t3.small instances for development
- Enable auto-scaling with min 1, max 2 instances
- Use single-AZ RDS for development (Multi-AZ for production)
- Set CloudFront TTL appropriately to reduce origin requests
- Clean up old Elastic Beanstalk application versions

## Future Enhancements

- CI/CD pipeline with GitHub Actions or AWS CodePipeline
- Blue-green deployments for zero-downtime updates
- Custom domain names with Route 53
- SSL certificates with AWS Certificate Manager
- Application monitoring with CloudWatch
- Centralized logging with CloudWatch Logs
- Database migration tool (Flyway/Liquibase)
- Automated backup and disaster recovery procedures
- Multi-region deployment for high availability
