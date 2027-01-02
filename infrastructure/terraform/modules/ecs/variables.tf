variable "project_name" {
  description = "Project name used to identify ECS resources."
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
  description = "VPC ID where ECS and Cloud Map resources will be created."
  type        = string
}

variable "create_cluster" {
  description = "Whether this module invocation creates the shared ECS cluster."
  type        = bool
  default     = true
}

variable "existing_cluster_id" {
  description = "Existing ECS cluster ID or ARN to reuse instead of creating a cluster."
  type        = string
  default     = null
  nullable    = true
}

variable "enable_service_discovery" {
  description = "Register the service in AWS Cloud Map. Disable where servicediscovery:* is not allowed (AWS Academy Learner Lab)."
  type        = bool
  default     = true
}

variable "create_service_discovery_namespace" {
  description = "Create the shared private DNS namespace."
  type        = bool
  default     = true
}

variable "existing_service_discovery_namespace_id" {
  description = "Existing shared Cloud Map namespace ID."
  type        = string
  default     = null
  nullable    = true
}

variable "private_subnet_ids" {
  description = "Private subnet IDs used by Fargate tasks."
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_ids) >= 2
    error_message = "At least two private subnets are required for the ECS service."
  }
}

variable "security_group_ids" {
  description = "Security groups attached to Fargate tasks."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "service_name" {
  description = "Logical name of the ECS service."
  type        = string
}

variable "container_name" {
  description = "Container name used by the task definition and optional ALB target group."
  type        = string
}

variable "container_image" {
  description = "Container image URI."
  type        = string
}

variable "container_port" {
  description = "Application port exposed by the container."
  type        = number
  default     = 8080

  validation {
    condition     = var.container_port >= 1 && var.container_port <= 65535
    error_message = "container_port must be between 1 and 65535."
  }
}

variable "task_cpu" {
  description = "Fargate task CPU units."
  type        = number
  default     = 256
}

variable "task_memory" {
  description = "Fargate task memory in MiB."
  type        = number
  default     = 512
}

variable "desired_count" {
  description = "Desired number of running ECS tasks."
  type        = number
  default     = 1

  validation {
    condition     = var.desired_count >= 1
    error_message = "desired_count must be at least 1."
  }
}

variable "assign_public_ip" {
  description = "Whether Fargate tasks receive public IP addresses."
  type        = bool
  default     = false
}

variable "target_group_arn" {
  description = "Optional ALB target group ARN. Leave null when the service is not registered behind an ALB."
  type        = string
  default     = null
  nullable    = true
}

variable "create_execution_role" {
  description = "Create a dedicated ECS task execution role. Keep false on AWS Academy (LabRole is used instead)."
  type        = bool
  default     = false
}

variable "existing_execution_role_arn" {
  description = "Existing execution role ARN. Use this when IAM role creation is restricted."
  type        = string
  default     = null
  nullable    = true
}

variable "create_task_role" {
  description = "Create a dedicated application task role."
  type        = bool
  default     = false
}

variable "existing_task_role_arn" {
  description = "Existing application task role ARN."
  type        = string
  default     = null
  nullable    = true
}

variable "environment_variables" {
  description = "Environment variables passed to the container."
  type        = map(string)
  default     = {}
}

variable "container_health_check" {
  description = "Optional ECS container health-check command. Example: [\"CMD-SHELL\", \"curl -f http://localhost:8080/health || exit 1\"]."
  type        = list(string)
  default     = []
}

variable "log_retention_days" {
  description = "CloudWatch log retention in days."
  type        = number
  default     = 30
}

variable "enable_container_insights" {
  description = "Enable ECS Container Insights."
  type        = bool
  default     = true
}

variable "tags" {
  description = "Additional tags applied to ECS resources."
  type        = map(string)
  default     = {}
}


variable "use_lab_role" {
  description = "Use the pre-provisioned role named lab_role_name when no role ARN is given and no role is created (AWS Academy Learner Lab)."
  type        = bool
  default     = true
}

variable "lab_role_name" {
  description = "Name of the pre-provisioned IAM role used as execution and task role."
  type        = string
  default     = "LabRole"
}

variable "secrets" {
  description = "Container secrets: ENV_NAME => Secrets Manager valueFrom (secret ARN, or ARN:json-key:: to read one JSON key)."
  type        = map(string)
  default     = {}
}
