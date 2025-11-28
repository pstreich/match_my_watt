# Deploy frontend to AWS S3
# Usage: .\deploy-frontend-s3.ps1 [bucket-name] [region]

param(
    [string]$BucketName = "wthack-app-$(Get-Date -Format 'yyyyMMddHHmmss')",
    [string]$Region = "us-east-1"
)

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Deploying Frontend to AWS S3" -ForegroundColor Cyan
Write-Host "Bucket: $BucketName" -ForegroundColor Cyan
Write-Host "Region: $Region" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

# Build frontend
Write-Host "`nBuilding frontend..." -ForegroundColor Yellow
Set-Location ui\wthack
npm install
npm run build
Set-Location ..\..

# Create S3 bucket
Write-Host "`nCreating S3 bucket..." -ForegroundColor Yellow
aws s3 mb s3://$BucketName --region $Region 2>$null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Bucket may already exist, continuing..." -ForegroundColor Gray
}

# Configure bucket for static website hosting
Write-Host "`nConfiguring static website hosting..." -ForegroundColor Yellow
aws s3 website s3://$BucketName/ --index-document index.html --error-document index.html

# Set bucket policy for public access
Write-Host "`nSetting bucket policy..." -ForegroundColor Yellow
$policyJson = @"
{
  "Version": "2012-10-17",
  "Statement": [{
    "Sid": "PublicReadGetObject",
    "Effect": "Allow",
    "Principal": "*",
    "Action": "s3:GetObject",
    "Resource": "arn:aws:s3:::$BucketName/*"
  }]
}
"@

$policyJson | Out-File -FilePath "$env:TEMP\bucket-policy.json" -Encoding utf8
aws s3api put-bucket-policy --bucket $BucketName --policy file://$env:TEMP\bucket-policy.json

# Upload files
Write-Host "`nUploading files to S3..." -ForegroundColor Yellow
aws s3 sync ui\wthack\dist\spa\ s3://$BucketName/ --delete --cache-control "public, max-age=31536000" --exclude "index.html" --region $Region

# Upload index.html separately with no cache
aws s3 cp ui\wthack\dist\spa\index.html s3://$BucketName/index.html --cache-control "no-cache" --region $Region

# Get website URL
$WebsiteUrl = "http://$BucketName.s3-website-$Region.amazonaws.com"

Write-Host "`n==========================================" -ForegroundColor Green
Write-Host "Deployment Complete!" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green
Write-Host "Website URL: $WebsiteUrl" -ForegroundColor Cyan
Write-Host ""
Write-Host "To delete:" -ForegroundColor Yellow
Write-Host "  aws s3 rb s3://$BucketName --force" -ForegroundColor Gray
Write-Host "==========================================" -ForegroundColor Green
