-- 演示数据: 4 个账号 + 7 条图文一致的物品 + 1 条聊天
-- 依赖 database/seed.sql 的分类/地点；可重复执行
SET client_encoding TO 'UTF8';

BEGIN;

-- 演示账号（密码见 README）：admin/admin123456，学生均为 123456
INSERT INTO users (student_no, name, role, contact, password_hash, student_card_no, student_verified)
VALUES
  ('admin', '管理员', 'admin', '13800000000',
   'pbkdf2$120000$Pd3NGj/LknK1Z1m943ujDw==$4PShCYBwIhqE2eVCETxFukbqIe2yn+DfmNGRshOrpkQ=', NULL, TRUE),
  ('2023001', '张三', 'student', '13811112222',
   'pbkdf2$120000$5QcUMJQ0m+ANC4XEuTiHBw==$lflO6LfxdqU3ng60dF9Db3++8EEH7Jo8qJorujp38ac=', 'S2023001', TRUE),
  ('2023002', '李四', 'student', '13822223333',
   'pbkdf2$120000$HBLmYnwmVyqBcT7HZ6LErg==$qSOXiT6xzexUoYgaKm3PJKl5AIGHV9opW3OHUVjhd/0=', 'S2023002', FALSE),
  ('2023003', '王五', 'student', '13833334444',
   'pbkdf2$120000$4F9YGVfuhdYNedGU1iv01A==$effDRIAEfdufMRukmhu0TijfN+JgdovQHVLDJ1HpaSs=', 'S2023003', FALSE)
ON CONFLICT (student_no) DO UPDATE SET
  name = EXCLUDED.name,
  role = EXCLUDED.role,
  contact = EXCLUDED.contact,
  password_hash = EXCLUDED.password_hash,
  student_card_no = EXCLUDED.student_card_no,
  student_verified = EXCLUDED.student_verified;

-- 黑色折叠雨伞（寻物，图书馆 1F）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '黑色折叠雨伞',
       '周四下午在图书馆一楼遗失，黑色折叠伞，伞面有白色雨滴花纹，如有拾到请联系。',
       'lost', 'pending', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=900&q=80',
       'general', '雨伞,雨天,街道,行人,夜景,雨滴,黑色', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023002' AND c.name = '雨伞'
  AND l.building = '图书馆' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色折叠雨伞' AND i.deleted_at IS NULL);

-- 黑色长柄伞（寻物，图书馆 1F）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '黑色长柄伞',
       '图书馆一楼大厅遗失一把黑色长柄伞，伞柄有银色圆环。',
       'lost', 'pending', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=900&q=80',
       'general', '雨伞,雨天,城市,行人,夜景,雨滴,黑色', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023003' AND c.name = '雨伞'
  AND l.building = '图书馆' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色长柄伞' AND i.deleted_at IS NULL);

-- 黑色双肩包（招领，学生卡专区，已擦亮）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status, bump_count, last_bumped_at)
SELECT u.id, '黑色双肩包',
       '图书馆一楼自习区捡到黑色双肩包，包身有黄色小标，内有两本书。',
       'found', 'pending', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=900&q=80',
       'general', '背包,黑色,双肩包,户外,旅行,学生,LEVOX', 'done', 1, now()
FROM users u, categories c, locations l
WHERE u.student_no = '2023001' AND c.name = '其他'
  AND l.building = '图书馆' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色双肩包' AND i.deleted_at IS NULL);

-- 黑色无线耳机（招领，已匹配）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '黑色无线耳机',
       '教学楼A一层捡到黑色无线耳机，充电盒有轻微划痕。',
       'found', 'matched', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1606220945770-b5b6c2c55bf1?w=900&q=80',
       'general', '无线耳机,充电盒,蓝牙耳机,黑色,电子设备,耳机', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023001' AND c.name = '电子产品'
  AND l.building = '教学楼A' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色无线耳机' AND i.deleted_at IS NULL);

-- 黑色精装书（招领，已完成）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '黑色精装书',
       '食堂一楼捡到一本黑色封面精装书，书名叫《milk and honey》。',
       'found', 'completed', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=900&q=80',
       'general', '书籍,黑色,精装书,milk and honey', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023001' AND c.name = '其他'
  AND l.building = '食堂' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色精装书' AND i.deleted_at IS NULL);

-- 绿色保温杯（招领，认领中）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '绿色保温杯',
       '操场看台捡到绿色保温杯，杯身有轻微磨痕。',
       'found', 'claimed', c.id, l.id, '2026-12-01T10:00:00+08:00',
       'https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=900&q=80',
       'general', '水瓶,绿色,保温,塑料,日常用品', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023003' AND c.name = '其他'
  AND l.building = '操场' AND l.floor IS NULL
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '绿色保温杯' AND i.deleted_at IS NULL);

-- 黑色折叠伞（招领，用于图像匹配演示）
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_url, zone, ai_keywords, ai_status)
SELECT u.id, '黑色折叠伞',
       '图书馆一楼服务台捡到黑色折叠伞，伞面有白色雨滴花纹，请失主核对照片。',
       'found', 'pending', c.id, l.id, '2026-12-01T11:00:00+08:00',
       'https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=900&q=80',
       'general', '雨伞,黑色,折叠伞,雨滴花纹', 'done'
FROM users u, categories c, locations l
WHERE u.student_no = '2023001' AND c.name = '雨伞'
  AND l.building = '图书馆' AND l.floor = '1F'
  AND NOT EXISTS (SELECT 1 FROM items i WHERE i.title = '黑色折叠伞' AND i.deleted_at IS NULL);

-- 李四向张三询问双肩包
INSERT INTO messages (item_id, sender_id, receiver_id, content, created_at)
SELECT i.id, s.id, r.id, '你好，这个包是我室友丢的，能确认一下里面的书吗？', now()
FROM items i, users s, users r
WHERE i.title = '黑色双肩包' AND i.deleted_at IS NULL
  AND s.student_no = '2023002' AND r.student_no = '2023001'
  AND NOT EXISTS (
    SELECT 1 FROM messages m
    WHERE m.item_id = i.id AND m.sender_id = s.id AND m.receiver_id = r.id
      AND m.content = '你好，这个包是我室友丢的，能确认一下里面的书吗？'
  );

COMMIT;
