environment  = "qa"
cluster_name = "gestcontroller-qa"
# t3.micro (1 GiB, 4 pods) cannot host the system pods plus four Spring Boot services.
node_instance_type = "t3.medium"
desired_nodes      = 1
aws_region         = "us-east-1"
vpc_cidr           = "10.0.0.0/16"
