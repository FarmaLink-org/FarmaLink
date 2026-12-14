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
  description = "Private subnet IDs for the RDS DB subnet group."
  type        = list(string)

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "At least two private subnets are required."
  }
}

variable "security_group_ids" {
  description = "Security groups allowed to connect to the RDS instance."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "database_name" {
  description = "Optional initial database. Null keeps the default postgres database; application databases are listed in databases and created by the bastion bootstrap."
  type        = string
  default     = null
  nullable    = true

  validation {
    condition     = var.database_name == null || can(regex("^[A-Za-z][A-Za-z0-9_]{0,62}$", var.database_name))
    error_message = "database_name must start with a letter and contain only letters, numbers, and underscores."
  }
}

variable "master_username" {
  description = "RDS master username."
  type        = string
  default     = "farmalink_admin"

  validation {
    condition     = can(regex("^[A-Za-z][A-Za-z0-9_]{0,62}$", var.master_username))
    error_message = "master_username must start with a letter and contain only letters, numbers, and underscores."
  }
}

variable "manage_master_user_password" {
  description = "Let RDS manage the master password through AWS Secrets Manager."
  type        = bool
  default     = true
}

variable "master_password" {
  description = "Master password when AWS-managed password is disabled. Avoid storing plaintext credentials in Terraform state."
  type        = string
  sensitive   = true
  default     = null
  nullable    = true
}

variable "engine_version" {
  description = "PostgreSQL engine version supported by the selected AWS region."
  type        = string
}

variable "parameter_group_family" {
  description = "Parameter group family matching the PostgreSQL major version."
  type        = string
  default     = "postgres16"
}

variable "instance_class" {
  description = "RDS instance class."
  type        = string
  default     = "db.t3.micro"
}

variable "allocated_storage" {
  description = "Initial allocated storage in GiB."
  type        = number
  default     = 20

  validation {
    condition     = var.allocated_storage >= 20
    error_message = "allocated_storage must be at least 20 GiB."
  }
}

variable "max_allocated_storage" {
  description = "Maximum storage autoscaling limit in GiB."
  type        = number
  default     = 100
}

variable "storage_type" {
  description = "RDS storage type."
  type        = string
  default     = "gp3"

  validation {
    condition     = contains(["gp2", "gp3", "io1", "io2"], var.storage_type)
    error_message = "Unsupported RDS storage type."
  }
}

variable "multi_az" {
  description = "Enable Multi-AZ deployment."
  type        = bool
  default     = false
}

variable "backup_retention_period" {
  description = "Automated backup retention in days."
  type        = number
  default     = 7

  validation {
    condition     = var.backup_retention_period >= 1 && var.backup_retention_period <= 35
    error_message = "Backup retention must be between 1 and 35 days."
  }
}

variable "backup_window" {
  description = "Preferred automated backup window in UTC."
  type        = string
  default     = "03:00-04:00"
}

variable "maintenance_window" {
  description = "Preferred maintenance window in UTC."
  type        = string
  default     = "sun:04:00-sun:05:00"
}

variable "deletion_protection" {
  description = "Enable RDS deletion protection."
  type        = bool
  default     = true
}

variable "skip_final_snapshot" {
  description = "Skip final snapshot when deleting the instance."
  type        = bool
  default     = false
}

variable "apply_immediately" {
  description = "Apply modifications immediately."
  type        = bool
  default     = false
}

variable "auto_minor_version_upgrade" {
  description = "Enable automatic minor version upgrades."
  type        = bool
  default     = true
}

variable "performance_insights_enabled" {
  description = "Enable Performance Insights."
  type        = bool
  default     = false
}

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}

variable "databases" {
  description = "Microservices that get an isolated database named <project_name>_<service> on this instance."
  type        = list(string)
  default     = ["identity", "organization", "workforce", "consumption"]
}
