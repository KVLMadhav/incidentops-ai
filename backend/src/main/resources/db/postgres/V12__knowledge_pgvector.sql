-- PostgreSQL only (needs the pgvector extension, see docker/postgres/Dockerfile). Not applied in H2 tests.
-- The vector size 64 must equal app.knowledge.embedding-dimension.
CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE knowledge_chunks ADD COLUMN embedding vector(64);
ALTER TABLE knowledge_chunks ADD COLUMN search_vector tsvector
  GENERATED ALWAYS AS (to_tsvector('english', coalesce(heading, '') || ' ' || content)) STORED;

CREATE INDEX ix_chunks_search ON knowledge_chunks USING GIN (search_vector);
CREATE INDEX ix_chunks_embedding ON knowledge_chunks USING hnsw (embedding vector_cosine_ops);

-- At most one ACTIVE version per title inside a team, so reingestion can never leave two active copies.
CREATE UNIQUE INDEX uk_knowledge_active_title ON knowledge_documents(team_id, title) WHERE status = 'ACTIVE';
