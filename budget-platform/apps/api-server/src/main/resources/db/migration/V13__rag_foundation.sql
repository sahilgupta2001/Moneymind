-- Phase 17: RAG Foundation.
-- Stores chunked source text per user and a vector embedding per chunk. No LLM is
-- involved at this layer: embeddings are produced by a local, deterministic provider
-- and similarity search runs in-process. Phase 19 wires this into the assistant.

CREATE TABLE IF NOT EXISTS document_chunks
(
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    -- What the chunk was derived from, e.g. 'NOTE', 'TRANSACTION', 'DOCUMENT'.
    source_type VARCHAR(40)  NOT NULL,
    -- Optional caller-supplied id of the source record (kept as text to stay source-agnostic).
    source_id   VARCHAR(100),
    chunk_index INT          NOT NULL,
    content     TEXT         NOT NULL,
    token_count INT          NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_document_chunks_user ON document_chunks (user_id);
CREATE INDEX idx_document_chunks_source ON document_chunks (user_id, source_type, source_id);

CREATE TABLE IF NOT EXISTS chunk_embeddings
(
    id         BIGSERIAL PRIMARY KEY,
    chunk_id   BIGINT      NOT NULL REFERENCES document_chunks (id),
    model      VARCHAR(80) NOT NULL,
    dimension  INT         NOT NULL,
    -- The embedding vector serialised as a comma-separated list of floats. Kept portable
    -- (no pgvector dependency) since search runs in-process over bounded per-user data.
    vector     TEXT        NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_chunk_embedding UNIQUE (chunk_id)
);

CREATE INDEX idx_chunk_embeddings_chunk ON chunk_embeddings (chunk_id);
