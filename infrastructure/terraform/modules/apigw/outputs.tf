output "api_id" {
  description = "HTTP API identifier."
  value       = aws_apigatewayv2_api.this.id
}

output "api_arn" {
  description = "HTTP API ARN."
  value       = aws_apigatewayv2_api.this.arn
}

output "api_endpoint" {
  description = "Public HTTP API endpoint."
  value       = aws_apigatewayv2_api.this.api_endpoint
}

output "api_execution_arn" {
  description = "API Gateway execution ARN."
  value       = aws_apigatewayv2_api.this.execution_arn
}

output "vpc_link_id" {
  description = "VPC Link identifier."
  value       = aws_apigatewayv2_vpc_link.this.id
}

output "integration_id" {
  description = "Private integration identifier."
  value       = aws_apigatewayv2_integration.this.id
}

output "stage_name" {
  description = "Deployed HTTP API stage name."
  value       = aws_apigatewayv2_stage.this.name
}

output "stage_arn" {
  description = "HTTP API stage ARN."
  value       = aws_apigatewayv2_stage.this.arn
}