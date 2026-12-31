variable "project_name" {
  description = "Project name used in resource names."
  type        = string
}

variable "environment" {
  description = "Deployment environment (qa or production)."
  type        = string
}

variable "subnet_id" {
  description = "Private subnet where the RabbitMQ instance runs."
  type        = string
}

variable "security_group_ids" {
  description = "Security groups attached to the instance (must allow the AMQP port from ECS and the bastion)."
  type        = list(string)
}

variable "rabbitmq_secret_arn" {
  description = "Secrets Manager ARN holding the RabbitMQ credentials as JSON with keys username and password."
  type        = string
}

variable "instance_type" {
  description = "EC2 instance type."
  type        = string
  default     = "t3.small"
}

variable "rabbitmq_version" {
  description = "RabbitMQ Docker image version (the -management variant is used)."
  type        = string
  default     = "3.13"
}

variable "root_volume_size" {
  description = "Root EBS volume size in GiB. RabbitMQ data lives on this volume."
  type        = number
  default     = 20
}

variable "instance_profile_name" {
  description = "Existing instance profile. AWS Academy provides LabInstanceProfile (Secrets Manager and SSM access)."
  type        = string
  default     = "LabInstanceProfile"
  nullable    = true
}

variable "ami_id" {
  description = "Optional AMI ID. Defaults to the latest Amazon Linux 2023."
  type        = string
  default     = null
  nullable    = true
}

variable "tags" {
  description = "Tags applied to all resources."
  type        = map(string)
  default     = {}
}
