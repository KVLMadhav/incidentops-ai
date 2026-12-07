# Final verification report

Date: 2026-12-07. Environment of this verification: Linux sandbox, Node 22, Java 21 JDK; **Maven Central blocked (403), no Docker daemon, no PostgreSQL/Kafka/Redis, no k6, no browser**.
Status words: **PASS** = command run here and output observed. **FAIL** = run and failed. **NOT TESTED** = not run here; no claim is made.

## Ready for a local portfolio demo?
**Not yet proven.** The code, tests and Compose file exist, and older reports in `docs/history` describe earlier backend verification, but *this* verification could not compile the backend or start the stack.
Before demoing, on a machine with Docker and Maven access run gates B1 to D2 below, in order, and fix what they find. The frontend is verified (PASS) against mocked APIs only.

## Gate table
| # | Gate | Command | Expected | Observed | Status | Evidence / limitation |
|---|---|---|---|---|---|---|
| F1 | Frontend clean install | `cd frontend && npm ci --no-audit --no-fund` | exit 0 | installed (initial baseline run) | PASS | uses `package-lock.json` |
| F2 | API-layer tests | `npm run test:api` | all pass | 7 passed, 0 failed | PASS | refresh single-flight, retry, sign-out |
| F3 | UI tests | `npm run test:ui` | all pass | 15 passed, 0 failed | PASS | `fetch` is mocked; proves UI logic, not the server |
| F4 | Production build | `npm run build` | exit 0 | built, 288.6 kB JS (90.3 kB gzip) | PASS | |
| C1 | Compose valid | `sh scripts/check-compose.sh` | valid with throwaway env, rejects blank secrets | both "OK" | PASS | static check; nothing started |
| C2 | No committed secrets | `sh scripts/check-no-secrets.sh` | OK | "OK: no committed credentials found" | PASS | pattern check, not a full audit |
| C3 | CI file parses | `python3 -c "import yaml; yaml.safe_load(open('.github/workflows/ci.yml'))"` | parses | parsed | PASS | workflow never run on GitHub: NOT TESTED |
| C4 | k6 scripts parse | `node --check --input-type=module < loadtest/*.js` | exit 0 | 5 files ok | PASS | syntax only; k6 not run |
| B1 | Backend compile + unit tests | `cd backend && sh ./mvnw -B package` | build success | wrapper could not download Maven; `mvn` could not resolve dependencies (403) | **NOT TESTED** | environment limit, not a code verdict |
| B2 | Backend integration tests | `sh ./mvnw -B -Ppostgres-it verify` | pass | not run | **NOT TESTED** | needs Docker |
| B3 | Flyway on empty PostgreSQL | covered by B2 | V1 to V10 apply | not run | **NOT TESTED** | |
| D1 | Images build / stack healthy | `./scripts/start.ps1` | all healthchecks pass | not run | **NOT TESTED** | no Docker daemon |
| D2 | Smoke scripts | `./scripts/smoke-auth-catalog.ps1`, `./scripts/smoke-incidents.ps1` | pass | not run | **NOT TESTED** | PowerShell + stack needed |
| E1 | End-to-end incident flow (below) | manual / smoke scripts | see list | not run | **NOT TESTED** | |
| P1 | Load tests, EXPLAIN, Redis experiment | see `docs/performance/results.md` | numbers | none taken | **NOT TESTED** | |
| A1 | Live AI provider | n/a | n/a | no AI feature in repo | **NOT_FOUND** | |

Test counts are per command; skipped or unexecuted tests are not added to any total. Total executed in this verification: 7 + 15 = 22 frontend tests. Backend executed: **0**.
The backend source contains 14 test classes (`*Test` and `*IT`) which were counted by reading the files, not by running them.

