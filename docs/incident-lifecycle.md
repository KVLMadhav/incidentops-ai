# Alerts and incident lifecycle

Milestone **2** adds alerts, incidents, assignment history, notes, timeline entries and audit evidence. An alert is the original monitoring signal; an incident coordinates the response and may link several alerts.

`incident/IncidentService.java` handles incident operations and team scope. `incident/IncidentLifecycleService.java` owns the transition rules. `incident/Incident.java` carries the optimistic-lock version. Incident creation saves its initial history, audit entry, alert links and outbox intent together, so required writes commit or roll back as one transaction.

The ordinary flow is OPEN → ACKNOWLEDGED → INVESTIGATING → MITIGATED → RESOLVED → CLOSED. A resolved incident may move to REOPENED and then INVESTIGATING. Invalid transitions are rejected. Stale writes return HTTP 409 instead of replacing newer responder work.

From `backend`, with JDK 21:

```powershell
./mvnw.cmd -B '-Dtest=IncidentLifecycleIntegrationTest' test
```

With Docker available, run the PostgreSQL counterpart:

```powershell
./mvnw.cmd -B -Ppostgres-it '-Dtest=IncidentLifecycleIntegrationTest' '-Dit.test=PostgresIncidentIT' verify
```

For a running local stack, use `./scripts/smoke-incidents.ps1` from the repository root. Coverage includes lifecycle transitions, version conflicts, assignment and notes, transaction rollback, incident-number concurrency and team/role restrictions.
