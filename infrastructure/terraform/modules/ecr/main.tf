locals {
  env_slug = var.environment == "production" ? "prod" : var.environment
}

resource "aws_ecr_repository" "services" {
  for_each = toset(var.services)

  name                 = "farmalink-${local.env_slug}/${each.value}"
  image_tag_mutability = var.image_tag_mutability

  image_scanning_configuration {
    scan_on_push = true
  }

  tags = merge(
    var.common_tags,
    {
      Name        = "farmalink-${local.env_slug}/${each.value}"
      Service     = each.value
      Environment = var.environment
    }
  )
}

resource "aws_ecr_lifecycle_policy" "services" {
  for_each = aws_ecr_repository.services

  repository = each.value.name

  policy = jsonencode({
    rules = [
      {
        rulePriority = 1
        description  = "Keep only the last ${var.max_image_count} images"
        selection = {
          tagStatus   = "any"
          countType   = "imageCountMoreThan"
          countNumber = var.max_image_count
        }
        action = {
          type = "expire"
        }
      }
    ]
  })
}