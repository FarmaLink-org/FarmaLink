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

  lifecycle {
    prevent_destroy = true
  }
}