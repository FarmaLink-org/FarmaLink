variable "project_name" {
  description = "Project identifier used in secret names."
  type        = string
  default     = "farmalink"

  validation {
    condition     = can(regex("^[A-Za-z0-9/_+=.@-]+$", var.project_name))
    error_message = "project_name contains unsupported characters."
  }
}

variable "environment" {
  description = "Deployment environment."
  type        = string

  validation {
    condition     = contains(["qa", "production"], var.environment)
    error_message = "environment must be qa or production."
  }
}

variable "secret_names" {
  description = "Set of secret identifiers created empty (values set out-of-band, for example directory-bind). Values are not stored by this module."
  type        = set(string)
  default     = []

  validation {
    condition = alltrue([
      for name in var.secret_names :
      length(trimspace(name)) > 0 &&
      length(name) <= 450 &&
      can(regex("^[A-Za-z0-9/_+=.@-]+$", name))
    ])
    error_message = "Each secret name must be non-empty, at most 450 characters, and contain only letters, numbers, /, _, +, =, ., @, or -."
  }
}

variable "kms_key_id" {
  description = "Optional customer-managed KMS key ID or ARN. Null uses the AWS-managed key."
  type        = string
  default     = null
  nullable    = true
}

variable "recovery_window_in_days" {
  description = "Days before a deleted secret is permanently removed. 0 deletes immediately (useful in QA)."
  type        = number
  default     = 7

  validation {
    condition     = var.recovery_window_in_days == 0 || (var.recovery_window_in_days >= 7 && var.recovery_window_in_days <= 30)
    error_message = "recovery_window_in_days must be 0 (delete immediately) or between 7 and 30."
  }
}

variable "tags" {
  description = "Additional tags applied to the secrets."
  type        = map(string)
  default     = {}
}

variable "database_services" {
  description = "Microservices that get their own PostgreSQL role, database name and generated password."
  type        = set(string)
  default     = ["identity", "organization", "workforce", "consumption"]
}

variable "create_rabbitmq_credentials" {
  description = "Generate the RabbitMQ application credentials secret."
  type        = bool
  default     = true
}

variable "rabbitmq_username" {
  description = "RabbitMQ application username."
  type        = string
  default     = "farmalink"
}

variable "create_jwt_keypair" {
  description = "Generate the JWT RSA key pair secret used by the identity service."
  type        = bool
  default     = true
}
