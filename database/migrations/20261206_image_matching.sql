BEGIN;

ALTER TABLE items
    ADD COLUMN IF NOT EXISTS image_match_embedding BYTEA,
    ADD COLUMN IF NOT EXISTS image_match_due_at TIMESTAMPTZ DEFAULT now();

ALTER TABLE matches ADD COLUMN IF NOT EXISTS image_notified_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_items_image_match_work ON items (image_match_due_at, id)
    WHERE deleted_at IS NULL AND image_url IS NOT NULL
      AND status IN ('pending', 'matched') AND image_match_due_at IS NOT NULL;

COMMIT;
