# Complete AWS ECS Deployment Script for WTHack
# Prerequisites: Docker image built, AWS CLI configured

param(
    [string]$AWS_REGION = "us-west-2",
    [string]$AWS_ACCOUNT_ID = "557294813089",
    [string]$IMAGE_NAME = "wthack",
    [string]$CLUSTER_NAME = "wthack-cluster",
    [string]$SERVICE_NAME = "wthack-service",
    [string]$TASK_FAMILY = "wthack-task"
)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "WTHack AWS ECS Deployment Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Create ECR Repository
Write-Host "[1/8] Creating ECR repository..." -ForegroundColor Yellow
$ecrExists = aws ecr describe-repositories --repository-names $IMAGE_NAME --region $AWS_REGION 2>$null
if ($LASTEXITCODE -ne 0) {
    aws ecr create-repository --repository-name $IMAGE_NAME --region $AWS_REGION
    Write-Host "✓ ECR repository created" -ForegroundColor Green
}
else {
    Write-Host "✓ ECR repository already exists" -ForegroundColor Green
}

# Step 2: Login to ECR
Write-Host "[2/8] Logging in to ECR..." -ForegroundColor Yellow
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin "$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"
if ($LASTEXITCODE -eq 0) {
    Write-Host "✓ Logged in to ECR" -ForegroundColor Green
}
else {
    Write-Host "✗ Failed to login to ECR" -ForegroundColor Red
    exit 1
}

# Step 3: Tag and Push Docker Image
Write-Host "[3/8] Tagging and pushing Docker image..." -ForegroundColor Yellow
$ECR_URI = "$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/$IMAGE_NAME:latest"
docker tag "${IMAGE_NAME}:latest" $ECR_URI
docker push $ECR_URI
if ($LASTEXITCODE -eq 0) {
    Write-Host "✓ Image pushed to ECR" -ForegroundColor Green
}
else {
    Write-Host "✗ Failed to push image" -ForegroundColor Red
    exit 1
}

# Step 4: Create ECS Cluster
Write-Host "[4/8] Creating ECS cluster..." -ForegroundColor Yellow
$clusterExists = aws ecs describe-clusters --clusters $CLUSTER_NAME --region $AWS_REGION --query "clusters[0].status" --output text 2>$null
if ($clusterExists -ne "ACTIVE") {
    aws ecs create-cluster --cluster-name $CLUSTER_NAME --region $AWS_REGION
    Write-Host "✓ ECS cluster created" -ForegroundColor Green
}
else {
    Write-Host "✓ ECS cluster already exists" -ForegroundColor Green
}

# Step 5: Create Task Definition
Write-Host "[5/8] Creating task definition..." -ForegroundColor Yellow
$taskDefJson = @"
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
"@

$taskDefJson | Out-File -FilePath "task-definition-temp.json" -Encoding UTF8
aws ecs register-task-definition --cli-input-json file://task-definition-temp.json --region $AWS_REGION
Remove-Item "task-definition-temp.json"
Write-Host "✓ Task definition registered" -ForegroundColor Green

# Step 6: Setup Networking
Write-Host "[6/8] Setting up networking..." -ForegroundColor Yellow

# Get default VPC
$VPC_ID = aws ec2 describe-vpcs --filters "Name=isDefault,Values=true" --query "Vpcs[0].VpcId" --output text --region $AWS_REGION

# Get subnets
$SUBNETS = aws ec2 describe-subnets --filters "Name=vpc-id,Values=$VPC_ID" --query "Subnets[*].SubnetId" --output json --region $AWS_REGION | ConvertFrom-Json
$SUBNET_IDS = $SUBNETS -join ","

# Check if security group exists
$SG_ID = aws ec2 describe-security-groups --filters "Name=group-name,Values=wthack-sg" "Name=vpc-id,Values=$VPC_ID" --query "SecurityGroups[0].GroupId" --output text --region $AWS_REGION 2>$null

if ($SG_ID -eq "None" -or $SG_ID -eq "" -or $null -eq $SG_ID) {
    # Create security group
    $SG_ID = aws ec2 create-security-group --group-name wthack-sg --description "Security group for WTHack" --vpc-id $VPC_ID --region $AWS_REGION --query 'GroupId' --output text
    
    # Allow inbound HTTP traffic on port 8080
    aws ec2 authorize-security-group-ingress --group-id $SG_ID --protocol tcp --port 8080 --cidr 0.0.0.0/0 --region $AWS_REGION
    Write-Host "✓ Security group created" -ForegroundColor Green
} else {
    Write-Host "✓ Security group already exists" -ForegroundColor Green
}

