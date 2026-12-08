# Knowledge retrieval and AI investigation

This stage builds on the earlier ones: it reuses team membership and roles ([security and catalog](foundation-security-and-catalog.md)),
reads incident facts, notes, history and SLA targets ([incident lifecycle](incident-lifecycle.md), [SLA](sla-notifications.md)),
and adds its own metrics next to the existing ones ([reliability](reliability-and-sla.md)). Verification status is in the
[final verification report](final-verification-report.md); integration tests against PostgreSQL with pgvector passed in CI on 2026-12-08; no live AI provider has been called.

## What exists
| Piece | Where |
|---|---|
| Tables `knowledge_documents`, `knowledge_chunks`, `runbooks`, `ai_investigations`, `ai_investigation_sources` | `db/migration/V11__knowledge_and_investigations.sql` |
| `embedding vector(64)`, `search_vector tsvector`, GIN and HNSW indexes, one-active-title index | `db/postgres/V12__knowledge_pgvector.sql` (PostgreSQL + pgvector only) |
| Chunking, embedding, ranking, prompt, validation, fake model | `knowledge/` and `ai/` packages (no framework imports, unit tested) |
| Ingestion, search, investigation orchestration | `KnowledgeService`, `AiInvestigationService` |
| HTTP | `KnowledgeController`, `AiController` (all under `/api/v1/teams/{teamId}`, so the existing team security rule applies) |
| pgvector image | `docker/postgres/Dockerfile` (Alpine, so existing data volumes stay compatible) |

## API
| Method and path | Who | Notes |
|---|---|---|
| `POST /knowledge/documents` | ADMIN, INCIDENT_MANAGER | JSON `{title, sourceType, serviceId?, content}`; 201 new version, 200 unchanged |
| `GET /knowledge/documents`, `GET /knowledge/documents/{id}` | any team member | bounded pages, chunk excerpts |
| `GET /knowledge/search?q=&mode=KEYWORD\|SEMANTIC\|HYBRID&serviceId=&limit=` | any team member | q up to 300 characters, limit up to 20 |
| `GET /ai/status` | any team member | enabled flag, provider, whether it is the fake |
| `POST /incidents/{id}/ai-investigation` | ADMIN, INCIDENT_MANAGER, RESPONDER | VIEWER gets 403; AI off gives 503 `AI_DISABLED` |
| `GET /incidents/{id}/ai-investigations` | any team member | VIEWER may read stored results |

The path is team-scoped (`/api/v1/teams/{teamId}/incidents/{id}/ai-investigation`) instead of `/api/v1/incidents/{id}/...` to match every other endpoint in this project.

