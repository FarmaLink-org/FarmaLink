# Static website hosting on S3. AWS Academy Learner Lab denies CloudFront, so the
# React build is served by the S3 website endpoint (HTTP only). The app uses
# HashRouter, so no rewrite rules are needed for client-side routes.
#
# The lab also denies s3:GetBucketObjectLockConfiguration, which the aws_s3_bucket
# resource always reads. The bucket is therefore created with the AWS CLI and only
# its settings are managed by Terraform. "terraform destroy" does not delete it.
resource "terraform_data" "bucket" {
  input = var.bucket_name

  provisioner "local-exec" {
    command = "aws s3api create-bucket --bucket ${var.bucket_name} --region us-east-1"
  }
}

resource "aws_s3_bucket_website_configuration" "web" {
  bucket = terraform_data.bucket.output

  index_document {
    suffix = "index.html"
  }

  error_document {
    key = "index.html"
  }
}

resource "aws_s3_bucket_public_access_block" "web" {
  bucket = terraform_data.bucket.output

  block_public_acls       = true
  ignore_public_acls      = true
  block_public_policy     = false
  restrict_public_buckets = false
}

# Public read is limited to objects: the bucket only holds the compiled front end.
resource "aws_s3_bucket_policy" "web" {
  bucket = terraform_data.bucket.output

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "PublicReadWebObjects"
        Effect    = "Allow"
        Principal = "*"
        Action    = "s3:GetObject"
        Resource  = "arn:aws:s3:::${var.bucket_name}/*"
      }
    ]
  })

  depends_on = [aws_s3_bucket_public_access_block.web]
}
