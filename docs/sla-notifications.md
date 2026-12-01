# SLA, escalation and notification operations

Milestone **4** adds versioned service targets, immutable incident deadline snapshots, breach processing and inspectable in-app notification attempts. SEV1 is most urgent.

| Severity | Acknowledge within | Resolve within |
|---|---|---|
| SEV1 | 5 minutes | 1 hour |
| SEV2 | 15 minutes | 4 hours |
| SEV3 | 1 hour | 12 hours |
| SEV4 | 4 hours | 48 hours |

Deadlines use incident creation time plus the snapshotted duration. An injected Clock makes tests deterministic. Reopening preserves the lifetime SLA instance and first completion timestamps. Policy edits affect new incidents; historical deadlines and breach evidence remain intact.

Study `incident/SLAPolicyService.java`, `incident/SlaService.java`, `events/NotificationDeliveryWorker.java`, and `incident/OperationalEvidence.java`. Policy defaults are created under a database lock. Delivery has bounded attempts and durable state. Timeline/audit correlation connects incidents, breaches and notification attempts. Delivery is local in-app; no external address or workspace is contacted.

From the repository root, with JDK 21:

```powershell
./scripts/verify-sla.ps1 -Check Clock
```

With Docker, use `-Check Postgres`, `-Check Kafka`, or `-Check All`. A controlled-clock test alone does not prove PostgreSQL locking, Kafka or Redis behavior.

The [combined code guide](reliability-and-sla.md#sla-and-notification-operations) maps policies, health, metrics, APIs and frontend views. The optional dashboard is `ops/grafana/dashboards/sla-notifications.json`; its persistent UID is preserved for existing references.
