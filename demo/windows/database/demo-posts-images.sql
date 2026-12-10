\set ON_ERROR_STOP on
\encoding UTF8
\if :{?live}
\else
  \set live 1
\endif

BEGIN;

DO $$
BEGIN
    IF current_database() !~ '^xunwu_showcase_[0-9_]+$' THEN
        RAISE EXCEPTION 'The additional photos are only for a showcase database';
    END IF;
END $$;

WITH photos(student_no, title, image_name) AS (
    VALUES
    ('2023002', '操场遗失银色保温杯', 'aed9e200-a323-47ef-a8a1-e3a79e6981f7.jpg'),
    ('2023001', '操场看台拾到银色水杯', 'aed9e200-a323-47ef-a8a1-e3a79e6981f8.jpg'),
    ('2023003', '教学楼遗失黑色优盘', 'aed9e200-a323-47ef-a8a1-e3a79e6981f9.jpg'),
    ('2023002', '教学楼一层拾到黑色闪存盘', 'aed9e200-a323-47ef-a8a1-e3a79e6981fa.jpg'),
    ('2023001', '图书馆遗失灰色布面笔记本', 'aed9e200-a323-47ef-a8a1-e3a79e6981fb.jpg'),
    ('2023003', '图书馆二层拾到灰色笔记本', 'aed9e200-a323-47ef-a8a1-e3a79e6981fc.jpg'),
    ('2023002', '食堂一层遗失蓝色钥匙包', 'aed9e200-a323-47ef-a8a1-e3a79e6981fd.jpg'),
    ('2023001', '食堂一层拾到蓝色拉链钥匙包', 'aed9e200-a323-47ef-a8a1-e3a79e6981fe.jpg')
)
UPDATE items i
SET image_url = '/uploads/' || p.image_name,
    ai_status = CASE WHEN i.status NOT IN ('pending', 'matched') THEN 'none'
                     WHEN :live = 1 THEN 'pending' ELSE 'done' END,
    image_match_model = CASE WHEN :live = 0 AND i.status IN ('pending', 'matched')
                             THEN 'Qwen/Qwen3-VL-30B-A3B-Instruct:visual-match-v1' END,
    image_match_due_at = CASE WHEN :live = 1 AND i.status IN ('pending', 'matched') THEN now() END
FROM photos p JOIN users u ON u.student_no = p.student_no
WHERE i.user_id = u.id AND i.title = p.title AND i.deleted_at IS NULL AND i.image_url IS NULL
RETURNING i.id, i.title, i.image_url;

COMMIT;
