variable "project_name" {
  description = "Name of the FarmaLink project."
  type        = string
  default     = "FarmaLink"
}

variable "environment" {
  description = "Deployment environment."
  type        = string

  validation {
    condition     = contains(["qa", "production"], var.environment)
    error_message = "Environment must be qa or production."
  }
}

variable "aws_region" {
  description = "AWS region where resources will be deployed."
  type        = string
  default     = "us-east-1"
}

variable "aws_account_id" {
  description = "Expected AWS Academy account ID."
  type        = string
  default     = "835300723685"

  validation {
    condition     = can(regex("^[0-9]{12}$", var.aws_account_id))
    error_message = "AWS account ID must contain exactly 12 digits."
  }
}

variable "common_tags" {
  description = "Additional tags applied to AWS resources."
  type        = map(string)
  default     = {}
}

variable "image_tag" {
  description = "Image tag deployed by Terraform for every service. In production (IMMUTABLE repositories) pass a tag that already exists, for example the release version."
  type        = string
  default     = "latest"
}

variable "cors_allow_origins" {
  description = "Origins allowed by API Gateway and the services (web, Electron desktop, Capacitor mobile). Add the CloudFront domain when the web deployment exists."
  type        = list(string)
  default = [
    "http://localhost:5173",
    "https://localhost",
    "capacitor://localhost",
    "app://farmalink",
  ]
}

variable "admin_ssh_cidrs" {
  description = "IPv4 CIDR blocks allowed to SSH into the bastion. Leave empty to use SSM Session Manager only."
  type        = list(string)
  default     = []
}

variable "ad_enabled" {
  description = "Enable Active Directory authentication in the identity service."
  type        = bool
  default     = false
}

variable "ad_url" {
  description = "LDAPS URL of the directory. Identity requires ldaps:// when APP_ENV is not local. Replace it with the real Samba AD endpoint once it is deployed."
  type        = string
  default     = "ldaps://ad.farmalink.internal:636"

  validation {
    condition     = startswith(var.ad_url, "ldaps://")
    error_message = "ad_url must start with ldaps://."
  }
}
