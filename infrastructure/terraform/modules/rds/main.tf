locals {
  name = lower("${var.project_name}-${var.environment}-postgres")

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Component   = "database"
    },
    var.tags
  )
}

resource "aws_db_subnet_group" "this" {
  name        = "${local.name}-subnets"
  description = "Private subnets for ${local.name}."
  subnet_ids  = var.subnet_ids

  tags = local.common_tags
}

resource "aws_db_parameter_group" "this" {
  name        = "${local.name}-parameters"
  family      = var.parameter_group_family
  description = "PostgreSQL parameters for ${local.name}."

  tags = local.common_tags
}

resource "aws_db_instance" "this" {
  identifier = local.name

  engine         = "postgres"
  engine_version = var.engine_version
  instance_class = var.instance_class

  db_name  = var.database_name
  username = var.master_username

  manage_master_user_password = var.manage_master_user_password
  password                    = var.manage_master_user_password ? null : var.master_password

  port = 5432

  allocated_storage     = var.allocated_storage
  max_allocated_storage = var.max_allocated_storage
  storage_type          = var.storage_type
  storage_encrypted     = true

  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = var.security_group_ids
  parameter_group_name   = aws_db_parameter_group.this.name

  publicly_accessible = false
  multi_az            = var.multi_az

  backup_retention_period = var.backup_retention_period
  backup_window           = var.backup_window
  maintenance_window      = var.maintenance_window

  deletion_protection       = var.deletion_protection
  skip_final_snapshot       = var.skip_final_snapshot
  final_snapshot_identifier = var.skip_final_snapshot ? null : "${local.name}-final"

  apply_immediately               = var.apply_immediately
  auto_minor_version_upgrade      = var.auto_minor_version_upgrade
  performance_insights_enabled    = var.performance_insights_enabled
  copy_tags_to_snapshot           = true
  enabled_cloudwatch_logs_exports = ["postgresql", "upgrade"]

  tags = local.common_tags

  lifecycle {
    precondition {
      condition = (
        var.manage_master_user_password ||
        (
          var.master_password != null &&
          length(var.master_password) >= 8
        )
      )
      error_message = "Provide a master password of at least 8 characters when AWS-managed passwords are disabled."
    }

    precondition {
      condition = (
        !var.skip_final_snapshot ||
        !var.deletion_protection
      )
      error_message = "Deletion protection must be disabled when skipping the final snapshot."
    }
  }
}