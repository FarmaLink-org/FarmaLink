output "cluster_id" {
  description = "ECS cluster ID."
  value       = aws_ecs_cluster.this.id
}

output "cluster_arn" {
  description = "ECS cluster ARN."
  value       = aws_ecs_cluster.this.arn
}

output "service_name" {
  description = "ECS service name."
  value       = aws_ecs_service.this.name
}

output "service_id" {
  description = "ECS service ID."
  value       = aws_ecs_service.this.id
}

output "task_definition_arn" {
  description = "ECS task definition ARN."
  value       = aws_ecs_task_definition.this.arn
}

output "execution_role_arn" {
  description = "ECS task execution role ARN."
  value       = local.execution_role_arn
}

output "task_role_arn" {
  description = "Application task role ARN, if configured."
  value       = local.task_role_arn
}

output "log_group_name" {
  description = "CloudWatch log group name."
  value       = aws_cloudwatch_log_group.service.name
}

output "service_discovery_namespace_id" {
  description = "Cloud Map private DNS namespace ID."
  value       = aws_service_discovery_private_dns_namespace.this.id
}

output "service_discovery_arn" {
  description = "Cloud Map service ARN."
  value       = aws_service_discovery_service.this.arn
}

output "service_discovery_dns_name" {
  description = "Internal DNS name registered by Cloud Map."
  value       = "${var.service_name}.${aws_service_discovery_private_dns_namespace.this.name}"
}