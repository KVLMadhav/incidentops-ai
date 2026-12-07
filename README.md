# IncidentOps AI

Incident response built with Java 21, Spring Boot 3.5.16, PostgreSQL 17, Kafka, Redis and a React/Vite client. The Java backend enforces team permissions; the frontend calls the real APIs.

## Implementation sequence

Numbers follow the implementation prompts and identify publishing commits. Filenames, classes and editable comments use feature names.

| Number | Scope | Start reading |
|---|---|---|
| 1 | Foundation security, login/refresh/logout, team roles and service catalog | [Security and catalog](docs/foundation-security-and-catalog.md) |
| 2 | Alerts, incident lifecycle, assignments, notes, audit and optimistic locking | [Incident lifecycle](docs/incident-lifecycle.md) |
| 3 | Alert retries, transactional outbox, Kafka delivery, consumer receipts and Redis fallback | [Reliable delivery and caching](docs/reliability-and-sla.md#reliable-delivery-and-caching) |
| 4 | Versioned SLA policies, deadlines, breach escalation, notification attempts and observability | [SLA and notifications](docs/sla-notifications.md) |

| 5 | Knowledge ingestion, hybrid retrieval and read-only AI investigation | [Knowledge and AI](docs/knowledge-and-ai.md) |
| 6 | React routes, quality gates, k6 scripts, CI checks | [Deployment and quality gates report](docs/reports/react-deployment-quality-gates.md), [performance (no numbers yet)](docs/performance/results.md) |
| 7 | Verification and handover | [Final verification report](docs/final-verification-report.md), [Verification and handover report](docs/reports/verification-and-handover.md), [architecture diagrams](docs/architecture.md), [beginner guides](docs/guides/beginner-guides.md) |

Four new numbered commits organize the existing application and preserve its earlier published history. They do not reconstruct separate historical source snapshots. See [current publishing verification](docs/publishing-verification.md); older evidence is archived under [docs/history](docs/history).

## Run locally

Start Docker Desktop with Linux containers, then run from the repository root:

```powershell
./scripts/start.ps1
./scripts/smoke-auth-catalog.ps1
./scripts/smoke-incidents.ps1
```

Open [IncidentOps](http://localhost:5173), [health](http://localhost:8080/actuator/health), or [Swagger](http://localhost:8080/swagger-ui.html). The setup script preserves an existing ignored `.env` and generates random secrets for a new installation. Log in with its bootstrap administrator credentials and keep them private.

The app uses ports 8080 and 5173; PostgreSQL uses 55432, Kafka 9094 and Redis 6379. The existing Compose project name and PostgreSQL volume are preserved so upgrades keep the same data. Flyway adds V5, V6, V9 and V10 without rewriting earlier migrations. Numbering gaps belong to features outside this edition. Existing incidents retain historical SLA snapshots; new incidents use current policies.

`docker compose down` stops the stack and preserves data. After bootstrap, disable `BOOTSTRAP_ADMIN_ENABLED`. Changing `.env` does not rotate an existing user's password.

Optional monitoring:

```powershell
docker compose --profile observability up -d
```

Open [Grafana](http://localhost:3000) and [Prometheus](http://localhost:9090). Grafana uses username `admin` and `GRAFANA_ADMIN_PASSWORD`, falling back to the initial bootstrap password. Private management port 9091 is accessible within Compose; `/actuator/prometheus` is denied on the public API port.

## Verify

Set `JAVA_HOME` to JDK 21. From `backend`:

```powershell
./mvnw.cmd -B package
./mvnw.cmd -B -Ppostgres-it verify
```

The second command requires Docker and exercises PostgreSQL, Kafka and Redis. Missing infrastructure fails those checks rather than silently skipping them. Linux/macOS use `sh ./mvnw`.

From the repository root:

```powershell
./scripts/verify-reliability.ps1 -Check All
./scripts/verify-sla.ps1 -Check Clock
./scripts/verify-sla.ps1 -Check All
```

From `frontend`, with Node 22:

```powershell
npm ci --no-audit --no-fund
npm test          # 7 API-layer tests (node --test) then 15 UI tests (Vitest)
npm run build
```

Host backend startup needs `DB_URL=jdbc:postgresql://localhost:55432/incident_ops`, `KAFKA_BOOTSTRAP_SERVERS=localhost:9094` and secrets from `.env`. Maven does not load Compose's environment file automatically.

## Scope and compatibility

The security boundary is a team. ADMIN and INCIDENT_MANAGER manage permitted policies and assignments; RESPONDER works assigned incidents; VIEWER reads only. Delivery is at least once with idempotent database effects. Deadlines use elapsed UTC time and survive policy changes, severity edits, reopening and scheduler downtime.

Only local in-app notifications are implemented; no external email or Slack delivery is enabled. Dashboard analytics, WebSockets and production hardening remain outside this edition. AI investigation is optional, read-only and off by default (`AI_ENABLED=false`); the knowledge search needs PostgreSQL with pgvector, which `docker/postgres/Dockerfile` provides. Migrations V11 (portable) and `db/postgres/V12` (pgvector) are new. Existing schema checksums and persistent resource identifiers are preserved, including historical SQL comments in applied migrations.

## Routes, quality gates and verification

Routes: `/login`, `/dashboard`, `/incidents`, `/incidents/new`, `/incidents/:id`, `/alerts`, `/alerts/new`, `/services`, `/teams`, `/users` (global ADMIN), `/sla-policies`, `/notifications`, `/audit-logs`, `/knowledge`, `/ai-investigation`, `/unauthorized`. `/knowledge` and `/ai-investigation` call the knowledge and investigation APIs; `/audit-logs` says plainly that only per-incident audit exists.

Configuration checks that need no Docker daemon or paid service: `sh scripts/check-compose.sh`, `sh scripts/check-no-secrets.sh`. Load scripts: [loadtest](loadtest/README.md). Status of every check, including what could not be run, is in the [final verification report](docs/final-verification-report.md).
