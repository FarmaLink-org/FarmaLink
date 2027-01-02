locals {
  name = "${var.project_name}-${var.environment}-bastion"

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Role        = "bastion"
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
  associate_public_ip_address = var.associate_public_ip_address
  iam_instance_profile        = var.instance_profile_name
  key_name                    = var.key_name
  monitoring                  = var.enable_detailed_monitoring

  user_data = templatefile("${path.module}/templates/user_data.sh.tftpl", {
    aws_region           = data.aws_region.current.name
    db_host              = var.db_host
    db_port              = var.db_port
    db_master_secret_arn = var.db_master_secret_arn
    service_secrets      = join(" ", [for svc, arn in var.db_service_secret_arns : "${svc}=${arn}"])
    auto_init            = var.auto_init_databases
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
