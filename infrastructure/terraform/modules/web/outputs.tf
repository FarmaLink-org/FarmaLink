output "bucket_name" {
  value = terraform_data.bucket.output
}

output "website_url" {
  description = "Public URL of the web app (also the CORS origin)."
  value       = "http://${aws_s3_bucket_website_configuration.web.website_endpoint}"
}