## Feature classification
| Feature | Status | Basis |
|---|---|---|
| Login, refresh rotation, logout, registration as viewer | IMPLEMENTED_NOT_FULLY_VERIFIED | code and ITs exist; backend not run here. Frontend side IMPLEMENTED_AND_VERIFIED against mocks |
| Team roles and cross-team isolation | IMPLEMENTED_NOT_FULLY_VERIFIED | `CatalogSecurityIntegrationTest`, lifecycle ITs exist; not run here |
| Service catalog | IMPLEMENTED_NOT_FULLY_VERIFIED | same |
| Alerts, deduplication, retry conflicts | IMPLEMENTED_NOT_FULLY_VERIFIED | tests exist; not run here |
| Incident lifecycle, assignment, notes, optimistic locking, audit | IMPLEMENTED_NOT_FULLY_VERIFIED | tests exist; UI conflict path verified with mocks |
| Outbox, Kafka, idempotent consumer, DLT | IMPLEMENTED_NOT_FULLY_VERIFIED | `KafkaDeliveryIT`, `InfrastructureIT`; not run here |
| Redis cache with database fallback | IMPLEMENTED_NOT_FULLY_VERIFIED | `InfrastructureIT`; not run here |
| SLA policies, deadlines, breach scheduler | IMPLEMENTED_NOT_FULLY_VERIFIED | `SlaOperationsIntegrationTest`, `PostgresSlaIT`; not run here |
| In-app notifications with retry | IMPLEMENTED_NOT_FULLY_VERIFIED | same; no email/Slack by design |
| Prometheus/Grafana | IMPLEMENTED_NOT_FULLY_VERIFIED | config exists; never started here |
| React routes, protected routes, role-aware UI | IMPLEMENTED_AND_VERIFIED (mocked) | 15 UI tests |
| Docker/Compose, CI | IMPLEMENTED_NOT_FULLY_VERIFIED | static checks pass; never run |
| k6 scripts, SQL/Redis experiments | PARTIAL | written, parse-checked, never executed; no results |
| Team-wide audit list API and screen | NOT_FOUND | per-incident audit only |
| Knowledge base, keyword/semantic/hybrid search, pgvector | NOT_FOUND | no code, no migration |
| AI investigation, fake/live provider, prompt-injection defence | NOT_FOUND | no code |
| Screenshots | NOT_FOUND | none captured |

## Critical gaps and risks
- **Backend unverified in this pass** (compile, tests, migrations). Highest priority.
- **the knowledge and AI stage (knowledge/AI) is not in the repository.** Its UI shows an honest "Not available" screen. Requirements for retrieval authorization, prompt-injection tests and AI failure tests cannot be met.
- No JUnit tests were added for retrieval or AI because there is nothing to test.
- UI tests mock the network; field-name drift between UI and API would not be caught by them.
- Session lives in memory: reload logs the user out (a deliberate security trade-off).
- Users page visibility depends on the global role returned by `/users/me`; the server is authoritative (403 shown as "Not allowed").
- Only in-app notifications; no external delivery.

## Scenario checklist (expected behaviour; none re-run here)
| Scenario | Where it is covered | Status |
|---|---|---|
| Stale incident update → 409, UI reloads | `#completeLifecycleInvalidTransitionAndStaleVersion`; UI test | backend NOT TESTED here; UI PASS (mock) |
| Duplicate alert REST retry | `#exactAlertRetriesAreEquivalent...` | NOT TESTED here |
| Kafka redelivery | `KafkaDeliveryIT` | NOT TESTED here |
| Outbox recovery | `#kafkaOutageRetainsOutbox...` | NOT TESTED here |
| Redis outage | `InfrastructureIT#stoppedRedis...` | NOT TESTED here |
| Scheduler concurrency | `#twoSchedulerInstances...` | NOT TESTED here |
| Notification failure/retry | `#oneFailureRetries...` | NOT TESTED here |
| Expired/revoked token, role bypass | `AuthIntegrationTest`, `RefreshIntegrationTest` | NOT TESTED here |
| Invalid transition | lifecycle IT | NOT TESTED here |
| Malformed model output, provider timeout, empty retrieval | none | NOT_FOUND |
