locals {
  name = lower("${var.project_name}-${var.environment}")

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    },
    var.tags
  )
}

resource "aws_apigatewayv2_api" "this" {
  name          = var.api_name != null ? var.api_name : "${local.name}-http-api"
  protocol_type = "HTTP"

  cors_configuration {
    # API Gateway only accepts http(s) origins; custom schemes (capacitor://, app://)
    # are rejected with 'Invalid format for origin'.
    allow_origins     = [for o in var.cors_allow_origins : o if can(regex("^https?://", o))]
    allow_methods     = var.cors_allow_methods
    allow_headers     = var.cors_allow_headers
    expose_headers    = var.cors_expose_headers
    max_age           = var.cors_max_age
    allow_credentials = false
  }

  tags = local.common_tags
}

resource "aws_apigatewayv2_vpc_link" "this" {
  name               = "${local.name}-vpc-link"
  subnet_ids         = var.private_subnet_ids
  security_group_ids = var.security_group_ids

  tags = local.common_tags
}

resource "aws_apigatewayv2_integration" "this" {
  api_id = aws_apigatewayv2_api.this.id

  integration_type   = "HTTP_PROXY"
  integration_method = "ANY"
  integration_uri    = var.alb_listener_arn

  connection_type = "VPC_LINK"
  connection_id   = aws_apigatewayv2_vpc_link.this.id

  payload_format_version = "1.0"

  timeout_milliseconds = var.integration_timeout_milliseconds

  request_parameters = {
    "overwrite:path" = "$request.path"
  }
}

resource "aws_apigatewayv2_route" "default" {
  api_id    = aws_apigatewayv2_api.this.id
  route_key = "$default"
  target    = "integrations/${aws_apigatewayv2_integration.this.id}"
}

resource "aws_apigatewayv2_stage" "this" {
  api_id      = aws_apigatewayv2_api.this.id
  name        = var.stage_name
  auto_deploy = true

  route_settings {
    route_key                = "$default"
    throttling_burst_limit   = var.throttling_burst_limit
    throttling_rate_limit    = var.throttling_rate_limit
    detailed_metrics_enabled = true
  }

  tags = local.common_tags

  depends_on = [
    aws_apigatewayv2_route.default
  ]
}