variable "services" {
  description = "List of FarmaLink microservice names to provision ECR repositories for."
  type        = list(string)
  default = [
    "identity",
    "organization",
    "agreement",
    "workforce",
    "catalog",
    "consumption",
    "reconciliation",
    "campaign",
    "notification",
    "analytics",
    "integration"
  ]
}

variable "environment" {
  description = "Deployment environment (qa or production)."
  type        = string

  validation {
    condition     = contains(["qa", "production"], var.environment)
    error_message = "Environment must be qa or production."
  }
}

variable "image_tag_mutability" {
  description = "Image tag mutability setting for ECR repositories (MUTABLE or IMMUTABLE)."
  type        = string
  default     = "MUTABLE"

  validation {
    condition     = contains(["MUTABLE", "IMMUTABLE"], var.image_tag_mutability)
    error_message = "image_tag_mutability must be MUTABLE or IMMUTABLE."
  }
}

variable "max_image_count" {
  description = "Maximum number of images to retain in ECR lifecycle policy."
  type        = number
  default     = 10

  validation {
    condition     = var.max_image_count > 0
    error_message = "max_image_count must be greater than 0."
  }
}

variable "common_tags" {
  description = "Tags applied to all ECR repositories created by this module."
  type        = map(string)
  default     = {}
}