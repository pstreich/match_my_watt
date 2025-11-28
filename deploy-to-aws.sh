#!/bin/bash
# Complete AWS ECS Deployment Script for WTHack
# Prerequisites: Docker image built, AWS CLI configured

set -e  # Exit on error

# Configuration
AWS_REGION="${AWS_REGION:-us-west-2}"
AWS_ACCOUNT_ID="${AWS_ACCOUNT_ID:-557294813089}"
IMAGE_NAME="${IMAGE_NAME:-wthack}"
CLUSTER_NAME="${CLUSTER_NAME:-wthack-cluster}"
SERVICE_NAME="${SERVICE_NAME:-wthack-service}"
TASK_FAMILY="${TASK_FAMILY:-wthack-task}"

echo "========================================"
echo "WTHack AWS ECS Deployment Script"
echo "========================================"
echo ""

# Step 1: Create ECR Repository
echo "[1/8] Creating ECR repository..."
if aws ecr describe-repositories --repository-names $IMAGE_NAME --region $AWS_REGION 2>/dev/null; then
    echo "✓ ECR repository already exists"
else
    aws ecr create-repository --repository-name $IMAGE_NAME --region $AWS_REGION
    echo "✓ ECR repository created"
fi

# Step 2: Login to ECR
echo "[2/8] Logging in to ECR..."
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com
echo "✓ Logged in to ECR"

# Step 3: Tag and Push Docker Image
echo "[3/8] Tagging and pushing Docker image..."
ECR_URI="$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/$IMAGE_NAME:latest"
docker tag $IMAGE_NAME:latest $ECR_URI
docker push $ECR_URI
echo "✓ Image pushed to ECR"

# Step 4: Create ECS Cluster
echo "[4/8] Creating ECS cluster..."
CLUSTER_STATUS=$(aws ecs describe-clusters --clusters $CLUSTER_NAME --region $AWS_REGION --query "clusters[0].status" --output text 2>/dev/null || echo "NONE")
if [ "$CLUSTER_STATUS" != "ACTIVE" ]; then
    aws ecs create-cluster --cluster-name $CLUSTER_NAME --region $AWS_REGION
    echo "✓ ECS cluster created"
else
    echo "✓ ECS cluster already exists"
fi

