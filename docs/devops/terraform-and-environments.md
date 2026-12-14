# Terraform and Environments (QA and Production)

**Version:** 0.1 · **Status:** Draft (GestC06)

## 1. Structure
```
infra/
├── modules/
│   ├── network/        Network, subnets, security groups
│   ├── alb/            Load balancer
│   ├── compute/        Service instances
│   ├── database/       Database
│   ├── messaging/      Queues, SNS and DLQ
│   ├── lambda/         Functions
│   ├── s3-frontend/    Dashboard bucket
│   └── bastion/        Administrative access
└── envs/
    ├── qa/             App lab QA (VPC + EKS)
    ├── prod/           App lab Production (VPC + EKS)
    ├── data-qa/        Data lab QA (RDS per microservice)
    └── data-prod/      Data lab Production (RDS per microservice)
```
App and data stacks use the same modules; credentials and state stay per lab account.

## 2. Values per environment
| Value | QA apps | QA data | Production apps | Production data |
|---|---|---|---|---|
| AWS lab | Lab A | Lab B | Lab C | Lab D |
| Workload | EKS / ECR | RDS PostgreSQL | EKS / ECR | RDS PostgreSQL |
| Instance size | Minimum sufficient | `db.t3.micro` | To be defined in GestC14 | `db.t3.micro` (raise only if needed) |
| Instances per service | 1 | 1 DB each | To be defined | 1 DB each |
| High availability | No | No | Only if budget allows | No (lab budget) |

Sandbox/test labs are not Terraform environments for `qa`/`prod`.

## 3. Several labs with Terraform
Each lab is a separate account. Configure one AWS CLI profile per lab (`lab-qa`, `lab-qa-data`, `lab-prod`, `lab-prod-data`) and apply the matching `envs/*` folder with that profile. GitHub Actions maps the same split to Environments `qa`, `data-qa`, `prod`, `data-prod`.

## 4. Lab particularities
If they are AWS Academy Learner Labs (to be confirmed):
- **IAM:** roles cannot be created; Terraform must **reference** the existing role (LabRole) instead of creating it.
- **Temporary credentials:** renewed every session (about 4 hours) and copied into the local profile. Never committed to the repository.
- **Regions:** us-east-1 or us-west-2.
- Some services may be limited; see alternatives in `../architecture/aws-infrastructure.md`.

## 5. Terraform state
- The state file contains sensitive data: **it is not committed to Git**.
- Preferred option: remote state in S3 inside the lab, if possible.
- Alternative: local state with a backup outside the repository.
- Recorded in ADR-0006.

## 6. Workflow
1. Renew the lab credentials.
2. `terraform fmt` and `terraform validate`.
3. `terraform plan` and review it with another person.
4. `terraform apply` only by an authorized person.
5. When finished, `terraform destroy` anything ephemeral and check spending.