# Step 7: Create or Update ECS Service
Write-Host "[7/8] Creating/updating ECS service..." -ForegroundColor Yellow

$serviceExists = aws ecs describe-services --cluster $CLUSTER_NAME --services $SERVICE_NAME --region $AWS_REGION --query "services[0].status" --output text 2>$null

if ($serviceExists -eq "ACTIVE") {
    Write-Host "Service exists, forcing new deployment..." -ForegroundColor Yellow
    aws ecs update-service --cluster $CLUSTER_NAME --service $SERVICE_NAME --force-new-deployment --region $AWS_REGION | Out-Null
    Write-Host "✓ Service updated with new deployment" -ForegroundColor Green
} else {
    aws ecs create-service `
        --cluster $CLUSTER_NAME `
        --service-name $SERVICE_NAME `
        --task-definition $TASK_FAMILY `
        --desired-count 1 `
        --launch-type FARGATE `
        --network-configuration "awsvpcConfiguration={subnets=[$SUBNET_IDS],securityGroups=[$SG_ID],assignPublicIp=ENABLED}" `
        --region $AWS_REGION | Out-Null
    Write-Host "✓ ECS service created" -ForegroundColor Green
}

# Step 8: Get Application URL
Write-Host "[8/8] Getting application URL..." -ForegroundColor Yellow
Write-Host "Waiting for task to start (this may take 30-60 seconds)..." -ForegroundColor Yellow

$maxAttempts = 12
$attempt = 0
$PUBLIC_IP = $null

while ($attempt -lt $maxAttempts -and $null -eq $PUBLIC_IP) {
    Start-Sleep -Seconds 10
    $attempt++
    
    $TASK_ARN = aws ecs list-tasks --cluster $CLUSTER_NAME --service-name $SERVICE_NAME --region $AWS_REGION --query 'taskArns[0]' --output text 2>$null
    
    if ($TASK_ARN -and $TASK_ARN -ne "None" -and $TASK_ARN -ne "") {
        $ENI_ID = aws ecs describe-tasks --cluster $CLUSTER_NAME --tasks $TASK_ARN --region $AWS_REGION --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' --output text 2>$null
        
        if ($ENI_ID -and $ENI_ID -ne "None" -and $ENI_ID -ne "") {
            $PUBLIC_IP = aws ec2 describe-network-interfaces --network-interface-ids $ENI_ID --query 'NetworkInterfaces[0].Association.PublicIp' --output text --region $AWS_REGION 2>$null
        }
    }
    
    if ($null -eq $PUBLIC_IP) {
        Write-Host "  Attempt $attempt/$maxAttempts - Task starting..." -ForegroundColor Gray
    }
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Deployment Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan

if ($PUBLIC_IP -and $PUBLIC_IP -ne "None") {
    Write-Host ""
    Write-Host "Application URL: http://${PUBLIC_IP}:8080" -ForegroundColor Green
    Write-Host ""
    Write-Host "Note: The application may take 1-2 minutes to fully start and pass health checks." -ForegroundColor Yellow
}
else {
    Write-Host ""
    Write-Host "Could not retrieve public IP automatically." -ForegroundColor Yellow
    Write-Host "Run these commands to get the URL:" -ForegroundColor Yellow
    Write-Host ""
    $cmd1 = '$TASK_ARN = aws ecs list-tasks --cluster ' + $CLUSTER_NAME + ' --service-name ' + $SERVICE_NAME + ' --region ' + $AWS_REGION + ' --query taskArns[0] --output text'
    Write-Host "  $cmd1" -ForegroundColor Cyan
    $cmd2 = '$ENI_ID = aws ecs describe-tasks --cluster ' + $CLUSTER_NAME + ' --tasks $TASK_ARN --region ' + $AWS_REGION + ' --query tasks[0].attachments[0].details[?name==networkInterfaceId].value --output text'
    Write-Host "  $cmd2" -ForegroundColor Cyan
    $cmd3 = '$PUBLIC_IP = aws ec2 describe-network-interfaces --network-interface-ids $ENI_ID --query NetworkInterfaces[0].Association.PublicIp --output text --region ' + $AWS_REGION
    Write-Host "  $cmd3" -ForegroundColor Cyan
    Write-Host '  Write-Host "http://$PUBLIC_IP:8080"' -ForegroundColor Cyan
}

Write-Host ""
Write-Host "To view logs:" -ForegroundColor Yellow
Write-Host "  aws logs tail /ecs/$TASK_FAMILY --follow --region $AWS_REGION" -ForegroundColor Cyan
Write-Host ""
