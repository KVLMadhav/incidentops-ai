# verification and handover

The full gate table, feature classification and risks are in [docs/final-verification-report.md](../final-verification-report.md). Summary:

- **Run and passed here:** 29 frontend tests (7 API-layer + 22 UI), 37 knowledge/AI core tests (stand-in runner, not Maven), production build, Compose validity (with and without secrets), secret scan, CI YAML parse, k6 syntax check.
- **Not run here (NOT TESTED):** backend compile and all Java tests (Maven Central blocked), Docker stack, browser walkthrough, k6, EXPLAIN, Redis experiment, GitHub Actions.
- **Implemented but never run (Spring, SQL, pgvector, Docker image):** knowledge ingestion and search, AI investigation, their ITs.
- **Not in the repository (NOT_FOUND):** learned embeddings, a live-provider run, team-wide audit list, screenshots.
- **Defects found by tests and fixed:** login redirect lost the query string (deep link to `/ai-investigation?incident=...` landed without the incident); a prompt-injection unit test asserted the wrong string. Backend could not be built, so no backend defects could be found.
- **Local demo readiness:** not yet proven; run the gates B1 to D2 first.

## Demo sequence (to run on your machine; each step is unverified until you do)
1. `./scripts/start.ps1`, open http://localhost:5173, sign in with the bootstrap admin from your private `.env`.
2. Create a team and a service (Swagger at http://localhost:8080/swagger-ui.html or the smoke scripts; the UI has no team/service creation form).
3. Submit an alert, submit the same external alert id again (expect the same alert, not a duplicate).
4. Create an incident from the alert, assign a responder, add a note, then acknowledge → investigate → mitigate → resolve → reopen.
5. Open `/incidents/<id>`: check timeline, audit entries, SLA countdown; open `/notifications` for delivery history.
6. Try a viewer account: no create link, `/incidents/new` shows "Not allowed"; call a mutating API directly with the viewer token and expect 403.
6b. Knowledge and AI: set `AI_ENABLED=true`, `AI_PROVIDER=fake` in `.env`, `docker compose up -d --build`, add a runbook at `/knowledge`, search it, run an investigation from an incident, then set `AI_ENABLED=false` and confirm the page explains it.
7. Optional: `docker compose --profile observability up -d`, open Grafana and Prometheus.
8. Shut down: `docker compose down` (keeps volumes).

## First five files to study
1. `backend/src/main/java/com/incidentops/security/SecurityConfig.java` (who may call what)
2. `backend/src/main/java/com/incidentops/incident/IncidentController.java` (the HTTP surface)
3. `backend/src/main/java/com/incidentops/incident/IncidentLifecycleService.java` (transaction, version check, audit, outbox)
4. `backend/src/main/java/com/incidentops/events/OutboxPublisher.java` then `NotificationListener.java` (reliable events)
5. `frontend/src/api.js` then `frontend/src/App.jsx` (token refresh and the screens)

Runtime path: browser `request()` → JWT filter in `SecurityConfig` → controller → service (one transaction writes incident, audit, outbox) → `OutboxPublisher` → Kafka → `NotificationListener` → notification delivery.

## Explanations (use only what you have verified yourself)
- **30 seconds:** IncidentOps is a team incident tracker: alerts become incidents with enforced roles, an audit trail, SLA deadlines and reliable notifications through an outbox and Kafka.
- **2 minutes:** add: spring boot + PostgreSQL, JWT with refresh rotation, team isolation, optimistic locking (409 on stale edits), idempotent alert intake, outbox → Kafka with duplicate-safe consumer and dead-letter topic, Redis cache with database fallback, React UI with protected routes.
- **10 minutes:** walk the demo sequence above, then the failure cases, then limitations (below). Only claim a behaviour after you have run it.

## Resume bullet and STAR templates (fill placeholders only with measured facts)
- Built a team-scoped incident-response service (Java 21, Spring Boot, PostgreSQL, Kafka, Redis, React) with role-based access, optimistic locking and an audit trail. *Evidence: `docs/incident-lifecycle.md`, ITs.*
- Implemented a transactional outbox with idempotent Kafka consumption and dead-lettering. *Evidence: `OutboxPublisher`, `KafkaDeliveryIT`. Add: [p95 / throughput after you run k6].*
- **STAR** - Situation: [why incident tracking needed reliability]. Task: [what you owned]. Action: [outbox, SLA scheduler, UI conflict handling]. Result: [only measured results from `docs/performance/results.md`, otherwise leave blank].
Do not claim customers, uptime, savings or AI features: none exist in this repository.

## Finish
- **Learn first:** (1) transactions, (2) optimistic locking, (3) the outbox pattern.
- **Most important limitation:** the backend and Docker stack were not executed in this verification pass.
- **Next safe improvement:** run `sh ./mvnw -B -Ppostgres-it verify` on a machine with Docker, fix any failures, and record the real counts in the final report.
