-- 寻物雷达 · 数据库初始化
-- PostgreSQL 16

BEGIN;

CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    student_no    VARCHAR(32)  NOT NULL UNIQUE,
    name          VARCHAR(64)  NOT NULL,
    role          VARCHAR(16)  NOT NULL DEFAULT 'student'
                  CHECK (role IN ('student', 'admin')),
    contact       VARCHAR(128),
    password_hash VARCHAR(255) NOT NULL,
    student_card_no   VARCHAR(32),
    student_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS categories (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS locations (
    id         BIGSERIAL PRIMARY KEY,
    building   VARCHAR(64) NOT NULL,
    floor      VARCHAR(16),
    parent_id  BIGINT REFERENCES locations(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS items (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    title       VARCHAR(120) NOT NULL,
    description TEXT,
    type        VARCHAR(8) NOT NULL CHECK (type IN ('lost', 'found')),
    status      VARCHAR(16) NOT NULL DEFAULT 'pending'
                CHECK (status IN ('pending', 'matched', 'claimed', 'completed', 'cancelled')),
    category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL,
    location_id BIGINT REFERENCES locations(id) ON DELETE SET NULL,
    event_time  TIMESTAMPTZ NOT NULL,
    image_url   VARCHAR(512),
    zone        VARCHAR(16) NOT NULL DEFAULT 'general'
                CHECK (zone IN ('general', 'student_card')),
    ai_keywords TEXT,
    ai_status   VARCHAR(16) NOT NULL DEFAULT 'none'
                CHECK (ai_status IN ('none', 'pending', 'done', 'fallback', 'failed')),
    image_match_model TEXT,
    image_match_due_at TIMESTAMPTZ DEFAULT now(),
    bump_count      INTEGER NOT NULL DEFAULT 0,
    last_bumped_at  TIMESTAMPTZ,
    expire_at       TIMESTAMPTZ NOT NULL DEFAULT now() + INTERVAL '30 days',
    deleted_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS matches (
    id            BIGSERIAL PRIMARY KEY,
    lost_item_id  BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    found_item_id BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    score         NUMERIC(5,2) NOT NULL CHECK (score BETWEEN 0 AND 100),
    status        VARCHAR(16) NOT NULL DEFAULT 'pending'
                  CHECK (status IN ('pending', 'confirmed', 'rejected')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    image_notified_at TIMESTAMPTZ,
    CONSTRAINT uq_match_pair UNIQUE (lost_item_id, found_item_id),
    CONSTRAINT ck_match_diff CHECK (lost_item_id <> found_item_id)
);

CREATE TABLE IF NOT EXISTS claims (
    id          BIGSERIAL PRIMARY KEY,
    item_id     BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    claimant_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    evidence    TEXT NOT NULL,
    status      VARCHAR(16) NOT NULL DEFAULT 'pending'
                CHECK (status IN ('pending', 'approved', 'rejected')),
    reason      TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT uq_claim UNIQUE (item_id, claimant_id)
);

CREATE TABLE IF NOT EXISTS handovers (
    id         BIGSERIAL PRIMARY KEY,
    claim_id   BIGINT NOT NULL UNIQUE REFERENCES claims(id) ON DELETE CASCADE,
    hand_time  TIMESTAMPTZ NOT NULL,
    place      VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS notifications (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type       VARCHAR(32) NOT NULL,
    content    TEXT NOT NULL,
    is_read    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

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

CREATE TABLE IF NOT EXISTS image_match_scores (
    lost_item_id BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    found_item_id BIGINT NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    engine TEXT NOT NULL,
    lost_image_url VARCHAR(512) NOT NULL,
    found_image_url VARCHAR(512) NOT NULL,
    similarity DOUBLE PRECISION NOT NULL CHECK (similarity BETWEEN 0 AND 1),
    PRIMARY KEY (lost_item_id, found_item_id, engine)
);

CREATE INDEX IF NOT EXISTS idx_image_match_scores_found ON image_match_scores (found_item_id);

CREATE INDEX IF NOT EXISTS idx_items_status_type ON items (status, type) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_items_category ON items (category_id);
CREATE INDEX IF NOT EXISTS idx_items_location ON items (location_id);
CREATE INDEX IF NOT EXISTS idx_items_zone ON items (zone, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_items_expire ON items (expire_at) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_items_bump ON items (last_bumped_at DESC NULLS LAST);
CREATE INDEX IF NOT EXISTS idx_items_image_match_work ON items (image_match_due_at, id)
    WHERE deleted_at IS NULL AND image_url IS NOT NULL
      AND status IN ('pending', 'matched') AND image_match_due_at IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_matches_lost ON matches (lost_item_id);
CREATE INDEX IF NOT EXISTS idx_matches_found ON matches (found_item_id);
CREATE INDEX IF NOT EXISTS idx_claims_item ON claims (item_id);
-- 保证同一个物品最多只有一条审核通过的认领记录
CREATE UNIQUE INDEX IF NOT EXISTS uq_claims_approved_item
    ON claims (item_id)
    WHERE status = 'approved';
CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON notifications (user_id, is_read);
CREATE INDEX IF NOT EXISTS idx_messages_item ON messages (item_id, created_at);
CREATE INDEX IF NOT EXISTS idx_messages_receiver_unread ON messages (receiver_id, is_read);

COMMIT;
