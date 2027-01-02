locals {
  name = lower("${var.project_name}-${var.environment}-${var.service_name}")

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Service     = var.service_name
    },
    var.tags
  )

  # Role resolution order: explicit ARN > role created by this module > LabRole
  # (AWS Academy cannot create IAM roles, so the pre-provisioned role is reused).
  need_lab_execution = var.existing_execution_role_arn == null && !var.create_execution_role
  need_lab_task      = var.existing_task_role_arn == null && !var.create_task_role
  lookup_lab_role    = var.use_lab_role && (local.need_lab_execution || local.need_lab_task)

  execution_role_arn = var.existing_execution_role_arn != null ? var.existing_execution_role_arn : (
    var.create_execution_role ? aws_iam_role.execution[0].arn : (
      local.lookup_lab_role ? data.aws_iam_role.lab[0].arn : null
    )
  )

  task_role_arn = var.existing_task_role_arn != null ? var.existing_task_role_arn : (
    var.create_task_role ? aws_iam_role.task[0].arn : (
      local.lookup_lab_role ? data.aws_iam_role.lab[0].arn : null
    )
  )

  cluster_id = var.existing_cluster_id != null ? var.existing_cluster_id : (
    var.create_cluster ? aws_ecs_cluster.this[0].id : null
  )

  cluster_arn = var.existing_cluster_id != null ? var.existing_cluster_id : (
    var.create_cluster ? aws_ecs_cluster.this[0].arn : null
  )

  namespace_id = !var.enable_service_discovery ? null : (
    var.existing_service_discovery_namespace_id != null ? var.existing_service_discovery_namespace_id : (
      var.create_service_discovery_namespace ? aws_service_discovery_private_dns_namespace.this[0].id : null
    )
  )

  container_definition = {
    name      = var.container_name
    image     = var.container_image
    essential = true

    portMappings = [
      {
        name          = "${var.container_name}-${var.container_port}"
        containerPort = var.container_port
        hostPort      = var.container_port
        protocol      = "tcp"
      }
    ]

    environment = [
      for key, value in var.environment_variables : {
        name  = key
        value = value
      }
    ]

    secrets = [
      for key, value_from in var.secrets : {
        name      = key
        valueFrom = value_from
      }
    ]

    healthCheck = length(var.container_health_check) > 0 ? {
      command     = var.container_health_check
      interval    = 30
      timeout     = 5
      retries     = 3
      startPeriod = 60
    } : null

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.service.name
        "awslogs-region"        = data.aws_region.current.name
        "awslogs-stream-prefix" = var.container_name
      }
    }
  }
}

data "aws_region" "current" {}

data "aws_iam_role" "lab" {
  count = local.lookup_lab_role ? 1 : 0

  name = var.lab_role_name
}

resource "aws_ecs_cluster" "this" {
  count = var.create_cluster && var.existing_cluster_id == null ? 1 : 0

  name = local.name

  setting {
    name  = "containerInsights"
    value = var.enable_container_insights ? "enabled" : "disabled"
  }

  tags = local.common_tags
}

resource "aws_cloudwatch_log_group" "service" {
  name              = "/ecs/${local.name}"
  retention_in_days = var.log_retention_days

  tags = local.common_tags
}

resource "aws_iam_role" "execution" {
  count = var.create_execution_role && var.existing_execution_role_arn == null ? 1 : 0

  name = "${local.name}-execution"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "ecs-tasks.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })

  tags = local.common_tags
}

resource "aws_iam_role_policy_attachment" "execution" {
  count = var.create_execution_role && var.existing_execution_role_arn == null ? 1 : 0

  role       = aws_iam_role.execution[0].name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_iam_role" "task" {
  count = var.create_task_role && var.existing_task_role_arn == null ? 1 : 0

  name = "${local.name}-task"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "ecs-tasks.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })

  tags = local.common_tags
}

resource "aws_service_discovery_private_dns_namespace" "this" {
  count = var.enable_service_discovery && var.create_service_discovery_namespace && var.existing_service_discovery_namespace_id == null ? 1 : 0

  name        = "${var.environment}.farmalink.internal"
  description = "Shared private service discovery namespace for FarmaLink ${var.environment}."
  vpc         = var.vpc_id

  tags = local.common_tags
}

resource "aws_service_discovery_service" "this" {
  count = var.enable_service_discovery ? 1 : 0

  name = var.service_name

  dns_config {
    namespace_id   = local.namespace_id
    routing_policy = "MULTIVALUE"

    dns_records {
      ttl  = 10
      type = "A"
    }
  }

  health_check_custom_config {
    failure_threshold = 1
  }

  tags = local.common_tags
}

resource "aws_ecs_task_definition" "this" {
  family                   = local.name
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.task_cpu
  memory                   = var.task_memory
  execution_role_arn       = local.execution_role_arn
  task_role_arn            = local.task_role_arn
  container_definitions    = jsonencode([local.container_definition])

  tags = local.common_tags

  depends_on = [
    aws_iam_role_policy_attachment.execution
  ]
}

resource "aws_ecs_service" "this" {
  name                              = local.name
  cluster                           = local.cluster_id
  task_definition                   = aws_ecs_task_definition.this.arn
  desired_count                     = var.desired_count
  health_check_grace_period_seconds = var.target_group_arn == null ? null : 300
  launch_type                       = "FARGATE"
  platform_version                  = "LATEST"

  enable_ecs_managed_tags = true
  propagate_tags          = "SERVICE"

  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }

  network_configuration {
    subnets          = var.private_subnet_ids
    security_groups  = var.security_group_ids
    assign_public_ip = var.assign_public_ip
  }

  dynamic "service_registries" {
    for_each = var.enable_service_discovery ? [1] : []

    content {
      registry_arn = aws_service_discovery_service.this[0].arn
    }
  }

  dynamic "load_balancer" {
    for_each = var.target_group_arn == null ? [] : [var.target_group_arn]

    content {
      target_group_arn = load_balancer.value
      container_name   = var.container_name
      container_port   = var.container_port
    }
  }

  tags = local.common_tags

  depends_on = [
    aws_iam_role_policy_attachment.execution
  ]

  lifecycle {
    precondition {
      condition     = local.cluster_id != null
      error_message = "Provide existing_cluster_id or enable create_cluster."
    }

    precondition {
      condition     = !var.enable_service_discovery || local.namespace_id != null
      error_message = "Provide an existing Cloud Map namespace ID or enable namespace creation."
    }

    ignore_changes = [
      desired_count
    ]
  }
}
