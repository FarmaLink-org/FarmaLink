locals {
  name = substr(
    lower("${var.project_name}-${var.environment}"),
    0,
    24
  )

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    },
    var.tags
  )

  additional_target_groups = {
    for key, value in var.target_groups : key => value
    if key != var.default_target_group_key
  }
}

resource "aws_lb" "this" {
  name               = var.load_balancer_name != null ? var.load_balancer_name : local.name
  internal           = var.internal
  load_balancer_type = "application"

  subnets         = var.subnet_ids
  security_groups = var.security_group_ids

  enable_deletion_protection = var.enable_deletion_protection
  enable_http2               = true
  idle_timeout               = 60

  tags = local.common_tags

  lifecycle {
    precondition {
      condition     = contains(keys(var.target_groups), var.default_target_group_key)
      error_message = "default_target_group_key must exist in target_groups."
    }
  }
}

resource "aws_lb_target_group" "this" {
  for_each = var.target_groups

  name = substr(
    lower("${var.project_name}-${var.environment}-${each.key}"),
    0,
    32
  )

  port        = each.value.port
  protocol    = each.value.protocol
  target_type = "ip"
  vpc_id      = var.vpc_id

  deregistration_delay = 30

  health_check {
    enabled             = true
    protocol            = each.value.protocol
    path                = each.value.health_check_path
    matcher             = "200-399"
    interval            = 30
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
  }

  tags = merge(local.common_tags, {
    TargetGroup = each.key
  })
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.this.arn
  port              = var.listener_port
  protocol          = "HTTP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.this[var.default_target_group_key].arn
  }

  tags = local.common_tags
}

resource "aws_lb_listener_rule" "paths" {
  for_each = local.additional_target_groups

  listener_arn = aws_lb_listener.http.arn
  priority     = coalesce(each.value.priority, index(sort(keys(local.additional_target_groups)), each.key) + 10)

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.this[each.key].arn
  }

  condition {
    path_pattern {
      values = each.value.path_patterns
    }
  }

  lifecycle {
    precondition {
      condition     = length(each.value.path_patterns) > 0
      error_message = "Every additional target group must define at least one path pattern."
    }
  }

  tags = local.common_tags
}