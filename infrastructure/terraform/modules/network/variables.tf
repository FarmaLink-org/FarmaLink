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

variable "app_ports" {
  description = "Application ports exposed by the four ECS microservices."
  type        = list(number)
  default     = [8081, 8082, 8083, 8084]

  validation {
    condition = (
      length(var.app_ports) > 0 &&
      length(distinct(var.app_ports)) == length(var.app_ports) &&
      alltrue([for port in var.app_ports : port >= 1 && port <= 65535])
    )
    error_message = "app_ports must contain unique TCP ports between 1 and 65535."
  }
}

variable "db_port" {
  description = "PostgreSQL port."
  type        = number
  default     = 5432
}

variable "mq_port" {
  description = "RabbitMQ port: 5671 (AMQPS, Amazon MQ) or 5672 (AMQP, self-managed RabbitMQ)."
  type        = number
  default     = 5671

  validation {
    condition     = contains([5671, 5672], var.mq_port)
    error_message = "RabbitMQ must use TCP port 5671 (AMQPS) or 5672 (AMQP)."
  }
}

variable "allow_internal_alb_traffic" {
  description = "Allow the private subnets to call the internal ALB on port 80 (service-to-service calls when Cloud Map is unavailable)."
  type        = bool
  default     = true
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
  subnet_count = min(
    length(var.availability_zones),
    length(var.public_subnet_cidrs),
    length(var.private_subnet_cidrs)
  )
}

