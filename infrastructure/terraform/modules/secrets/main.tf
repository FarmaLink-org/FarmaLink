resource "aws_secretsmanager_secret" "this" {
  for_each = var.secret_names

  name        = "${var.project_name}/${var.environment}/${each.value}"
  description = "Secret container for ${each.value} in ${var.environment}"

  kms_key_id = (
    var.kms_key_id == null || trimspace(var.kms_key_id) == ""
    ? null
    : var.kms_key_id
  )

  recovery_window_in_days = var.recovery_window_in_days

  tags = merge(
    {
      Name        = "${var.project_name}-${var.environment}-${each.value}"
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    },
    var.tags
  )
}

# ---------------------------------------------------------------------------
# Generated credentials. Values are created by Terraform and never committed;
# consumers read them from Secrets Manager (or from sensitive outputs).
# ---------------------------------------------------------------------------
locals {
  base_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    },
    var.tags
  )

  kms_key = var.kms_key_id == null || trimspace(var.kms_key_id) == "" ? null : var.kms_key_id
}

resource "random_password" "db_service" {
  for_each = var.database_services

  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "db_service" {
  for_each = var.database_services

  name                    = "${var.project_name}/${var.environment}/db/${each.value}"
  description             = "Database credentials of the ${each.value} service in ${var.environment}"
  kms_key_id              = local.kms_key
  recovery_window_in_days = var.recovery_window_in_days

  tags = merge(local.base_tags, { Service = each.value })
}

resource "aws_secretsmanager_secret_version" "db_service" {
  for_each = var.database_services

  secret_id = aws_secretsmanager_secret.db_service[each.value].id

  secret_string = jsonencode({
    username = "${var.project_name}_${each.value}"
    password = random_password.db_service[each.value].result
    dbname   = "${var.project_name}_${each.value}"
  })
}

resource "random_password" "rabbitmq" {
  count = var.create_rabbitmq_credentials ? 1 : 0

  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "rabbitmq" {
  count = var.create_rabbitmq_credentials ? 1 : 0

  name                    = "${var.project_name}/${var.environment}/rabbitmq"
  description             = "RabbitMQ application credentials in ${var.environment}"
  kms_key_id              = local.kms_key
  recovery_window_in_days = var.recovery_window_in_days

  tags = local.base_tags
}

resource "aws_secretsmanager_secret_version" "rabbitmq" {
  count = var.create_rabbitmq_credentials ? 1 : 0

  secret_id = aws_secretsmanager_secret.rabbitmq[0].id

  secret_string = jsonencode({
    username = var.rabbitmq_username
    password = random_password.rabbitmq[0].result
  })
}

resource "tls_private_key" "jwt" {
  count = var.create_jwt_keypair ? 1 : 0

  algorithm = "RSA"
  rsa_bits  = 2048
}

resource "aws_secretsmanager_secret" "jwt" {
  count = var.create_jwt_keypair ? 1 : 0

  name                    = "${var.project_name}/${var.environment}/jwt"
  description             = "JWT RSA key pair (PKCS8 private key and X.509 public key) in ${var.environment}"
  kms_key_id              = local.kms_key
  recovery_window_in_days = var.recovery_window_in_days

  tags = local.base_tags
}

resource "aws_secretsmanager_secret_version" "jwt" {
  count = var.create_jwt_keypair ? 1 : 0

  secret_id = aws_secretsmanager_secret.jwt[0].id

  secret_string = jsonencode({
    private_key = tls_private_key.jwt[0].private_key_pem_pkcs8
    public_key  = tls_private_key.jwt[0].public_key_pem
  })
}
