-- Knowledge documents, chunks, runbooks and read-only AI investigations. Portable SQL (also runs on H2 in fast tests).
-- The vector and full-text columns and their indexes are added by db/postgres/V12__knowledge_pgvector.sql.

CREATE TABLE knowledge_documents (
 id VARCHAR(36) PRIMARY KEY,
 team_id VARCHAR(36) NOT NULL REFERENCES teams(id),
 service_id VARCHAR(36) REFERENCES monitored_services(id),
 title VARCHAR(200) NOT NULL,
 source_type VARCHAR(30) NOT NULL CHECK (source_type IN ('RUNBOOK_MARKDOWN','TEXT','INCIDENT_SUMMARY')),
 content_hash VARCHAR(64) NOT NULL,
 version INTEGER NOT NULL CHECK (version >= 1),
 status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','SUPERSEDED')),
 content VARCHAR(200000) NOT NULL,
 chunk_count INTEGER NOT NULL,
 embedding_model VARCHAR(60) NOT NULL,
 created_by VARCHAR(36) NOT NULL REFERENCES users(id),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 CONSTRAINT uk_knowledge_title_version UNIQUE (team_id, title, version)
);
CREATE INDEX ix_knowledge_documents_team ON knowledge_documents(team_id, status, created_at DESC, id);

-- A chunk stays in the table after its document is superseded (active=false) so past investigations keep exact provenance.
CREATE TABLE knowledge_chunks (
 id VARCHAR(36) PRIMARY KEY,
 document_id VARCHAR(36) NOT NULL REFERENCES knowledge_documents(id),
 team_id VARCHAR(36) NOT NULL REFERENCES teams(id),
 service_id VARCHAR(36) REFERENCES monitored_services(id),
 chunk_index INTEGER NOT NULL,
 heading VARCHAR(200) NOT NULL,
 start_offset INTEGER NOT NULL,
 end_offset INTEGER NOT NULL,
 content VARCHAR(8000) NOT NULL,
 active BOOLEAN NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 CONSTRAINT uk_chunk_position UNIQUE (document_id, chunk_index)
);
CREATE INDEX ix_chunks_scope ON knowledge_chunks(team_id, active, service_id);

-- A runbook is a named, team-scoped pointer to the current version of a RUNBOOK_MARKDOWN document.
CREATE TABLE runbooks (
 id VARCHAR(36) PRIMARY KEY,
 team_id VARCHAR(36) NOT NULL REFERENCES teams(id),
 service_id VARCHAR(36) REFERENCES monitored_services(id),
 title VARCHAR(200) NOT NULL,
 current_document_id VARCHAR(36) NOT NULL REFERENCES knowledge_documents(id),
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 CONSTRAINT uk_runbook_title UNIQUE (team_id, title)
);

CREATE TABLE ai_investigations (
 id VARCHAR(36) PRIMARY KEY,
 team_id VARCHAR(36) NOT NULL REFERENCES teams(id),
 incident_id VARCHAR(36) NOT NULL REFERENCES incidents(id),
 requested_by VARCHAR(36) NOT NULL REFERENCES users(id),
 status VARCHAR(30) NOT NULL CHECK (status IN ('COMPLETED','INSUFFICIENT_EVIDENCE','FAILED')),
 provider VARCHAR(30) NOT NULL,
 model VARCHAR(80) NOT NULL,
 fake_provider BOOLEAN NOT NULL,
 prompt_version VARCHAR(40) NOT NULL,
 result_json VARCHAR(20000),
 error_code VARCHAR(40),
 retrieved_count INTEGER NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 completed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_ai_investigations_incident ON ai_investigations(team_id, incident_id, created_at DESC, id);

CREATE TABLE ai_investigation_sources (
 investigation_id VARCHAR(36) NOT NULL REFERENCES ai_investigations(id),
 chunk_id VARCHAR(36) NOT NULL REFERENCES knowledge_chunks(id),
 rank_no INTEGER NOT NULL,
 keyword_score DOUBLE PRECISION NOT NULL,
 vector_score DOUBLE PRECISION NOT NULL,
 hybrid_score DOUBLE PRECISION NOT NULL,
 document_version INTEGER NOT NULL,
 PRIMARY KEY (investigation_id, chunk_id)
);
