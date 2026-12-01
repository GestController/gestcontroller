# -----------------------------
# ECR Repositories
# -----------------------------
resource "aws_ecr_repository" "identity" {
  name = "gestcontroller/identity-service"
}

resource "aws_ecr_repository" "policy" {
  name = "gestcontroller/access-policy-service"
}

# -----------------------------
# Security Groups
# -----------------------------
resource "aws_security_group" "alb" {
  name   = "gestcontroller-qa-alb-sg"
  vpc_id = aws_vpc.main.id

  ingress {
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "aws_security_group" "ecs" {
  name   = "gestcontroller-qa-ecs-sg"
  vpc_id = aws_vpc.main.id

  ingress {
    from_port       = 8081
    to_port         = 8082
    protocol        = "tcp"
    security_groups = [aws_security_group.alb.id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

# -----------------------------
# Application Load Balancer
# -----------------------------
resource "aws_lb" "main" {
  name               = "gestcontroller-qa-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = [aws_subnet.public_a.id]

  tags = {
    Name = "gestcontroller-qa-alb"
  }
}

resource "aws_lb_target_group" "identity" {
  name        = "identity-tg"
  port        = 8081
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path = "/actuator/health"
  }
}

resource "aws_lb_target_group" "policy" {
  name        = "policy-tg"
  port        = 8082
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path = "/actuator/health"
  }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.main.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"
    fixed_response {
      content_type = "text/plain"
      message_body = "GestController QA"
      status_code  = "200"
    }
  }
}

# -----------------------------
# ECS Cluster
# -----------------------------
resource "aws_ecs_cluster" "main" {
  name = "gestcontroller-qa"
}

# -----------------------------
# IAM Role for ECS Tasks
# -----------------------------
resource "aws_iam_role" "ecs_task_execution" {
  name = "gestcontroller-qa-ecs-task-execution"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Action = "sts:AssumeRole"
      Effect = "Allow"
      Principal = {
        Service = "ecs-tasks.amazonaws.com"
      }
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_task_execution" {
  role       = aws_iam_role.ecs_task_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

# -----------------------------
# Outputs
# -----------------------------
output "alb_dns" {
  value = aws_lb.main.dns_name
}

output "ecr_identity_url" {
  value = aws_ecr_repository.identity.repository_url
}

output "ecr_policy_url" {
  value = aws_ecr_repository.policy.repository_url
}