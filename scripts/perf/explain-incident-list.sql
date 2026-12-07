-- Index experiment for the incident list. Run against a disposable database that already has the Flyway schema:
--   psql "$DATABASE_URL" -v team=<team uuid> -f scripts/perf/explain-incident-list.sql | tee docs/performance/raw/explain.txt
-- Fixture data is NOT included: load a realistic number of incidents first (for example through loadtest/alerts.js and
-- incident creation, or your own INSERT ... SELECT generate_series script) and record the row count printed below.
-- The script records the plan WITH index ix_incident_team_filter (V4), then drops it inside a transaction, records
-- again, and rolls back so the index is restored.
\set ON_ERROR_STOP on
\echo === row count before
SELECT count(*) FROM incidents WHERE team_id = :'team';
\echo === with index
EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM incidents WHERE team_id = :'team' AND status = 'OPEN' AND severity = 'SEV1' ORDER BY created_at DESC, id LIMIT 20;
BEGIN;
DROP INDEX ix_incident_team_filter;
\echo === without index (inside a transaction that is rolled back)
EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM incidents WHERE team_id = :'team' AND status = 'OPEN' AND severity = 'SEV1' ORDER BY created_at DESC, id LIMIT 20;
ROLLBACK;
