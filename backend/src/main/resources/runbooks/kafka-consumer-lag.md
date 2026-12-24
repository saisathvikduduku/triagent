# Runbook: Kafka consumer lag on order-events

**Owner:** Order Platform team (#orders-oncall)
**Severity:** SEV3 if lag > 10,000 messages; SEV2 if lag > 100,000 or growing for 15 minutes

## Symptoms
- Alert `OrderEventsConsumerLagHigh` fires
- Order status updates are delayed; customers see orders stuck in "Processing"

## Diagnosis
1. Check consumer group lag:
   `kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group order-processor`
2. Check whether consumers are running:
   `kubectl get pods -n orders -l app=order-processor`
3. Look for poison messages (the same offset retried repeatedly):
   `kubectl logs -n orders deploy/order-processor | grep -i "DeserializationException"`
4. Check whether a partition is stuck (lag growing on one partition only).

## Remediation
1. If consumers are healthy but slow, scale up (max = number of partitions, currently 12):
   `kubectl scale deploy/order-processor -n orders --replicas=12`
2. If a poison message is blocking, it is sent to the dead-letter topic `order-events.DLT` after 3 retries.
   Confirm the DLT handler is enabled: `ORDER_DLT_ENABLED=true`.
3. If consumers are crash-looping, roll back the last deploy:
   `kubectl rollout undo deploy/order-processor -n orders`
4. Confirm lag decreases steadily over the next 10 minutes.

## Escalation
Page the Data Streaming team if the brokers themselves show under-replicated partitions.
