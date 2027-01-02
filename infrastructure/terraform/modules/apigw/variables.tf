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

variable "api_name" {
  description = "Optional API name."
  type        = string
  default     = null
  nullable    = true
}

variable "private_subnet_ids" {
  description = "Private subnet IDs used by the API Gateway VPC Link."
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_ids) >= 2
    error_message = "At least two private subnets are required."
  }
}

variable "security_group_ids" {
  description = "Security groups attached to the VPC Link ENIs."
  type        = list(string)

  validation {
    condition     = length(var.security_group_ids) > 0
    error_message = "At least one security group is required."
  }
}

variable "alb_listener_arn" {
  description = "ARN of the internal ALB listener used by the private integration."
  type        = string
}

variable "cors_allow_origins" {
  description = "Origins allowed by CORS."
  type        = list(string)
  default     = ["http://localhost:5173", "https://localhost", "capacitor://localhost", "app://farmalink"]
}

variable "cors_allow_methods" {
  description = "HTTP methods allowed by CORS."
  type        = list(string)
  default     = ["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"]
}

variable "cors_allow_headers" {
  description = "Headers allowed by CORS."
  type        = list(string)
  default     = ["authorization", "content-type", "x-requested-with"]
}

variable "cors_expose_headers" {
  description = "Headers exposed to browser clients."
  type        = list(string)
  default     = ["content-type"]
}

variable "cors_max_age" {
  description = "CORS preflight cache duration in seconds."
  type        = number
  default     = 3600
}

variable "throttling_burst_limit" {
  description = "Maximum burst requests per second."
  type        = number
  default     = 100

  validation {
    condition     = var.throttling_burst_limit >= 0
    error_message = "throttling_burst_limit cannot be negative."
  }
}

variable "throttling_rate_limit" {
  description = "Steady-state request rate per second."
  type        = number
  default     = 50

  validation {
    condition     = var.throttling_rate_limit >= 0
    error_message = "throttling_rate_limit cannot be negative."
  }
}

variable "integration_timeout_milliseconds" {
  description = "Private integration timeout in milliseconds."
  type        = number
  default     = 30000

  validation {
    condition = (
      var.integration_timeout_milliseconds >= 50 &&
      var.integration_timeout_milliseconds <= 30000
    )
    error_message = "Integration timeout must be between 50 and 30000 milliseconds."
  }
}

variable "stage_name" {
  description = "HTTP API stage name."
  type        = string
  default     = "$default"
}

variable "tags" {
  description = "Additional resource tags."
  type        = map(string)
  default     = {}
}