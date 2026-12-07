# Database connection pool exhaustion

## Symptoms
Requests time out waiting for a connection. The API logs show "connection is not available" and p95 latency climbs.

## Diagnosis
Check active versus idle connections in the pool metrics. Look for long running transactions and for a recent deploy that raised traffic.

## Mitigation
Restart the affected instances one at a time. Raise the pool size only after confirming the database has spare capacity. Kill idle in transaction sessions.
