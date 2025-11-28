# Deploy to AWS - Quick Guide

## Prerequisites

- Docker installed
- AWS CLI configured
- AWS account with ECR and ECS access

## Step 1: Build Docker Image

```bash
# Build the image
docker build -t wthack:latest .

# Test locally (optional)
docker run -p 8080:8080 wthack:latest
# Visit http://localhost:8080
```

## Step 2: Push to AWS ECR

```bash
# Set your AWS region and account ID
AWS_REGION=us-east-1
AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)

# Create ECR repository (first time only)
aws ecr create-repository --repository-name wthack --region $AWS_REGION

# Login to ECR
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com

# Tag image
docker tag wthack:latest $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/wthack:latest

# Push to ECR
docker push $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/wthack:latest
```

## Step 3: Deploy to AWS ECS Fargate

### Option A: Using AWS Console

1. Go to ECS Console
2. Create a new cluster (Fargate)
3. Create a task definition:
   - Container image: `<account-id>.dkr.ecr.us-east-1.amazonaws.com/wthack:latest`
   - Port: 8080
   - CPU: 0.5 vCPU
   - Memory: 1 GB
4. Create a service
5. Access via the public IP

### Option B: Using AWS CLI

```bash
# Create ECS cluster
aws ecs create-cluster --cluster-name wthack-cluster --region $AWS_REGION

# Create task definition (see task-definition.json below)
aws ecs register-task-definition --cli-input-json file://task-definition.json --region $AWS_REGION

# Get default VPC and subnets
VPC_ID=$(aws ec2 describe-vpcs --filters "Name=isDefault,Values=true" --query "Vpcs[0].VpcId" --output text --region $AWS_REGION)
SUBNET_IDS=$(aws ec2 describe-subnets --filters "Name=vpc-id,Values=$VPC_ID" --query "Subnets[*].SubnetId" --output text --region $AWS_REGION | tr '\t' ',')

# Create security group
SG_ID=$(aws ec2 create-security-group \
  --group-name wthack-sg \
  --description "Security group for WTHack" \
  --vpc-id $VPC_ID \
  --region $AWS_REGION \
  --query 'GroupId' \
  --output text)

# Allow inbound HTTP traffic
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 8080 \
  --cidr 0.0.0.0/0 \
  --region $AWS_REGION

# Create ECS service
aws ecs create-service \
  --cluster wthack-cluster \
  --service-name wthack-service \
  --task-definition wthack-task \
  --desired-count 1 \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[$SUBNET_IDS],securityGroups=[$SG_ID],assignPublicIp=ENABLED}" \
  --region $AWS_REGION
```

## Task Definition (task-definition.json)

Create this file in your project root:

```json
{
  "family": "wthack-task",
  "networkMode": "awsvpc",
  "requiresCompatibilities": ["FARGATE"],
  "cpu": "512",
  "memory": "1024",
  "executionRoleArn": "arn:aws:iam::<ACCOUNT_ID>:role/ecsTaskExecutionRole",
  "containerDefinitions": [
    {
      "name": "wthack",
      "image": "<ACCOUNT_ID>.dkr.ecr.us-east-1.amazonaws.com/wthack:latest",
      "portMappings": [
        {
          "containerPort": 8080,
          "protocol": "tcp"
        }
      ],
      "environment": [
        {
          "name": "SPRING_PROFILES_ACTIVE",
          "value": "default"
        },
        {
          "name": "ALLOWED_ORIGINS",
          "value": "*"
        }
      ],
      "logConfiguration": {
        "logDriver": "awslogs",
        "options": {
          "awslogs-group": "/ecs/wthack-task",
          "awslogs-region": "us-east-1",
          "awslogs-stream-prefix": "ecs",
          "awslogs-create-group": "true"
        }
      },
      "healthCheck": {
        "command": ["CMD-SHELL", "wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1"],
        "interval": 30,
        "timeout": 5,
        "retries": 3,
        "startPeriod": 60
      }
    }
  ]
}
```

## Step 4: Get Your Application URL

```bash
# List tasks
TASK_ARN=$(aws ecs list-tasks --cluster wthack-cluster --service-name wthack-service --region $AWS_REGION --query 'taskArns[0]' --output text)

# Get task details
aws ecs describe-tasks --cluster wthack-cluster --tasks $TASK_ARN --region $AWS_REGION --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' --output text

# Get public IP
ENI_ID=$(aws ecs describe-tasks --cluster wthack-cluster --tasks $TASK_ARN --region $AWS_REGION --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' --output text)
PUBLIC_IP=$(aws ec2 describe-network-interfaces --network-interface-ids $ENI_ID --query 'NetworkInterfaces[0].Association.PublicIp' --output text --region $AWS_REGION)

echo "Application URL: http://$PUBLIC_IP:8080"
```

## Step 5: Access Your Application

Visit: `http://<PUBLIC_IP>:8080`

## Environment Variables

You can set these when creating the ECS service:

- `SPRING_PROFILES_ACTIVE`: `default` or `prod`
- `ALLOWED_ORIGINS`: CORS origins (use `*` for development)
- `SERVER_PORT`: Port (default: 8080)

## Updating the Application

```bash
# Build new image
docker build -t wthack:latest .

# Tag and push
docker tag wthack:latest $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/wthack:latest
docker push $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/wthack:latest

# Force new deployment
aws ecs update-service \
  --cluster wthack-cluster \
  --service wthack-service \
  --force-new-deployment \
  --region $AWS_REGION
```

## Cleanup

```bash
# Delete service
aws ecs update-service --cluster wthack-cluster --service wthack-service --desired-count 0 --region $AWS_REGION
aws ecs delete-service --cluster wthack-cluster --service wthack-service --region $AWS_REGION

# Delete cluster
aws ecs delete-cluster --cluster wthack-cluster --region $AWS_REGION

# Delete security group
aws ec2 delete-security-group --group-id $SG_ID --region $AWS_REGION

# Delete ECR repository
aws ecr delete-repository --repository-name wthack --force --region $AWS_REGION
```

## Cost Estimate

- ECS Fargate (0.5 vCPU, 1 GB): ~$15/month
- Data transfer: ~$1/month
- **Total: ~$16/month**

## Troubleshooting

### Container won't start
```bash
# Check logs
aws logs tail /ecs/wthack-task --follow --region $AWS_REGION
```

### Can't access application
- Check security group allows port 8080
- Verify task is running: `aws ecs describe-services --cluster wthack-cluster --services wthack-service`
- Check public IP is assigned

### Health check failing
- Wait 60 seconds for application to start
- Check logs for errors
- Verify actuator endpoint is enabled

## Production Recommendations

1. **Use Application Load Balancer**: For HTTPS and better routing
2. **Custom Domain**: Use Route 53 for custom domain
3. **SSL Certificate**: Use ACM for free SSL
4. **Auto-scaling**: Configure based on CPU/memory
5. **CloudWatch Alarms**: Set up monitoring
6. **Secrets Manager**: Store sensitive data securely
