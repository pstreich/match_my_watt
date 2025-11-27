# Implementation Plan

- [x] 1. Add PostgreSQL dependency and production configuration to backend





  - Add PostgreSQL driver dependency to pom.xml
  - Create application-prod.properties with RDS configuration placeholders
  - Create WebConfig class for CORS configuration
  - Update application to read ALLOWED_ORIGINS from environment variable
  - _Requirements: 7.4, 8.3_

- [x] 1.1 Write unit test for CORS configuration


  - Test that CORS configuration reads from environment variable
  - Test that multiple origins can be configured
  - _Requirements: 8.3_

- [ ] 2. Create frontend API configuration
  - Create src/config/api.js with API_BASE_URL from environment variable
  - Update axios configuration to use API_BASE_URL
  - Create .env.production file with production API URL placeholder
  - _Requirements: 8.1_

- [ ] 2.1 Write unit test for API configuration
  - Test that API base URL is read from environment variable
  - Test fallback to localhost for development
  - _Requirements: 8.1_

- [ ] 3. Create frontend build script
  - Create scripts/build-frontend.sh for building Quasar application
  - Script should install dependencies and run production build
  - Script should verify build output exists in dist/spa directory
  - Make script executable
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [ ] 3.1 Write test for frontend build script
  - Test that script produces output in correct directory
  - Test that built files are minified
  - Test that assets are included
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [ ] 4. Create backend build script
  - Create scripts/build-backend.sh for building Spring Boot JAR
  - Script should run Maven clean package with tests
  - Script should verify JAR file exists in target directory
  - Make script executable
  - _Requirements: 5.1, 5.2, 5.3, 5.4_

- [ ] 4.1 Write test for backend build script
  - Test that script produces JAR in correct location
  - Test that tests run before JAR creation
  - Test that JAR is executable
  - _Requirements: 5.1, 5.2, 5.3, 5.4_

- [ ] 5. Create S3 upload script with content-type handling
  - Create scripts/upload-to-s3.sh for uploading frontend files
  - Implement content-type mapping for .html, .css, .js, .json files
  - Script should sync dist/spa directory to S3 bucket
  - Script should preserve directory structure
  - Script should accept bucket name as parameter
  - Make script executable
  - _Requirements: 2.4, 3.1, 3.2, 3.3, 3.4_

- [ ] 5.1 Write property test for content-type mapping
  - **Property 1: Content-type headers for file uploads**
  - **Validates: Requirements 2.4**

- [ ] 5.2 Write property test for directory structure preservation
  - **Property 2: Directory structure preservation in S3**
  - **Validates: Requirements 3.2**

- [ ] 5.3 Write unit tests for S3 upload script
  - Test that all files are uploaded
  - Test that existing files are overwritten
  - Test that upload completion is confirmed
  - _Requirements: 3.1, 3.3, 3.4_

- [ ] 6. Create Elastic Beanstalk deployment script
  - Create scripts/deploy-backend.sh for deploying JAR to Elastic Beanstalk
  - Script should create application version with timestamp
  - Script should update environment with new version
  - Script should accept application and environment names as parameters
  - Make script executable
  - _Requirements: 6.2_

- [ ] 6.1 Write test for deployment script
  - Test that script executes without errors
  - Test that version label is generated correctly
  - _Requirements: 6.2_

- [ ] 7. Create CloudFront invalidation script
  - Create scripts/invalidate-cloudfront.sh for clearing CDN cache
  - Script should create invalidation for all paths (/*) 
  - Script should accept distribution ID as parameter
  - Make script executable
  - _Requirements: 4.3_

- [ ] 8. Create master deployment script
  - Create scripts/deploy-all.sh that orchestrates full deployment
  - Script should build frontend and backend
  - Script should upload frontend to S3
  - Script should deploy backend to Elastic Beanstalk
  - Script should invalidate CloudFront cache
  - Script should accept all necessary parameters
  - Make script executable
  - _Requirements: 9.1, 9.2_

- [ ] 8.1 Write test for master deployment script
  - Test that script calls all sub-scripts in correct order
  - Test that script handles errors appropriately
  - _Requirements: 9.1, 9.2_

- [ ] 9. Create AWS infrastructure setup documentation
  - Create docs/aws-setup.md with step-by-step instructions
  - Document S3 bucket creation and configuration
  - Document CloudFront distribution setup
  - Document Elastic Beanstalk application and environment creation
  - Document RDS instance creation and security group configuration
  - Document IAM permissions required
  - Document environment variables configuration
  - _Requirements: 9.3, 9.4, 9.5_

- [ ] 10. Create deployment guide documentation
  - Create docs/deployment-guide.md with deployment instructions
  - Document initial deployment steps
  - Document subsequent deployment steps
  - Document how to configure environment variables
  - Document how to verify successful deployment
  - Document troubleshooting common issues
  - _Requirements: 9.3, 9.4_

- [ ] 11. Add health check endpoint to backend
  - Verify Spring Boot Actuator is configured
  - Ensure /actuator/health endpoint is accessible
  - Configure health check to verify database connectivity
  - _Requirements: 6.5_

- [ ] 11.1 Write test for health check endpoint
  - Test that health endpoint returns 200 status
  - Test that health endpoint includes database status
  - _Requirements: 6.5_

- [ ] 12. Create environment configuration template files
  - Create .env.production.template for frontend with placeholder values
  - Create application-prod.properties.template for backend with placeholder values
  - Document what values need to be filled in
  - _Requirements: 6.4, 8.1_

- [ ] 13. Write integration tests for deployed application
  - Test that frontend is accessible via HTTPS
  - Test that SPA routing works for non-existent paths (Property 3)
  - Test that backend API is accessible
  - Test that frontend can make API calls to backend
  - Test that CORS allows cross-origin requests
  - _Requirements: 4.4, 4.5, 8.4_

- [ ] 14. Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.
