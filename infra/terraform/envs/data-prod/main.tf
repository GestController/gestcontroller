terraform {
  required_version = ">= 1.6.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

resource "aws_vpc" "data" {
  cidr_block           = var.vpc_cidr
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = {
    Name        = "gestcontroller-${var.environment}-data-vpc"
    Environment = var.environment
    Role        = "data"
  }
}

resource "aws_subnet" "data_a" {
  vpc_id                  = aws_vpc.data.id
  cidr_block              = cidrsubnet(var.vpc_cidr, 8, 1)
  availability_zone       = "${var.aws_region}a"
  map_public_ip_on_launch = true

  tags = {
    Name = "gestcontroller-${var.environment}-data-a"
  }
}

resource "aws_subnet" "data_b" {
  vpc_id                  = aws_vpc.data.id
  cidr_block              = cidrsubnet(var.vpc_cidr, 8, 2)
  availability_zone       = "${var.aws_region}b"
  map_public_ip_on_launch = true

  tags = {
    Name = "gestcontroller-${var.environment}-data-b"
  }
}

resource "aws_internet_gateway" "data" {
  vpc_id = aws_vpc.data.id

  tags = {
    Name = "gestcontroller-${var.environment}-data-igw"
  }
}

resource "aws_route_table" "data" {
  vpc_id = aws_vpc.data.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.data.id
  }
}

resource "aws_route_table_association" "data_a" {
  subnet_id      = aws_subnet.data_a.id
  route_table_id = aws_route_table.data.id
}

resource "aws_route_table_association" "data_b" {
  subnet_id      = aws_subnet.data_b.id
  route_table_id = aws_route_table.data.id
}

module "identity_db" {
  source = "../../modules/database"

  name_prefix             = "gc-${var.environment}-identity"
  environment             = var.environment
  service_name            = "identity-service"
  vpc_id                  = aws_vpc.data.id
  subnet_ids              = [aws_subnet.data_a.id, aws_subnet.data_b.id]
  allowed_cidr_blocks     = var.allowed_cidr_blocks
  db_name                 = "identity_service"
  master_username         = var.db_master_username
  master_password         = var.identity_db_password
  instance_class          = var.db_instance_class
  engine_version          = var.engine_version
  publicly_accessible     = true
  backup_retention_period = 3
}

module "access_policy_db" {
  source = "../../modules/database"

  name_prefix             = "gc-${var.environment}-policy"
  environment             = var.environment
  service_name            = "access-policy-service"
  vpc_id                  = aws_vpc.data.id
  subnet_ids              = [aws_subnet.data_a.id, aws_subnet.data_b.id]
  allowed_cidr_blocks     = var.allowed_cidr_blocks
  db_name                 = "access_policy"
  master_username         = var.db_master_username
  master_password         = var.access_policy_db_password
  instance_class          = var.db_instance_class
  engine_version          = var.engine_version
  publicly_accessible     = true
  backup_retention_period = 3
}

module "access_control_db" {
  source = "../../modules/database"

  name_prefix             = "gc-${var.environment}-control"
  environment             = var.environment
  service_name            = "access-control-service"
  vpc_id                  = aws_vpc.data.id
  subnet_ids              = [aws_subnet.data_a.id, aws_subnet.data_b.id]
  allowed_cidr_blocks     = var.allowed_cidr_blocks
  db_name                 = "access_control"
  master_username         = var.db_master_username
  master_password         = var.access_control_db_password
  instance_class          = var.db_instance_class
  engine_version          = var.engine_version
  publicly_accessible     = true
  backup_retention_period = 3
}

module "access_event_db" {
  source = "../../modules/database"

  name_prefix             = "gc-${var.environment}-event"
  environment             = var.environment
  service_name            = "access-event-service"
  vpc_id                  = aws_vpc.data.id
  subnet_ids              = [aws_subnet.data_a.id, aws_subnet.data_b.id]
  allowed_cidr_blocks     = var.allowed_cidr_blocks
  db_name                 = "access_event"
  master_username         = var.db_master_username
  master_password         = var.access_event_db_password
  instance_class          = var.db_instance_class
  engine_version          = var.engine_version
  publicly_accessible     = true
  backup_retention_period = 3
}