## Rules
- **Chunking:** split on Markdown headings, then cut long sections at a blank line, line break or space, at most 800 characters per chunk with 100 characters of overlap. Offsets point into the stored text.
- **Embedding:** `local-hashing-v1`, 64 dimensions, deterministic, no network. It hashes words and character trigrams, so related wording scores closer. It is not a learned semantic model; swap the `EmbeddingClient` bean for a real one and change `vector(64)` plus `app.knowledge.embedding-dimension` together. A wrong-sized vector is rejected before storage.
- **Reingestion:** identical content (same text, scope and type) is a no-op. Changed content marks the old document `SUPERSEDED`, its chunks `active=false` (kept so old investigations still show their sources) and creates version n+1. A partial unique index allows only one active document per team and title.
- **Hybrid score:** `0.4 * (ts_rank_cd / best ts_rank_cd) + 0.6 * clamp(cosine similarity, 0, 1)`. Keyword and semantic modes use one part only. Ties break on chunk id.
- **Authorization:** `team_id`, `active`, document status and optional service scope (`service_id IS NULL OR service_id = ?`) are in the WHERE clause of both the keyword query and the vector query, and again when hydrating results. Nothing is fetched broadly and filtered afterwards. For an investigation the scope is the incident's own service.
- **Prompt:** version `investigation-v1`. Notes, alerts and retrieved text are fenced as data, length limited, and stripped of fence markers; the system prompt says they are untrusted and that the model has no tools.
- **Result schema:** `summary, probableCauses[{cause, evidence[]}], confidence (LOW|MEDIUM|HIGH), confidenceExplanation, evidence[], recommendedActions[], similarIncidents[], runbooks[], limitations[], missingEvidence[]`, no other keys. Every cited id must be one of the chunks retrieved for this request; similar incidents must be real incident numbers from the same service.
- **Failures:** every failure keeps the rest of the product working. Stored status `FAILED` with a code: `AI_TIMEOUT` (retried once, only timeouts are retried), `AI_RATE_LIMITED`, `AI_PROVIDER_ERROR`, `AI_NOT_CONFIGURED`, `AI_MALFORMED_OUTPUT`, `AI_CITATION_INVALID`, `RETRIEVAL_FAILED`. No matching knowledge gives `INSUFFICIENT_EVIDENCE` and the model is not called. Prompts, keys and raw replies are never logged.
- **Read-only:** the investigation code writes only `ai_investigations` and `ai_investigation_sources`. Model output is parsed as data and never executed.
- **Metrics (low cardinality):** `incidentops.ai.investigations{outcome}`, `incidentops.ai.latency`, `incidentops.ai.provider.errors{kind}`, `incidentops.ai.validation.failures{kind}`, `incidentops.knowledge.searches{mode,outcome}`, `incidentops.knowledge.results`, `incidentops.knowledge.ingest{outcome}`.

## Configuration
| Variable | Default | Meaning |
|---|---|---|
| `AI_ENABLED` | `false` | master switch for investigations |
| `AI_PROVIDER` | `none` | `none`, `fake` (deterministic, for demos and tests) or `http` (chat-completions style API) |
| `AI_HTTP_BASE_URL`, `AI_HTTP_API_KEY`, `AI_HTTP_MODEL` | empty | only for `http`; keep the key in your private `.env` |
| `AI_TIMEOUT_MS` | `20000` | connect and response timeout for `http` |

## Evaluation (fixtures, not a benchmark)
`backend/src/test/resources/knowledge/` holds five short runbooks and `evaluation.tsv` (six queries with the expected runbook).
`RetrievalEvaluationTest` ranks them in memory with a term-count keyword score plus the same hashing embedding and the same `HybridRanker`.
Observed rank of the expected runbook for all six queries: 1. This exercises chunking and ranking code only; it does **not** exercise PostgreSQL full-text search or pgvector, and six queries say nothing about accuracy in general.

## Try it (after `./scripts/start.ps1`)
1. Put `AI_ENABLED=true` and `AI_PROVIDER=fake` in your private `.env`, then `docker compose up -d api`.
2. Open http://localhost:5173/knowledge, add `backend/src/test/resources/knowledge/db-connection-pool.md` as a runbook, then search "connection timeout pool" in each mode.
3. Create an incident titled "Connection pool exhausted" on any service, open it, follow "AI investigation for this incident", and run it. The page labels the result as fake-provider output.
4. Set `AI_ENABLED=false`, restart the api container, reopen the page: it explains AI is off and every other screen still works.

## Plain words
- **Embedding:** a list of numbers that stands for a text so similar texts get similar lists.
- **pgvector:** a PostgreSQL extension that stores those lists and finds the closest ones.
- **Full-text search:** keyword search with word stemming, built into PostgreSQL (`tsvector`).
- **Hybrid retrieval:** use both and combine the scores with a fixed formula.
- **RAG:** fetch relevant passages first, then give them to a model as the only evidence it may cite.
- **Provenance:** which document version and chunk produced a statement; stored per investigation.
- **Prompt injection:** text inside a document or note that tries to give the model new orders. Here it is fenced as data, the model has no tools, and any citation outside the retrieved set is rejected.
- **Fake provider:** a deterministic stand-in for a model. Passing with it proves our validation and wiring, not that a real provider works.
