locals {
  name = substr(
    lower("${var.project_name}-${var.environment}-rabbitmq"),
    0,
    50
  )

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Component   = "messaging"
      Engine      = "RabbitMQ"
    },
    var.tags
  )
}

resource "aws_mq_broker" "this" {
  broker_name = var.broker_name != null ? var.broker_name : local.name

  engine_type        = "RabbitMQ"
  engine_version     = var.engine_version
  host_instance_type = var.instance_type
  deployment_mode    = var.deployment_mode

  subnet_ids          = var.subnet_ids
  security_groups     = var.security_group_ids
  publicly_accessible = var.publicly_accessible

  auto_minor_version_upgrade = var.auto_minor_version_upgrade
  apply_immediately          = var.apply_immediately

  user {
    username = var.username
    password = var.password
  }

  logs {
    general = var.general_logging
  }

  encryption_options {
    use_aws_owned_key = true
  }

  tags = local.common_tags

  lifecycle {
    precondition {
      condition = (
        var.deployment_mode != "SINGLE_INSTANCE" ||
        length(var.subnet_ids) == 1
      )
      error_message = "SINGLE_INSTANCE requires exactly one private subnet."
    }

    precondition {
      condition     = length(var.subnet_ids) >= 1
      error_message = "RabbitMQ requires at least one private subnet."
    }
  }
}
