# -----------------------------
# Task Definitions
# -----------------------------
resource "aws_ecs_task_definition" "identity" {
  family                   = "identity-service"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = "256"
  memory                   = "512"
  execution_role_arn       = "arn:aws:iam::654654507055:role/LabRole"   # <-- cambia si es otro

  container_definitions = jsonencode([{
    name  = "identity-service"
    image = "654654507055.dkr.ecr.us-east-1.amazonaws.com/gestcontroller/identity-service:latest"
    portMappings = [{
      containerPort = 8081
      hostPort      = 8081
    }]
    essential = true
  }])
}

resource "aws_ecs_task_definition" "policy" {
  family                   = "access-policy-service"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = "256"
  memory                   = "512"
  execution_role_arn       = "arn:aws:iam::654654507055:role/LabRole"   # <-- cambia si es otro

  container_definitions = jsonencode([{
    name  = "access-policy-service"
    image = "654654507055.dkr.ecr.us-east-1.amazonaws.com/gestcontroller/access-policy-service:latest"
    portMappings = [{
      containerPort = 8082
      hostPort      = 8082
    }]
    essential = true
  }])
}

# -----------------------------
# ECS Services
# -----------------------------
resource "aws_ecs_service" "identity" {
  name            = "identity-service"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.identity.arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = [aws_subnet.public_a.id, aws_subnet.public_b.id]
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = true
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.identity.arn
    container_name   = "identity-service"
    container_port   = 8081
  }
}

resource "aws_ecs_service" "policy" {
  name            = "access-policy-service"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.policy.arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = [aws_subnet.public_a.id, aws_subnet.public_b.id]
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = true
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.policy.arn
    container_name   = "access-policy-service"
    container_port   = 8082
  }
}