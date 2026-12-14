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