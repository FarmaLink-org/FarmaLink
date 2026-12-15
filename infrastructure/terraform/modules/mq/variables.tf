variable "project_name" {
  description = "Project name."
  type        = string
  default     = "farmalink"
}

variable "environment" {
  description = "Deployment environment."
  type        = string

  validation {
    condition     = contains(["qa", "production"], var.environment)
    error_message = "environment must be qa or production."
  }
}

variable "subnet_ids" {
  description = "Private subnet IDs assigned to the RabbitMQ broker."
  type        = list(string)

  validation {
    condition     = length(var.subnet_ids) >= 1
    error_message = "At least one private subnet is required."
  }
}

variable "security_group_ids" {
  description = "Security groups attached to the broker."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "broker_name" {
  description = "Optional Amazon MQ RabbitMQ broker name."
  type        = string
  default     = null
  nullable    = true
}

variable "engine_version" {
  description = "RabbitMQ engine version supported by Amazon MQ."
  type        = string
}

variable "instance_type" {
  description = "Amazon MQ RabbitMQ broker instance type. mq.t3.micro is deprecated and unavailable for new brokers and never supports clusters."
  type        = string
  default     = "mq.m7g.medium"
}

variable "deployment_mode" {
  description = "RabbitMQ deployment mode."
  type        = string
  default     = "SINGLE_INSTANCE"

  validation {
    condition = contains(
      ["SINGLE_INSTANCE", "CLUSTER_MULTI_AZ"],
      var.deployment_mode
    )
    error_message = "RabbitMQ supports SINGLE_INSTANCE or CLUSTER_MULTI_AZ."
  }
}

variable "username" {
  description = "RabbitMQ administrator username."
  type        = string

  validation {
    condition     = length(var.username) >= 1 && length(var.username) <= 100
    error_message = "Username must contain between 1 and 100 characters."
  }
}

variable "password" {
  description = "RabbitMQ administrator password. Sensitive, but stored in Terraform state."
  type        = string
  sensitive   = true

  validation {
    condition = (
      length(var.password) >= 12 &&
      length(var.password) <= 250 &&
      !strcontains(var.password, ",")
    )
    error_message = "RabbitMQ password must contain 12 to 250 characters and cannot contain commas."
  }
}

variable "general_logging" {
  description = "Enable general RabbitMQ broker logging."
  type        = bool
  default     = true
}

variable "publicly_accessible" {
  description = "Whether the broker is publicly accessible."
  type        = bool
  default     = false
}

variable "auto_minor_version_upgrade" {
  description = "Enable automatic minor engine version upgrades."
  type        = bool
  default     = true
}

variable "apply_immediately" {
  description = "Apply broker modifications immediately."
  type        = bool
  default     = false
}

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}
