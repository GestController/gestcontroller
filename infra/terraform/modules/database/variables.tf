variable "name_prefix" {
  type        = string
  description = "Unique RDS identifier prefix, e.g. gc-qa-identity"
}

variable "environment" {
  type = string
}

variable "service_name" {
  type        = string
  description = "Microservice that owns this database"
}

variable "vpc_id" {
  type = string
}

variable "subnet_ids" {
  type = list(string)
}

variable "allowed_cidr_blocks" {
  type        = list(string)
  description = "CIDRs allowed to reach PostgreSQL (app lab NAT/public IPs or 0.0.0.0/0 only for short Academy demos)"
}

variable "db_name" {
  type = string
}

variable "master_username" {
  type = string
}

variable "master_password" {
  type      = string
  sensitive = true
}

variable "instance_class" {
  type    = string
  default = "db.t3.micro"
}

variable "engine_version" {
  type        = string
  description = "PostgreSQL major version. RDS rejects deprecated minors such as 16.3 for new instances."
  default     = "16"
}

variable "allocated_storage" {
  type    = number
  default = 20
}

variable "max_allocated_storage" {
  type    = number
  default = 50
}

variable "publicly_accessible" {
  type        = bool
  description = "Required between separate AWS Academy labs without VPC peering"
  default     = true
}

variable "backup_retention_period" {
  type    = number
  default = 1
}
