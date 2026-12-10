-- Run after database/schema.sql. This file is only for a fresh showcase database.
-- psql -v ON_ERROR_STOP=1 -v live=0|1 -d xunwu_showcase_... -f demo-data.sql
\set ON_ERROR_STOP on
\encoding UTF8
\if :{?live}
\else
  \set live 0
\endif

BEGIN;

DO $$
BEGIN
    IF current_database() !~ '^xunwu_showcase_[0-9_]+$' OR EXISTS (SELECT 1 FROM items) THEN
        RAISE EXCEPTION 'Load this file only into a fresh xunwu_showcase_* database';
    END IF;
END $$;

-- Repository demo accounts. Student password: 123456. Admin password: admin123456.
INSERT INTO users (student_no, name, role, contact, password_hash, student_verified) VALUES
    ('admin', '管理员', 'admin', NULL, 'pbkdf2$120000$Pd3NGj/LknK1Z1m943ujDw==$4PShCYBwIhqE2eVCETxFukbqIe2yn+DfmNGRshOrpkQ=', TRUE),
    ('2023001', '张三', 'student', '13800001001', 'pbkdf2$120000$5QcUMJQ0m+ANC4XEuTiHBw==$lflO6LfxdqU3ng60dF9Db3++8EEH7Jo8qJorujp38ac=', TRUE),
    ('2023002', '李四', 'student', '13800001002', 'pbkdf2$120000$HBLmYnwmVyqBcT7HZ6LErg==$qSOXiT6xzexUoYgaKm3PJKl5AIGHV9opW3OHUVjhd/0=', FALSE),
    ('2023003', '王五', 'student', '13800001003', 'pbkdf2$120000$4F9YGVfuhdYNedGU1iv01A==$effDRIAEfdufMRukmhu0TijfN+JgdovQHVLDJ1HpaSs=', FALSE);

WITH cases(student_no, title, description, item_type, item_status, category, building, floor, photo, zone, hours_ago) AS (
    VALUES
    ('2023002', '图书馆遗失藏蓝折叠伞', '离开图书馆后发现伞不见了。藏蓝色短柄折叠伞，附此前拍的照片。',
        'lost', 'pending', '雨伞', '图书馆', '1F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f1.jpg', 'general', 3),
    ('2023001', '图书馆拾到藏蓝折叠伞', '图书馆一楼座位旁拾到一把藏蓝折叠伞，请提供手柄上的识别细节。',
        'found', 'pending', '雨伞', '图书馆', '1F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f2.jpg', 'general', 2),
    ('2023003', '图书馆拾到黄色长柄伞', '大厅门口拾到一把黄色长柄伞。',
        'found', 'pending', '雨伞', '图书馆', '1F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f3.jpg', 'general', 4),
    ('2023001', '教学楼拾到无线耳机', '教学楼 A 座一楼捡到，已收到一条认领申请。',
        'found', 'pending', '电子产品', '教学楼A', '1F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f4.jpg', 'general', 6),
    ('2023001', '食堂拾到钥匙串', '食堂一楼拾到一串钥匙，已交还失主。',
        'found', 'completed', '钥匙', '食堂', '1F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f5.jpg', 'general', 20),
    ('2023001', '图书馆二楼拾到学生卡', '演示专用记录，请通过站内消息联系。',
        'found', 'pending', '证件', '图书馆', '2F', '/uploads/aed9e200-a323-47ef-a8a1-e3a79e6981f6.jpg', 'student_card', 8)
)
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_status, image_match_due_at)
SELECT u.id, d.title, d.description, d.item_type, d.item_status, c.id, l.id,
       now() - make_interval(hours => d.hours_ago), d.photo, d.zone,
       CASE WHEN d.photo IS NOT NULL AND d.item_status IN ('pending', 'matched') THEN 'pending' ELSE 'none' END,
       CASE WHEN d.photo IS NOT NULL AND d.item_status IN ('pending', 'matched') THEN now() END
FROM cases d
JOIN users u ON u.student_no = d.student_no
JOIN categories c ON c.name = d.category
JOIN locations l ON l.building = d.building AND l.floor = d.floor;

INSERT INTO claims (item_id, claimant_id, evidence, status, created_at, reviewed_at)
SELECT i.id, u.id, '白色耳机盒底部有一道划痕，盒内侧贴着蓝色圆点。', 'pending', now() - interval '20 minutes', NULL
FROM items i CROSS JOIN users u
WHERE i.title = '教学楼拾到无线耳机' AND u.student_no = '2023003'
UNION ALL
SELECT i.id, u.id, '三把钥匙，钥匙圈上有一枚蓝色挂坠。', 'approved', now() - interval '17 hours', now() - interval '16 hours'
FROM items i CROSS JOIN users u
WHERE i.title = '食堂拾到钥匙串' AND u.student_no = '2023002';

INSERT INTO handovers (claim_id, hand_time, place, created_at)
SELECT c.id, now() - interval '16 hours', '食堂一楼服务台', now() - interval '16 hours'
FROM claims c JOIN items i ON i.id = c.item_id
WHERE i.title = '食堂拾到钥匙串';

INSERT INTO messages (item_id, sender_id, receiver_id, content, created_at)
SELECT i.id, s.id, r.id, '你好，我看到图书馆的招领信息了，方便在一楼服务台核对吗？', now() - interval '10 minutes'
FROM items i CROSS JOIN users s CROSS JOIN users r
WHERE i.title = '图书馆拾到藏蓝折叠伞' AND s.student_no = '2023002' AND r.student_no = '2023001';

\if :live
-- The real background worker writes model scores and sends match notices.
\else
-- Explicitly synthetic scores for the offline walkthrough. Never presented as Qwen results.
INSERT INTO image_match_scores (lost_item_id, found_item_id, engine, lost_image_url, found_image_url, similarity)
SELECT lost.id, found.id, 'Qwen/Qwen3-VL-30B-A3B-Instruct:visual-match-v1', lost.image_url, found.image_url,
       CASE WHEN found.title = '图书馆拾到藏蓝折叠伞' THEN 0.87 ELSE 0.12 END
FROM items lost CROSS JOIN items found
WHERE lost.title = '图书馆遗失藏蓝折叠伞'
  AND found.title IN ('图书馆拾到藏蓝折叠伞', '图书馆拾到黄色长柄伞');

UPDATE items SET ai_status = 'done', image_match_due_at = NULL,
       image_match_model = 'Qwen/Qwen3-VL-30B-A3B-Instruct:visual-match-v1'
WHERE image_url IS NOT NULL AND status IN ('pending', 'matched');
\endif

COMMIT;

\ir demo-posts-extra.sql
