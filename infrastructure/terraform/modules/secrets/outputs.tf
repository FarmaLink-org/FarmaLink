output "secret_arns" {
  description = "Map of secret identifiers to their ARNs."
  value = {
    for key, secret in aws_secretsmanager_secret.this :
    key => secret.arn
  }
}

output "secret_names" {
  description = "Map of secret identifiers to their AWS names."
  value = {
    for key, secret in aws_secretsmanager_secret.this :
    key => secret.name
  }
}

output "secret_ids" {
  description = "Map of secret identifiers to their AWS resource IDs."
  value = {
    for key, secret in aws_secretsmanager_secret.this :
    key => secret.id
  }
}

output "db_service_secret_arns" {
  description = "Map service => ARN of the secret with the service database credentials (json keys: username, password, dbname)."
  value       = { for key, secret in aws_secretsmanager_secret.db_service : key => secret.arn }
}

output "rabbitmq_secret_arn" {
  description = "ARN of the RabbitMQ credentials secret (json keys: username, password). Null when not generated."
  value       = try(aws_secretsmanager_secret.rabbitmq[0].arn, null)
}

output "rabbitmq_username" {
  description = "RabbitMQ application username."
  value       = var.rabbitmq_username
}

output "rabbitmq_password" {
  description = "RabbitMQ application password, to feed the mq module. Null when not generated."
  value       = try(random_password.rabbitmq[0].result, null)
  sensitive   = true
}

output "jwt_secret_arn" {
  description = "ARN of the JWT key pair secret (json keys: private_key, public_key). Null when not generated."
  value       = try(aws_secretsmanager_secret.jwt[0].arn, null)
}
