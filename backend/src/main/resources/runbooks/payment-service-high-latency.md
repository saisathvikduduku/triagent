# Runbook: payment-service high latency

**Owner:** Payments Platform team (#payments-oncall)
**Severity:** SEV2 if p99 latency > 2s for 5 minutes; SEV1 if checkout error rate > 5%

## Symptoms
- Alert `PaymentServiceP99LatencyHigh` fires
- Checkout pages time out; customers see "Payment processing, please wait"
- Grafana dashboard "Payments Overview" shows p99 above 2000 ms

## Diagnosis
1. Check pod health:
   `kubectl get pods -n payments -l app=payment-service`
2. Check the database connection pool. If `hikaricp_connections_pending` > 10, the pool is exhausted:
   `kubectl logs -n payments deploy/payment-service | grep -i "Connection is not available"`
3. Check the downstream card gateway status page and the `gateway_call_duration_seconds` metric.
4. Check recent deploys:
   `kubectl rollout history deploy/payment-service -n payments`

## Remediation
1. If a deploy happened in the last 30 minutes, roll back:
   `kubectl rollout undo deploy/payment-service -n payments`
2. If the DB pool is exhausted, scale out to spread connections:
   `kubectl scale deploy/payment-service -n payments --replicas=6`
3. If the card gateway is slow, enable the fallback processor via feature flag `payments.fallback-gateway=true`.
4. Confirm p99 drops below 1000 ms within 10 minutes.

## Escalation
If not resolved in 20 minutes, page the Payments Platform secondary on-call and the Database team.
