variable "name" {
  description = "Prefix for network resources."
  type        = string
}

variable "vpc_cidr" {
  description = "Main VPC CIDR block."
  type        = string
  default     = "10.40.0.0/16"
}

variable "availability_zones" {
  description = "Availability zones for the network."
  type        = list(string)

  validation {
    condition     = length(var.availability_zones) >= 2
    error_message = "At least two availability zones are required."
  }
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets."
  type        = list(string)

  validation {
    condition     = length(var.public_subnet_cidrs) >= 2
    error_message = "At least two public subnets are required."
  }
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets."
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_cidrs) >= 2
    error_message = "At least two private subnets are required."
  }
}

variable "app_port" {
  description = "Application port exposed by ECS."
  type        = number
  default     = 8080
}

variable "db_port" {
  description = "PostgreSQL port."
  type        = number
  default     = 5432
}

variable "mq_port" {
  description = "ActiveMQ OpenWire TLS port."
  type        = number
  default     = 61617
}

variable "mqtt_port" {
  description = "MQTT over TLS port."
  type        = number
  default     = 8883
}

variable "enable_nat_gateway" {
  description = "Whether to create a shared NAT Gateway."
  type        = bool
  default     = false
}

variable "enable_public_alb_ingress" {
  description = "Whether to allow direct public traffic to ALB."
  type        = bool
  default     = false
}

variable "admin_ssh_cidrs" {
  description = "Approved CIDR blocks for Bastion SSH access."
  type        = list(string)
  default     = []
}

variable "tags" {
  description = "Common resource tags."
  type        = map(string)
  default     = {}
}

locals {
  subnet_count = length(var.availability_zones)
}
