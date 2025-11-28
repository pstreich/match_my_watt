#!/bin/bash

# Deploy frontend to AWS S3
# Usage: ./deploy-frontend-s3.sh [bucket-name] [region]

set -e

BUCKET_NAME=${1:-wthack-app-$(date +%s)}
REGION=${2:-us-east-1}

echo "=========================================="
echo "Deploying Frontend to AWS S3"
echo "Bucket: $BUCKET_NAME"
echo "Region: $REGION"
echo "=========================================="

# Build frontend
echo "Building frontend..."
cd ui/wthack
npm install
npm run build
cd ../..

# Create S3 bucket
echo "Creating S3 bucket..."
aws s3 mb s3://$BUCKET_NAME --region $REGION 2>/dev/null || echo "Bucket may already exist"

# Configure bucket for static website hosting
echo "Configuring static website hosting..."
aws s3 website s3://$BUCKET_NAME/ \
  --index-document index.html \
  --error-document index.html

# Set bucket policy for public access
echo "Setting bucket policy..."
cat > /tmp/bucket-policy.json <<EOF
{
  "Version": "2012-10-17",
  "Statement": [{
    "Sid": "PublicReadGetObject",
    "Effect": "Allow",
    "Principal": "*",
    "Action": "s3:GetObject",
    "Resource": "arn:aws:s3:::$BUCKET_NAME/*"
  }]
}
EOF

aws s3api put-bucket-policy \
  --bucket $BUCKET_NAME \
  --policy file:///tmp/bucket-policy.json

# Upload files
echo "Uploading files to S3..."
aws s3 sync ui/wthack/dist/spa/ s3://$BUCKET_NAME/ \
  --delete \
  --cache-control "public, max-age=31536000" \
  --exclude "index.html" \
  --region $REGION

# Upload index.html separately with no cache
aws s3 cp ui/wthack/dist/spa/index.html s3://$BUCKET_NAME/index.html \
  --cache-control "no-cache" \
  --region $REGION

# Get website URL
WEBSITE_URL="http://$BUCKET_NAME.s3-website-$REGION.amazonaws.com"

echo "=========================================="
echo "Deployment Complete!"
echo "=========================================="
echo "Website URL: $WEBSITE_URL"
echo ""
echo "To delete:"
echo "  aws s3 rb s3://$BUCKET_NAME --force"
echo "=========================================="
