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

variable "vpc_id" {
  description = "VPC ID where the ALB and target groups operate."
  type        = string
}

variable "subnet_ids" {
  description = "Subnet IDs for the internal ALB. Use private subnets."
  type        = list(string)

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "At least two subnets are required."
  }
}

variable "security_group_ids" {
  description = "Security groups attached to the ALB."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "internal" {
  description = "Whether the ALB is internal."
  type        = bool
  default     = true
}

variable "load_balancer_name" {
  description = "Optional ALB name. Must be unique in the region."
  type        = string
  default     = null
  nullable    = true
}

variable "default_target_group_key" {
  description = "Key of the target group receiving default traffic."
  type        = string
  default     = "default"
}

variable "target_groups" {
  description = "Target groups keyed by microservice. Additional groups receive traffic through path-based listener rules."
  type = map(object({
    port              = number
    protocol          = optional(string, "HTTP")
    health_check_path = optional(string, "/actuator/health/liveness")
    path_patterns     = optional(list(string), [])
    priority          = optional(number)
  }))

  validation {
    condition = alltrue([
      for target_group in values(var.target_groups) :
      target_group.port >= 1 &&
      target_group.port <= 65535 &&
      contains(["HTTP", "HTTPS"], target_group.protocol)
    ])
    error_message = "Target group ports must be valid and protocols must be HTTP or HTTPS."
  }
}

variable "listener_port" {
  description = "HTTP listener port."
  type        = number
  default     = 80
}

variable "enable_deletion_protection" {
  description = "Enable ALB deletion protection."
  type        = bool
  default     = false
}

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}