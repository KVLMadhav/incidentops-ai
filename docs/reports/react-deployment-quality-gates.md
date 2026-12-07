# React routes, quality gates, reproducible checks

Date: 2026-12-07. Environment: Linux cloud sandbox, Node 22.23.5, Java 21, **no Docker daemon, no Maven Central access (HTTP 403 from the proxy), no PostgreSQL, Kafka, k6 or browser**.
Anything needing those is marked NOT TESTED. Nothing below is a measured performance number.

## 1. Inventory (what existed, what is missing)

| Screen | Route | Real API used | State |
|---|---|---|---|
| Login | `/login` | `POST /auth/login`, `/auth/register`, `/auth/refresh`, `/auth/logout` | existed |
| Dashboard | `/dashboard` | `GET /teams/{id}/summary` | **added** |
| Incident list | `/incidents` | `GET /teams/{id}/incidents` (page, size, status, severity, serviceId, assigneeUserId, from, to) | existed, now a route |
| Incident details | `/incidents/:id` | incident, timeline, audit, sla endpoints; assignment, transitions, notes, details, link alert | existed, now deep-linkable |
| Create incident | `/incidents/new` | `POST /teams/{id}/incidents` | now its own route |
| Alert list / Submit alert | `/alerts`, `/alerts/new` | `GET/POST /teams/{id}/alerts` | now routes |
| Services | `/services` | `GET /teams/{id}/services` | existed |
| Teams | `/teams` | `GET /teams`, `GET /teams/{id}/members` | **added** |
| Users | `/users` | `GET /users` (global ADMIN only) | **added** |
| SLA policies | `/sla-policies` | `GET/PUT /teams/{id}/sla/policies` | existed |
| Notifications | `/notifications` | `GET /teams/{id}/notifications` and delivery/attempt history | now a page |
| Audit logs | `/audit-logs` | **no team-wide API** (per-incident audit is on the incident page) | explicit "not available" screen |
| Knowledge Base | `/knowledge` | `POST/GET /teams/{id}/knowledge/documents`, `GET .../knowledge/search` | added (see [knowledge-and-ai.md](../knowledge-and-ai.md)) |
| AI Investigation | `/ai-investigation` | `GET /ai/status`, `POST/GET .../incidents/{id}/ai-investigation(s)` | added; shows AI-off, fake-vs-live label, sources, advisory actions |
| Unauthorized / Not found | `/unauthorized`, `*` | none | **added** |

**Continuity note:** the repository originally held only the identity, incident, reliability and SLA stages. The knowledge and AI backend was added afterwards in the same style (team-scoped paths, `JdbcTemplate` services, `ApiException` codes, Flyway V11 and a PostgreSQL-only V12) and is described in [knowledge-and-ai.md](../knowledge-and-ai.md). The only remaining screen without a backend is the team-wide audit list.

## 2. What changed

- `react-router-dom` routing with a protected-route gate: anonymous visitors are redirected to `/login` and return to the page they asked for after signing in. Deep links work (nginx already falls back to `index.html`).
- Menu with keyboard-focusable links, visible focus outline, and a narrow-screen layout (columns stack below 760 px). The Users link is shown only to a global ADMIN; the server is still the authority (`GET /users` returns 403 otherwise and the page shows "Not allowed").
- Friendlier errors: 404 ("not found, or you do not have access"), 5xx (try again, quote the reference), existing 401/403/409 handling kept.
- Authentication layer (`frontend/src/api.js`) was already a single controlled `fetch` wrapper: access token kept in memory only, one shared refresh for simultaneous 401s, one retry, sign-out on refresh failure. Unchanged and covered by its 7 tests. Risk: a page reload loses the session (the user logs in again); this is deliberate, to avoid long-term token storage.
- Create/submit forms moved to `/incidents/new` and `/alerts/new`; viewers get "Not allowed".
- Not changed: assignment, notes and transitions already call the real APIs, send `version`, send a client `commandId`, disable buttons while busy, and reload on `STALE_VERSION`.

## 3. Quality gates

| Gate | Command | Result | Count | Evidence |
|---|---|---|---|---|
| Frontend API-layer tests | `cd frontend && npm run test:api` | PASS | 7 passed, 0 failed | terminal output of this session |
| Frontend UI tests (new) | `cd frontend && npm run test:ui` | PASS | 22 passed, 0 failed | `frontend/src/app.ui.test.jsx` |
| Frontend production build | `cd frontend && npm run build` | PASS | n/a | `dist/` generated, 288.6 kB JS |
| `docker compose config` with throwaway env | `sh scripts/check-compose.sh` | PASS | n/a | prints "OK" twice; also proves compose refuses to start with blank secrets |
| Secret check | `sh scripts/check-no-secrets.sh` | PASS | n/a | prints "OK" |
| k6 scripts parse | `node --check --input-type=module < loadtest/*.js` | PASS (syntax only) | 5 files | k6 itself not installed |
| CI workflow YAML parses | `python3 -c "import yaml; yaml.safe_load(...)"` | PASS | n/a | not run on GitHub yet |
| Backend compile and unit/API tests | `cd backend && sh ./mvnw -B package` | **NOT TESTED** | 0 run | Maven Central blocked (403) here |
| Backend PostgreSQL/Kafka/Redis ITs | `cd backend && sh ./mvnw -B -Ppostgres-it verify` | **NOT TESTED** | 0 run | no Docker daemon |
| `docker compose build` / `up`, health URLs | `./scripts/start.ps1` | **NOT TESTED** | n/a | no Docker daemon |
| Browser walkthrough against real backend | see the demo sequence in verification-and-handover.md | **NOT TESTED** | n/a | no backend, no browser |
| k6 runs, SQL `EXPLAIN`, Redis experiment | see `loadtest/README.md` | **NOT TESTED** | n/a | no k6/PostgreSQL/stack |

