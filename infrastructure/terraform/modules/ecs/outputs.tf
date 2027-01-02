output "cluster_id" {
  description = "Shared ECS cluster ID."
  value       = local.cluster_id
}

output "cluster_arn" {
  description = "Shared ECS cluster ARN."
  value       = local.cluster_arn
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
  description = "Shared Cloud Map private DNS namespace ID."
  value       = local.namespace_id
}

output "service_discovery_arn" {
  description = "Cloud Map service ARN."
  value       = try(aws_service_discovery_service.this[0].arn, null)
}

output "service_discovery_dns_name" {
  description = "Internal DNS name registered by Cloud Map."
  value       = var.enable_service_discovery ? "${var.service_name}.${var.environment}.farmalink.internal" : null
}
