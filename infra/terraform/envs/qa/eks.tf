# -----------------------------
# EKS Cluster
# -----------------------------
resource "aws_eks_cluster" "main" {
  name     = "gestcontroller-qa"
  role_arn = "arn:aws:iam::654654507055:role/LabEksClusterRole"
  version  = "1.29"

  vpc_config {
    subnet_ids = [
      aws_subnet.public_a.id,
      aws_subnet.public_b.id
    ]
    endpoint_public_access = true
  }

  tags = {
    Name = "gestcontroller-qa"
  }
}

# -----------------------------
# EKS Node Group
# -----------------------------
resource "aws_eks_node_group" "main" {
  cluster_name    = aws_eks_cluster.main.name
  node_group_name = "gestcontroller-qa-nodes"
  node_role_arn   = "arn:aws:iam::654654507055:role/LabEksNodeRole"   # ajusta si el nombre es diferente
  subnet_ids      = [aws_subnet.public_a.id, aws_subnet.public_b.id]

  scaling_config {
    desired_size = 1
    max_size     = 2
    min_size     = 1
  }

  instance_types = ["t3.micro"]

  tags = {
    Name = "gestcontroller-qa-nodes"
  }
}

output "eks_cluster_name" {
  value = aws_eks_cluster.main.name
}

output "eks_cluster_endpoint" {
  value = aws_eks_cluster.main.endpoint
}