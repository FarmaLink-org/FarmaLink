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
  description = "Existing, region-compatible EC2 AMI ID."
  type        = string

  validation {
    condition     = can(regex("^ami-[0-9a-fA-F]+$", var.ami_id))
    error_message = "ami_id must be a valid AMI identifier."
  }
}

variable "instance_type" {
  description = "EC2 instance type."
  type        = string
  default     = "t3.micro"
}

variable "vpc_id" {
  description = "VPC ID where the bastion security group will be created."
  type        = string
}

variable "subnet_id" {
  description = "Subnet ID where the bastion instance will be launched."
  type        = string
}

variable "associate_public_ip_address" {
  description = "Whether to associate a public IP. Keep false when using private access through SSM."
  type        = bool
  default     = false
}

variable "allowed_ssh_cidr_blocks" {
  description = "Explicit IPv4 CIDR blocks allowed to connect over SSH. Empty disables SSH ingress."
  type        = list(string)
  default     = []

  validation {
    condition = alltrue([
      for cidr in var.allowed_ssh_cidr_blocks :
      can(cidrhost(cidr, 0)) &&
      !strcontains(cidr, ":") &&
      cidr != "0.0.0.0/0"
    ])
    error_message = "Each SSH CIDR must be a valid IPv4 CIDR block."
  }
}

variable "instance_profile_name" {
  description = "Optional existing IAM instance profile name, for example an Academy-provided profile."
  type        = string
  default     = null
  nullable    = true
}

variable "root_volume_size" {
  description = "Encrypted root volume size in GiB."
  type        = number
  default     = 8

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

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}