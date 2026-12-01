-- 2026-12-01 完整功能:学生卡专区、AI 识图、擦亮、过期清理、聊天
-- 可重复执行

BEGIN;

ALTER TABLE users ADD COLUMN IF NOT EXISTS student_card_no VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS student_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE items ADD COLUMN IF NOT EXISTS zone VARCHAR(16) NOT NULL DEFAULT 'general';
ALTER TABLE items ADD COLUMN IF NOT EXISTS ai_keywords TEXT;
ALTER TABLE items ADD COLUMN IF NOT EXISTS ai_status VARCHAR(16) NOT NULL DEFAULT 'none';
ALTER TABLE items ADD COLUMN IF NOT EXISTS bump_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE items ADD COLUMN IF NOT EXISTS last_bumped_at TIMESTAMPTZ;
ALTER TABLE items ADD COLUMN IF NOT EXISTS expire_at TIMESTAMPTZ NOT NULL DEFAULT now() + INTERVAL '30 days';

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_items_zone') THEN
        ALTER TABLE items ADD CONSTRAINT ck_items_zone CHECK (zone IN ('general', 'student_card'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_items_ai_status') THEN
        ALTER TABLE items ADD CONSTRAINT ck_items_ai_status
            CHECK (ai_status IN ('none', 'pending', 'done', 'fallback', 'failed'));
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS messages (
    id          BIGSERIAL PRIMARY KEY,
    item_id     BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    sender_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    receiver_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content     TEXT NOT NULL,
    is_read     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_message_not_self CHECK (sender_id <> receiver_id)
);

CREATE INDEX IF NOT EXISTS idx_items_zone ON items (zone, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_items_expire ON items (expire_at) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_items_bump ON items (last_bumped_at DESC NULLS LAST);
CREATE INDEX IF NOT EXISTS idx_messages_item ON messages (item_id, created_at);
CREATE INDEX IF NOT EXISTS idx_messages_receiver_unread ON messages (receiver_id, is_read);

COMMIT;
