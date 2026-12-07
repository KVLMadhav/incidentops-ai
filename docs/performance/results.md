# Performance results

**Status: no measurements have been taken.** Every number is PENDING until the commands below are run on a stated machine.
Do not copy numbers from elsewhere into this file. The k6 thresholds in `loadtest/common.js` are targets, not results.

## How to record a run
1. Start the stack (`./scripts/start.ps1`) on a disposable local database.
2. Note the environment: CPU model and cores, RAM, OS, Docker memory limit, data volume (rows in `incidents`), date.
3. Run each script (see [loadtest/README.md](../../loadtest/README.md)); k6 writes raw JSON under `docs/performance/raw/`.
4. Copy p50 (`med`), p95, p99 (`--summary-trend-stats "p(50),p(95),p(99)"`), `http_reqs` rate and `http_req_failed` rate into the table.

| Scenario | Script | Environment | Data volume | p50 | p95 | p99 | Throughput | Error rate | Status |
|---|---|---|---|---|---|---|---|---|---|
| Login | `loadtest/login.js` | - | - | - | - | - | - | - | NOT TESTED |
| Incident list + detail | `loadtest/incidents.js` | - | - | - | - | - | - | - | NOT TESTED |
| Alert submission | `loadtest/alerts.js` | - | - | - | - | - | - | - | NOT TESTED |
| Dashboard summary | `loadtest/dashboard.js` | - | - | - | - | - | - | - | NOT TESTED |

Note: `--summary-trend-stats` is needed to get p99; k6 prints p90 and p95 by default.

## Experiments
| Experiment | Command | What it shows | Status |
|---|---|---|---|
| Incident list index | `psql "$DATABASE_URL" -v team=<uuid> -f scripts/perf/explain-incident-list.sql` | query plan and time with and without `ix_incident_team_filter` | NOT TESTED (no PostgreSQL here; fixture loader not included) |
| Redis cache | `sh scripts/perf/redis-cache-experiment.sh` | dashboard latency with Redis up versus stopped (database fallback) | NOT TESTED (no stack here) |

## Reading the numbers later
- A percentile is a boundary: p95 = 800 ms means 95 % of requests finished in 800 ms or less and 5 % were slower.
- Throughput is requests per second completed. Error rate is the share of failed requests.
- Results from a laptop with all services in Docker say little about production. Always quote the environment.
