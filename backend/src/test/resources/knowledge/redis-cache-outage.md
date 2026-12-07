# Redis cache outage

## Symptoms
Dashboard summary and incident detail are slower. Cache error counters rise but reads still succeed.

## Diagnosis
Ping the Redis host and check memory and eviction metrics. The application falls back to PostgreSQL when the cache is unavailable.

## Mitigation
Restore Redis, then confirm the cache hit ratio recovers. No data repair is needed because PostgreSQL holds the truth.
