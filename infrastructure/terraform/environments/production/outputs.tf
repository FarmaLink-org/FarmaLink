output "project_name" {
  description = "FarmaLink project name."
  value       = local.project_name
}

output "environment" {
  description = "Current Terraform environment."
  value       = var.environment
}

output "aws_region" {
  description = "Configured AWS region."
  value       = var.aws_region
}

output "aws_account_id" {
  description = "Expected AWS account ID."
  value       = var.aws_account_id
}

output "resource_prefix" {
  description = "Naming prefix for environment resources."
  value       = local.resource_prefix
}

output "common_tags" {
  description = "Common resource tags."
  value       = local.common_tags
}

output "ecr_repository_urls" {
  description = "ECR repository URLs for all FarmaLink services in production."
  value       = module.ecr.repository_urls
}

output "ecr_repository_arns" {
  description = "ECR repository ARNs for all FarmaLink services in production."
  value       = module.ecr.repository_arns
}

output "api_endpoint" {
  description = "Public HTTPS endpoint of the HTTP API. Use it as VITE_API_BASE_URL and as JWT issuer."
  value       = module.apigw.api_endpoint
}

output "alb_dns_name" {
  description = "DNS name of the internal ALB."
  value       = module.alb.load_balancer_dns_name
}

output "vpc_id" {
  description = "VPC ID."
  value       = module.network.vpc_id
}

output "private_subnet_ids" {
  description = "Private subnet IDs."
  value       = module.network.private_subnet_ids
}

output "public_subnet_ids" {
  description = "Public subnet IDs."
  value       = module.network.public_subnet_ids
}

output "ecs_cluster_name" {
  description = "ECS cluster shared by the four services."
  value       = module.ecs_identity.cluster_id
}

output "ecs_service_names" {
  description = "ECS service names by microservice."
  value = merge(
    { identity = module.ecs_identity.service_name },
    { for name, service in module.ecs_services : name => service.service_name }
  )
}

output "service_discovery_hosts" {
  description = "Cloud Map host names used for service-to-service calls."
  value       = local.service_host
}

output "rds_endpoint" {
  description = "RDS PostgreSQL endpoint address."
  value       = module.rds.endpoint
}

output "rds_database_names" {
  description = "Isolated databases, one per microservice."
  value       = module.rds.database_name_by_service
}

output "rds_master_secret_arn" {
  description = "Secrets Manager ARN of the RDS-managed master credentials."
  value       = module.rds.master_user_secret_arn
}

output "db_service_secret_arns" {
  description = "Secrets Manager ARNs with the per-service database credentials."
  value       = module.secrets.db_service_secret_arns
}

output "rabbitmq_amqps_endpoint" {
  description = "Amazon MQ AMQPS endpoint."
  value       = module.mq.broker_amqps_endpoint
}

output "rabbitmq_console_url" {
  description = "RabbitMQ management console (reachable only through the bastion)."
  value       = module.mq.broker_console_url
}

output "bastion_instance_id" {
  description = "Bastion instance ID."
  value       = module.bastion.instance_id
}

output "bastion_ssm_session_command" {
  description = "Command to open a shell on the bastion."
  value       = module.bastion.ssm_session_command
}

output "bastion_db_port_forward_command" {
  description = "Command to reach RDS from your computer through the bastion."
  value       = module.bastion.db_port_forward_command
}
