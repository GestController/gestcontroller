# EKS QA Access (SCRUM-35)

**Status:** Verified on EKS QA on 2026-12-30. The cluster was destroyed afterwards to save lab credits.

## 1. Access URL

```
http://<load-balancer-hostname>
```

AWS assigns the hostname when the `traefik` Service is created. It changes every time the cluster or that Service is recreated, so read it after each deployment:

```bash
kubectl -n gestcontroller-qa get ingress gestcontroller -o jsonpath='{.status.loadBalancer.ingress[0].hostname}'
```

A new hostname can take 2-3 minutes to resolve in DNS.

| Item | Value |
|---|---|
| Cluster | `gestcontroller-qa` (us-east-1), created from `infra/terraform/envs/qa` |
| Namespace | `gestcontroller-qa` |
| Manifests | `k8s/qa/` |
| Ingress controller | Traefik behind one AWS load balancer (`k8s/qa/ingress-controller.yaml`) |
| Routing rules | `k8s/qa/ingress.yaml` |

## 2. Paths

Paths are forwarded to the services unchanged.

| Path prefix | Service | Endpoints |
|---|---|---|
| `/api/identities` | identity-service | `GET /api/identities/health` |
| `/api/policies` | access-policy-service | `GET /api/policies/health`, `POST /api/policies/evaluate` |
| `/api/access` | access-control-service | `GET /api/access/health`, `POST /api/access/decisions` |
| `/api/events` | access-event-service | `GET /api/events/health`, `GET /api/events/recent`, `POST /api/events/decisions` |

Any other path, including `/actuator/*`, returns 404. Actuator is only used by the pod probes: a pod becomes ready when `/actuator/health` is UP, which includes its database connection.

Example health check:

```bash
curl http://<load-balancer-hostname>/api/policies/health
# {"service":"access-policy-service","status":"UP"}
```

### Verified deployment

URL used during verification (no longer active, the cluster was destroyed):

```
http://a97fa7e4a7ceb48cba75f782bea39f97-530535670.us-east-1.elb.amazonaws.com
```

| Check | Result |
|---|---|
| Cluster | EKS 1.37, one `t3.medium` node |
| Pods | 4 services and Traefik `Running`, 1/1 ready, 0 restarts |
| Startup time | 62-72 seconds per service |
| `GET /api/identities/health` | 200, `UP` |
| `GET /api/policies/health` | 200, `UP` |
| `GET /api/access/health` | 200, `UP` |
| `GET /api/events/health` | 200, `UP` |
| `GET /api/events/recent` | 200 (reads from RDS) |
| `POST /api/policies/evaluate` | 200 (reads from RDS) |

## 3. Applying the manifests

Replace `PLACEHOLDER_ECR_REGISTRY` with `<account-id>.dkr.ecr.us-east-1.amazonaws.com` at apply time, because the account depends on the lab. Create the namespace and the database secrets first.

```bash
kubectl apply -f k8s/qa/namespace.yaml
kubectl apply -f k8s/secrets/db-secret.qa.yaml
for f in k8s/qa/*.yaml; do sed "s/PLACEHOLDER_ECR_REGISTRY/$ECR_REGISTRY/g" "$f" | kubectl apply -f -; done
```

## 4. Limitations

- The QA API has no authentication and uses plain HTTP. The services have no identity provider configured, so `SPRING_AUTOCONFIGURE_EXCLUDE` disables the default Spring Security setup in the QA manifests only. Do not store real data and remove this setting once authentication exists.
- `access-control-service` writes its events to the log (`ACCESS_EVENT_BROKER=log`), so decisions do not reach `access-event-service` automatically.

## 5. Cost control

The EKS control plane (about $0.10/hour) and the load balancer keep billing after the Academy session ends and after `shutdown.yml` scales the nodes to 0. To stop all charges:

```bash
kubectl -n gestcontroller-qa delete service traefik
terraform -chdir=infra/terraform/envs/qa destroy
```
