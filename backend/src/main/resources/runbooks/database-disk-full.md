# Runbook: PostgreSQL disk usage critical

**Owner:** Database Reliability team (#dbre-oncall)
**Severity:** SEV2 at 85% disk; SEV1 at 95% disk (writes will fail at 100%)

## Symptoms
- Alert `PostgresDiskUsageHigh` fires for RDS instance `orders-db-prod`
- Applications log `could not extend file` or `No space left on device`

## Diagnosis
1. Check free storage in CloudWatch: metric `FreeStorageSpace` for `orders-db-prod`.
2. Find the largest tables:
   `SELECT relname, pg_size_pretty(pg_total_relation_size(relid)) FROM pg_catalog.pg_statio_user_tables ORDER BY pg_total_relation_size(relid) DESC LIMIT 10;`
3. Check for bloat from long-running transactions blocking autovacuum:
   `SELECT pid, now() - xact_start AS duration, query FROM pg_stat_activity WHERE state <> 'idle' ORDER BY duration DESC LIMIT 5;`
4. Check whether WAL / replication slots are retaining data:
   `SELECT slot_name, active FROM pg_replication_slots;`

## Remediation
1. If an inactive replication slot is retaining WAL, drop it (confirm with the owning team first):
   `SELECT pg_drop_replication_slot('slot_name');`
2. Terminate transactions running longer than 1 hour that block vacuum:
   `SELECT pg_terminate_backend(pid);`
3. Increase allocated storage (RDS storage autoscaling max is 2 TB):
   `aws rds modify-db-instance --db-instance-identifier orders-db-prod --allocated-storage <new-size> --apply-immediately`
4. Never delete data files manually on the host.

## Escalation
At 95% or above, page the DBRE secondary and notify #incident-command immediately.
