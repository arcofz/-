BEGIN;

ALTER TABLE items
    ADD COLUMN IF NOT EXISTS image_match_due_at TIMESTAMPTZ DEFAULT now(),
    ADD COLUMN IF NOT EXISTS image_match_model TEXT;

ALTER TABLE matches ADD COLUMN IF NOT EXISTS image_notified_at TIMESTAMPTZ;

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
CREATE INDEX IF NOT EXISTS idx_items_image_match_work ON items (image_match_due_at, id)
    WHERE deleted_at IS NULL AND image_url IS NOT NULL
      AND status IN ('pending', 'matched') AND image_match_due_at IS NOT NULL;

UPDATE items SET ai_status = 'pending', image_match_due_at = now()
WHERE deleted_at IS NULL AND status IN ('pending', 'matched') AND expire_at > now()
  AND NULLIF(BTRIM(image_url), '') IS NOT NULL AND image_match_model IS NULL;

COMMIT;