# Step 5: Create Task Definition
echo "[5/8] Creating task definition..."
cat > task-definition-temp.json <<EOF
{
  "family": "$TASK_FAMILY",
  "networkMode": "awsvpc",
  "requiresCompatibilities": ["FARGATE"],
  "cpu": "512",
  "memory": "1024",
  "executionRoleArn": "arn:aws:iam::${AWS_ACCOUNT_ID}:role/ecsTaskExecutionRole",
  "containerDefinitions": [
    {
      "name": "$IMAGE_NAME",
      "image": "$ECR_URI",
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
          "awslogs-group": "/ecs/$TASK_FAMILY",
          "awslogs-region": "$AWS_REGION",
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
EOF

aws ecs register-task-definition --cli-input-json file://task-definition-temp.json --region $AWS_REGION > /dev/null
rm task-definition-temp.json
echo "✓ Task definition registered"

# Step 6: Setup Networking
echo "[6/8] Setting up networking..."

# Get default VPC
VPC_ID=$(aws ec2 describe-vpcs --filters "Name=isDefault,Values=true" --query "Vpcs[0].VpcId" --output text --region $AWS_REGION)

# Get subnets
SUBNET_IDS=$(aws ec2 describe-subnets --filters "Name=vpc-id,Values=$VPC_ID" --query "Subnets[*].SubnetId" --output text --region $AWS_REGION | tr '\t' ',')

# Check if security group exists
SG_ID=$(aws ec2 describe-security-groups --filters "Name=group-name,Values=wthack-sg" "Name=vpc-id,Values=$VPC_ID" --query "SecurityGroups[0].GroupId" --output text --region $AWS_REGION 2>/dev/null || echo "None")

if [ "$SG_ID" = "None" ] || [ -z "$SG_ID" ]; then
    # Create security group
    SG_ID=$(aws ec2 create-security-group --group-name wthack-sg --description "Security group for WTHack" --vpc-id $VPC_ID --region $AWS_REGION --query 'GroupId' --output text)
    
    # Allow inbound HTTP traffic on port 8080
    aws ec2 authorize-security-group-ingress --group-id $SG_ID --protocol tcp --port 8080 --cidr 0.0.0.0/0 --region $AWS_REGION
    echo "✓ Security group created"
else
    echo "✓ Security group already exists"
fi

# Step 7: Create or Update ECS Service
echo "[7/8] Creating/updating ECS service..."

SERVICE_STATUS=$(aws ecs describe-services --cluster $CLUSTER_NAME --services $SERVICE_NAME --region $AWS_REGION --query "services[0].status" --output text 2>/dev/null || echo "NONE")

if [ "$SERVICE_STATUS" = "ACTIVE" ]; then
    echo "Service exists, forcing new deployment..."
    aws ecs update-service --cluster $CLUSTER_NAME --service $SERVICE_NAME --force-new-deployment --region $AWS_REGION > /dev/null
    echo "✓ Service updated with new deployment"
else
    aws ecs create-service \
        --cluster $CLUSTER_NAME \
        --service-name $SERVICE_NAME \
        --task-definition $TASK_FAMILY \
        --desired-count 1 \
        --launch-type FARGATE \
        --network-configuration "awsvpcConfiguration={subnets=[$SUBNET_IDS],securityGroups=[$SG_ID],assignPublicIp=ENABLED}" \
        --region $AWS_REGION > /dev/null
    echo "✓ ECS service created"
fi

# Step 8: Get Application URL
echo "[8/8] Getting application URL..."
echo "Waiting for task to start (this may take 30-60 seconds)..."

MAX_ATTEMPTS=12
ATTEMPT=0
PUBLIC_IP=""

while [ $ATTEMPT -lt $MAX_ATTEMPTS ] && [ -z "$PUBLIC_IP" ]; do
    sleep 10
    ATTEMPT=$((ATTEMPT + 1))
    
    TASK_ARN=$(aws ecs list-tasks --cluster $CLUSTER_NAME --service-name $SERVICE_NAME --region $AWS_REGION --query 'taskArns[0]' --output text 2>/dev/null || echo "")
    
    if [ -n "$TASK_ARN" ] && [ "$TASK_ARN" != "None" ]; then
        ENI_ID=$(aws ecs describe-tasks --cluster $CLUSTER_NAME --tasks $TASK_ARN --region $AWS_REGION --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' --output text 2>/dev/null || echo "")
        
        if [ -n "$ENI_ID" ] && [ "$ENI_ID" != "None" ]; then
            PUBLIC_IP=$(aws ec2 describe-network-interfaces --network-interface-ids $ENI_ID --query 'NetworkInterfaces[0].Association.PublicIp' --output text --region $AWS_REGION 2>/dev/null || echo "")
        fi
    fi
    
    if [ -z "$PUBLIC_IP" ]; then
        echo "  Attempt $ATTEMPT/$MAX_ATTEMPTS - Task starting..."
    fi
done

echo ""
echo "========================================"
echo "Deployment Complete!"
echo "========================================"

if [ -n "$PUBLIC_IP" ] && [ "$PUBLIC_IP" != "None" ]; then
    echo ""
    echo "Application URL: http://$PUBLIC_IP:8080"
    echo ""
    echo "Note: The application may take 1-2 minutes to fully start and pass health checks."
else
    echo ""
    echo "Could not retrieve public IP automatically."
    echo "Run these commands to get the URL:"
    echo ""
    echo "  TASK_ARN=\$(aws ecs list-tasks --cluster $CLUSTER_NAME --service-name $SERVICE_NAME --region $AWS_REGION --query 'taskArns[0]' --output text)"
    echo "  ENI_ID=\$(aws ecs describe-tasks --cluster $CLUSTER_NAME --tasks \$TASK_ARN --region $AWS_REGION --query 'tasks[0].attachments[0].details[?name==\`networkInterfaceId\`].value' --output text)"
    echo "  PUBLIC_IP=\$(aws ec2 describe-network-interfaces --network-interface-ids \$ENI_ID --query 'NetworkInterfaces[0].Association.PublicIp' --output text --region $AWS_REGION)"
    echo "  echo \"http://\$PUBLIC_IP:8080\""
fi

echo ""
echo "To view logs:"
echo "  aws logs tail /ecs/$TASK_FAMILY --follow --region $AWS_REGION"
echo ""
