output "db_instance_id" {
  description = "RDS instance identifier."
  value       = aws_db_instance.this.id
}

output "db_instance_arn" {
  description = "RDS instance ARN."
  value       = aws_db_instance.this.arn
}

output "endpoint" {
  description = "RDS endpoint address."
  value       = aws_db_instance.this.address
}

output "port" {
  description = "PostgreSQL port."
  value       = aws_db_instance.this.port
}

output "database_name" {
  description = "Initial PostgreSQL database name."
  value       = aws_db_instance.this.db_name
}

output "master_username" {
  description = "RDS master username."
  value       = aws_db_instance.this.username
}

output "master_user_secret_arn" {
  description = "AWS Secrets Manager ARN for the RDS-managed master password."
  value       = try(aws_db_instance.this.master_user_secret[0].secret_arn, null)
}

output "subnet_group_name" {
  description = "RDS DB subnet group name."
  value       = aws_db_subnet_group.this.name
}

output "parameter_group_name" {
  description = "RDS parameter group name."
  value       = aws_db_parameter_group.this.name
}

output "application_database_names" {
  description = "Isolated databases that must exist on the instance, created by the bastion bootstrap."
  value       = [for service in var.databases : "${var.project_name}_${service}"]
}

output "database_name_by_service" {
  description = "Map service => isolated database name."
  value       = { for service in var.databases : service => "${var.project_name}_${service}" }
}
