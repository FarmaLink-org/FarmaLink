# Self-managed RabbitMQ on EC2 (Docker).
#
# Why this module exists: Amazon MQ (mq:CreateBroker) is denied in AWS Academy
# Learner Lab. This keeps the same broker engine (RabbitMQ) and the same
# credentials secret, but runs it on a private EC2 instance. It is meant for
# QA / lab use: a single node with data on the root EBS volume, no clustering.
locals {
  name = lower("${var.project_name}-${var.environment}-rabbitmq")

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

data "aws_region" "current" {}

data "aws_ami" "al2023" {
  count = var.ami_id == null ? 1 : 0

  most_recent = true
  owners      = ["amazon"]

  filter {
    name   = "name"
    values = ["al2023-ami-2023.*-x86_64"]
  }

  filter {
    name   = "architecture"
    values = ["x86_64"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_instance" "this" {
  ami                         = var.ami_id != null ? var.ami_id : data.aws_ami.al2023[0].id
  instance_type               = var.instance_type
  subnet_id                   = var.subnet_id
  vpc_security_group_ids      = var.security_group_ids
  associate_public_ip_address = false
  iam_instance_profile        = var.instance_profile_name

  user_data = templatefile("${path.module}/templates/user_data.sh.tftpl", {
    aws_region          = data.aws_region.current.name
    rabbitmq_secret_arn = var.rabbitmq_secret_arn
    rabbitmq_version    = var.rabbitmq_version
  })
  user_data_replace_on_change = true

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 1
    instance_metadata_tags      = "disabled"
  }

  root_block_device {
    encrypted             = true
    volume_size           = var.root_volume_size
    volume_type           = "gp3"
    delete_on_termination = true
  }

  tags = merge(local.common_tags, { Name = local.name })
}
