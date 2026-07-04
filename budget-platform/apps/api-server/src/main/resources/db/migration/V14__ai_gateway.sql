-- Phase 18: AI Gateway.
-- Persists multi-turn conversations and their messages so the assistant has memory
-- across requests. The gateway layer (provider abstraction, prompt manager, conversation
-- manager) sits on top of these tables; Phase 19 wires RAG + finance context into it.

CREATE TABLE IF NOT EXISTS ai_conversations
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id),
    title      VARCHAR(200) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ai_conversations_user ON ai_conversations (user_id);

CREATE TABLE IF NOT EXISTS ai_messages
(
    id              BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT      NOT NULL REFERENCES ai_conversations (id),
    -- USER, ASSISTANT, or SYSTEM.
    role            VARCHAR(20) NOT NULL,
    content         TEXT        NOT NULL,
    -- Which provider/model produced an assistant message (null for user messages).
    model           VARCHAR(80),
    created_at      TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ai_messages_conversation ON ai_messages (conversation_id);
