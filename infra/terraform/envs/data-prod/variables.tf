variable "environment" {
  type = string
}

variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "vpc_cidr" {
  type = string
}

variable "db_instance_class" {
  type    = string
  default = "db.t3.micro"
}

variable "engine_version" {
  type        = string
  description = "PostgreSQL major version for all four RDS instances"
  default     = "16"
}

variable "db_master_username" {
  type = string
}

variable "identity_db_password" {
  type      = string
  sensitive = true
}

variable "access_policy_db_password" {
  type      = string
  sensitive = true
}

variable "access_control_db_password" {
  type      = string
  sensitive = true
}

variable "access_event_db_password" {
  type      = string
  sensitive = true
}

variable "allowed_cidr_blocks" {
  type        = list(string)
  description = "App-lab / operator CIDRs allowed to connect. Avoid 0.0.0.0/0 outside short Academy demos."
}
