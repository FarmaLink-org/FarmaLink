variable "project_name" {
  description = "Project identifier."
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

variable "ami_id" {
  description = "Optional AMI ID. When null the latest Amazon Linux 2023 x86_64 AMI is used."
  type        = string
  default     = null
  nullable    = true

  validation {
    condition     = var.ami_id == null || can(regex("^ami-[0-9a-fA-F]+$", var.ami_id))
    error_message = "ami_id must be a valid AMI identifier."
  }
}

variable "instance_type" {
  description = "EC2 instance type."
  type        = string
  default     = "t3.micro"
}

variable "subnet_id" {
  description = "Subnet ID where the bastion is launched (a public subnet when associate_public_ip_address is true)."
  type        = string
}

variable "security_group_ids" {
  description = "Security groups attached to the bastion. Use the bastion security group of the network module: the data security group already allows it to reach PostgreSQL and RabbitMQ."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "associate_public_ip_address" {
  description = "Assign a public IP so the instance reaches SSM and package repositories. Use false only when the VPC has NAT or VPC endpoints."
  type        = bool
  default     = true
}

variable "instance_profile_name" {
  description = "Existing instance profile. AWS Academy provides LabInstanceProfile (SSM and Secrets Manager access)."
  type        = string
  default     = "LabInstanceProfile"
  nullable    = true
}

variable "key_name" {
  description = "Optional EC2 key pair for SSH. Leave null to use SSM Session Manager only."
  type        = string
  default     = null
  nullable    = true
}

variable "root_volume_size" {
  description = "Encrypted root volume size in GiB."
  type        = number
  default     = 20

  validation {
    condition     = var.root_volume_size >= 8 && var.root_volume_size <= 100
    error_message = "root_volume_size must be between 8 and 100 GiB."
  }
}

variable "enable_detailed_monitoring" {
  description = "Enable detailed EC2 monitoring."
  type        = bool
  default     = false
}

variable "db_host" {
  description = "RDS address (output endpoint of the rds module)."
  type        = string
}

variable "db_port" {
  description = "RDS port."
  type        = number
  default     = 5432
}

variable "db_master_secret_arn" {
  description = "ARN of the secret with the RDS master credentials (json keys username and password), for example master_user_secret_arn of the rds module."
  type        = string
}

variable "db_service_secret_arns" {
  description = "Map service => ARN of the secret with the service database credentials (json keys username, password, dbname). Produced by the secrets module."
  type        = map(string)
}

variable "auto_init_databases" {
  description = "Run the database bootstrap automatically at first boot (retries until RDS accepts connections). It can always be re-run with sudo /opt/farmalink/init-databases.sh."
  type        = bool
  default     = true
}

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}
