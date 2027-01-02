# Compila la web contra el API Gateway del ambiente y la publica en S3.
param([ValidateSet("qa", "production")][string]$Environment = "qa")
$ErrorActionPreference = "Stop"
$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")

function Check($paso) { if ($LASTEXITCODE -ne 0) { throw "FALLO en: $paso" } }

Push-Location "$root\infrastructure\terraform\environments\$Environment"
$api = (terraform output -raw api_endpoint).TrimEnd("/"); Check "leer api_endpoint"
$bucket = terraform output -raw web_bucket_name; Check "leer web_bucket_name"
$url = terraform output -raw web_url; Check "leer web_url"
Pop-Location

Push-Location "$root\frontend\web"
$env:VITE_API_BASE_URL = $api
npm ci; Check "npm ci"
npm run build; Check "npm run build"
aws s3 sync dist "s3://$bucket" --delete --only-show-errors; Check "s3 sync"
Pop-Location

Write-Host "Web publicada en: $url" -ForegroundColor Green
