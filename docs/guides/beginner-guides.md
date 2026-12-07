# Beginner guides (short, tied to this project)

**Spring Boot.** A Java framework that wires classes together. `IncidentOpsApplication` starts it; `@RestController` classes such as `IncidentController` answer HTTP; `@Service` classes hold rules; `@Scheduled` methods run on a timer (`SlaService`).

**JPA / Hibernate.** Maps Java classes (`Incident`) to tables (`incidents`). `@Version` adds a counter so two people editing the same row cannot both win: the loser gets `STALE_VERSION` (HTTP 409).

**PostgreSQL and Flyway.** The database. Files in `db/migration` (V1, V2, ...) create tables in order and are never edited after release; Flyway records which ran.

**JWT.** A signed token proving who you are. The API checks signature, expiry, issuer and audience. Access tokens are short; a refresh token gets a new one (and is rotated, so reuse of an old one revokes the session).

**Redis.** A fast in-memory store used only as a cache (`ReliabilityCache`). If it is down the API reads PostgreSQL instead; nothing is lost.

**Kafka.** A log of events. Delivery is at least once, so the same event may arrive twice; `processed_events` makes the second copy harmless. Failed messages go to the `.DLT` topic.

**Transactions.** "All or nothing". An incident change, its audit row and its outbox row commit together or not at all. That is why the outbox exists: it avoids saving to the database but losing the Kafka message.

**Testing.** `*Test` classes are fast tests; `*IT` classes use real PostgreSQL/Kafka/Redis through Testcontainers (need Docker). Frontend: `node --test` for the API layer, Vitest for screens.

**Docker.** Packages each service so it runs the same everywhere. `compose.yaml` starts the stack; named volumes keep data when you run `docker compose down`.

**Full-text search, pgvector, RAG.** Implemented as an optional layer: full-text search is PostgreSQL keyword matching (`search_vector`, `websearch_to_tsquery`); pgvector stores number-lists (`embedding vector(64)`) so close meaning can be found; RAG means fetch authorized passages first, then let a model answer using only them. Read [knowledge-and-ai.md](../knowledge-and-ai.md); the embedding used by default is a local hashing function, not a learned model.
