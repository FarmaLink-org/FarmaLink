resource "aws_security_group" "this" {
  name        = "${var.project_name}-${var.environment}-bastion-sg"
  description = "Restricted administrative access for ${var.project_name}."
  vpc_id      = var.vpc_id

  dynamic "ingress" {
    for_each = var.allowed_ssh_cidr_blocks

    content {
      description = "SSH administrative access"
      from_port   = 22
      to_port     = 22
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }

  egress {
    description = "Outbound traffic"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = merge(
    {
      Name        = "${var.project_name}-${var.environment}-bastion-sg"
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    },
    var.tags
  )
}

resource "aws_instance" "this" {
  ami                         = var.ami_id
  instance_type               = var.instance_type
  subnet_id                   = var.subnet_id
  vpc_security_group_ids      = [aws_security_group.this.id]
  associate_public_ip_address = var.associate_public_ip_address
  iam_instance_profile        = var.instance_profile_name

  monitoring = var.enable_detailed_monitoring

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

  tags = merge(
    {
      Name        = "${var.project_name}-${var.environment}-bastion"
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Role        = "bastion"
    },
    var.tags
  )

  lifecycle {
    precondition {
      condition = (
        !var.associate_public_ip_address ||
        length(var.allowed_ssh_cidr_blocks) > 0
      )
      error_message = "A public bastion requires at least one restricted SSH CIDR block."
    }
  }
}