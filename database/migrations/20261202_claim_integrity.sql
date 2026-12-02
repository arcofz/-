
-- 防止同一物品被多人成功认领
CREATE UNIQUE INDEX IF NOT EXISTS uq_claims_approved_item
    ON claims (item_id)
    WHERE status = 'approved';