The 15 UI tests mock `fetch`; they prove the screens behave correctly **given** the API shapes the code expects, not that the real server returns those shapes. The Spring `*IT` tests are what cover the server side.

### UI test coverage (22)
login redirect and return; wrong-credentials message; unknown address; viewer has no create link or Users link; viewer blocked on `/incidents/new`; admin Users page; non-admin blocked on `/users`; manager sees create link; severity filter reaches the server; empty list; transition sends current `version` and shows the response; **409 STALE_VERSION explains and reloads current data**; missing incident; 500 error message; knowledge list, search and add (manager) versus read-only (viewer); AI investigation run with fake-provider label, sources and advisory actions; AI-off notice; provider-timeout message; viewer cannot run; audit screen honest about having no API.

### Backend test map (existing tests, not re-run here)
| Requested topic | Existing test (file#method) | Gap |
|---|---|---|
| Authentication and roles | `AuthIntegrationTest`, `RefreshIntegrationTest`, `CatalogSecurityIntegrationTest` | none seen |
| Team isolation | `CatalogSecurityIntegrationTest#teamAMemberCannot...`, `IncidentLifecycleIntegrationTest#rolesCrossTeamAndPagination...` | none seen |
| Incident transitions, optimistic conflict | `#completeLifecycleInvalidTransitionAndStaleVersion`, `#concurrentDetailUpdatesWithSameVersion...` | none seen |
| Transaction rollback | `#failedOutboxWriteRollsBackEntireCreation` | none seen |
| Alert deduplication | `#exactAlertRetriesAreEquivalent...`, `#concurrentAlertRetriesCreateOneIdentity` | none seen |
| Outbox recovery, DLQ | `#kafkaOutageRetainsOutbox...`, `#finalExpiredClaimMovesToDeadLetter...`, `KafkaDeliveryIT` | none seen |
| Kafka idempotency | `#failedBusinessEffectRollsBackAlreadyInsertedProcessedMarker`, `KafkaDeliveryIT#...DuplicateDelivery...` | none seen |
| SLA scheduler | `SlaOperationsIntegrationTest#twoSchedulerInstances...`, `PostgresSlaIT` | none seen |
| Notification retry | `SlaOperationsIntegrationTest#oneFailureRetries...` | none seen |
| Redis fallback | `#redisFailureFallsBackAndAuthorization...`, `InfrastructureIT#stoppedRedis...` | none seen |
| Retrieval authorization | `KnowledgeAndAiIT#anotherTeamsKnowledgeIsNeverReturnedOrReadable`, `#knowledgeScopedToAnotherServiceIsNotRetrieved...` | written, never run (needs Docker + pgvector) |
| AI failure behavior | `KnowledgeAndAiIT` (malformed, citation, timeout, rate limit, empty retrieval, injection), `AiDisabledIT` | written, never run |
| Chunking, embedding, ranking, prompt, validator, fake provider | `knowledge/*Test`, `ai/*Test` | **37 executed here** with a JUnit stand-in (see report) |

The framework-free classes and their tests were compiled with plain `javac` and executed here through a small JUnit stand-in (real JUnit was not available). The Spring-dependent code and integration tests could not be compiled here and are NOT TESTED.

## 4. Measurements
None taken. `docs/performance/results.md` lists the commands and leaves every number PENDING.

## 5. Plain-language words
- **Protected route**: a page that sends you to login first. Here: `/dashboard`, `/incidents` and every other route except `/login`.
- **Token refresh**: swapping a short-lived access token for a new one using a longer-lived refresh token, so you are not logged out every 15 minutes.
- **Interceptor**: shared code that every request passes through. Here `request()` in `api.js` plays that role: attach the token, refresh once on 401, retry once.
- **Health check**: a URL or command that says whether a service is ready (`/actuator/health`, `pg_isready`, `redis-cli ping`).
- **Docker Compose**: one file (`compose.yaml`) that starts PostgreSQL, Kafka, Redis, the API and the frontend together.
- **CI**: GitHub Actions runs the checks in `.github/workflows/ci.yml` on every push.
- **Load test**: k6 sends many fake users at the API to see how it copes.
- **Percentile**: p95 = 95 % of requests were at least that fast.

## 6. First run, URLs, demo login, shutdown
```powershell
./scripts/start.ps1                # creates a git-ignored .env with random secrets on first run, then docker compose up
./scripts/smoke-auth-catalog.ps1
./scripts/smoke-incidents.ps1
```
- App http://localhost:5173 · API health http://localhost:8080/actuator/health · Swagger http://localhost:8080/swagger-ui.html
- Demo login: the bootstrap administrator in your private `.env` (`BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`). No shared demo password exists in the repository.
- Optional monitoring: `docker compose --profile observability up -d` → Grafana http://localhost:3000, Prometheus http://localhost:9090.
- Stop and keep data: `docker compose down` (never add `-v`).
