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

# AWS Academy pre-creates the EKS roles with a per-lab prefix and suffix
# (e.g. c1234l5678t1w123456-LabEksClusterRole-AbCdEf). IAM roles cannot be created.
data "aws_iam_roles" "eks_cluster" {
  name_regex = ".*LabEksClusterRole.*"

  lifecycle {
    postcondition {
      condition     = length(self.arns) == 1
      error_message = "Expected exactly one pre-created LabEksClusterRole in this lab."
    }
  }
}

data "aws_iam_roles" "eks_node" {
  name_regex = ".*LabEksNodeRole.*"

  lifecycle {
    postcondition {
      condition     = length(self.arns) == 1
      error_message = "Expected exactly one pre-created LabEksNodeRole in this lab."
    }
  }
}

# VPC
resource "aws_vpc" "main" {
  cidr_block           = var.vpc_cidr
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = {
    Name        = "${var.cluster_name}-vpc"
    Environment = var.environment
  }
}

# The kubernetes.io tags let EKS discover these subnets for the public load balancer.
resource "aws_subnet" "public_a" {
  vpc_id                  = aws_vpc.main.id
  cidr_block              = cidrsubnet(var.vpc_cidr, 8, 1)
  availability_zone       = "${var.aws_region}a"
  map_public_ip_on_launch = true

  tags = {
    Name                                        = "${var.cluster_name}-public-a"
    "kubernetes.io/role/elb"                    = "1"
    "kubernetes.io/cluster/${var.cluster_name}" = "shared"
  }
}

resource "aws_subnet" "public_b" {
  vpc_id                  = aws_vpc.main.id
  cidr_block              = cidrsubnet(var.vpc_cidr, 8, 2)
  availability_zone       = "${var.aws_region}b"
  map_public_ip_on_launch = true

  tags = {
    Name                                        = "${var.cluster_name}-public-b"
    "kubernetes.io/role/elb"                    = "1"
    "kubernetes.io/cluster/${var.cluster_name}" = "shared"
  }
}

resource "aws_internet_gateway" "igw" {
  vpc_id = aws_vpc.main.id

  tags = {
    Name = "${var.cluster_name}-igw"
  }
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.igw.id
  }
}

resource "aws_route_table_association" "public_a" {
  subnet_id      = aws_subnet.public_a.id
  route_table_id = aws_route_table.public.id
}

resource "aws_route_table_association" "public_b" {
  subnet_id      = aws_subnet.public_b.id
  route_table_id = aws_route_table.public.id
}

# EKS Cluster
# No pinned Kubernetes version: EKS picks its current default, which is in standard support.
resource "aws_eks_cluster" "main" {
  name     = var.cluster_name
  role_arn = one(data.aws_iam_roles.eks_cluster.arns)

  vpc_config {
    subnet_ids             = [aws_subnet.public_a.id, aws_subnet.public_b.id]
    endpoint_public_access = true
  }

  # Extended support costs six times the standard control plane price.
  upgrade_policy {
    support_type = "STANDARD"
  }

  tags = {
    Environment = var.environment
  }
}

resource "aws_eks_node_group" "main" {
  cluster_name    = aws_eks_cluster.main.name
  node_group_name = "${var.cluster_name}-nodes"
  node_role_arn   = one(data.aws_iam_roles.eks_node.arns)
  subnet_ids      = [aws_subnet.public_a.id, aws_subnet.public_b.id]
  instance_types  = [var.node_instance_type]

  scaling_config {
    desired_size = var.desired_nodes
    max_size     = var.desired_nodes + 1
    min_size     = 1
  }

  tags = {
    Environment = var.environment
  }

  # Nodes need the internet route to join the cluster.
  depends_on = [
    aws_route_table_association.public_a,
    aws_route_table_association.public_b
  ]
}

output "cluster_name" {
  value = aws_eks_cluster.main.name
}

output "cluster_endpoint" {
  value = aws_eks_cluster.main.endpoint
}

output "vpc_id" {
  value = aws_vpc.main.id
}
