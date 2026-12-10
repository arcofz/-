\set ON_ERROR_STOP on
\encoding UTF8

BEGIN;

DO $$
BEGIN
    IF current_database() !~ '^xunwu_showcase_[0-9_]+$' THEN
        RAISE EXCEPTION 'The additional posts are only for a showcase database';
    END IF;
END $$;

WITH cases(student_no, title, description, item_type, category, building, floor, hours_ago) AS (
    VALUES
    ('2023002', '操场遗失银色保温杯', '跑步结束后发现杯子落在操场看台。银色细长杯身，底部套着一个蓝色硅胶保护套。',
        'lost', '其他', '操场', NULL, 12),
    ('2023001', '操场看台拾到银色水杯', '晚间在看台靠近跑道一侧拾到银色保温杯，底部有蓝色保护套，杯内已经倒空。',
        'found', '其他', '操场', NULL, 10),
    ('2023003', '教学楼遗失黑色优盘', '在教学楼一层自习后遗失一个黑色优盘，尾部有红色短绳，外壳能旋转。',
        'lost', '电子产品', '教学楼A', '1F', 22),
    ('2023002', '教学楼一层拾到黑色闪存盘', '教学楼 A 座一层靠窗的公共座位下，有一个黑色旋转式闪存盘，带红色挂绳。',
        'found', '电子产品', '教学楼A', '1F', 20),
    ('2023001', '图书馆遗失灰色布面笔记本', '从图书馆一层入口到二层阅览区途中遗失。灰色布面手写本，封面右下角有一枚小猫贴纸。',
        'lost', '其他', '图书馆', '1F', 16),
    ('2023003', '图书馆二层拾到灰色笔记本', '二层阅览区窗边拾到一本灰色布面手写本，封面有小猫贴纸。请认领时说明笔记本里的内容。',
        'found', '其他', '图书馆', '2F', 14),
    ('2023002', '食堂一层遗失蓝色钥匙包', '午餐后发现蓝色拉链钥匙包不见了，外壳是帆布，拉链头上有一小段白绳。',
        'lost', '钥匙', '食堂', '1F', 27),
    ('2023001', '食堂一层拾到蓝色拉链钥匙包', '食堂一层餐具回收处旁拾到蓝色帆布钥匙包，拉链头系着白绳，请说明包内钥匙的特征。',
        'found', '钥匙', '食堂', '1F', 25)
)
INSERT INTO items (user_id, title, description, type, status, category_id, location_id,
                   event_time, image_match_due_at, created_at, updated_at)
SELECT u.id, d.title, d.description, d.item_type, 'pending', c.id, l.id,
       now() - make_interval(hours => d.hours_ago), NULL,
       now() - make_interval(hours => d.hours_ago - 1),
       now() - make_interval(hours => d.hours_ago - 1)
FROM cases d
JOIN users u ON u.student_no = d.student_no
JOIN categories c ON c.name = d.category
CROSS JOIN LATERAL (
    SELECT id FROM locations
    WHERE building = d.building AND floor IS NOT DISTINCT FROM d.floor
    ORDER BY id LIMIT 1
) l
WHERE NOT EXISTS (
    SELECT 1 FROM items i WHERE i.user_id = u.id AND i.title = d.title
)
RETURNING id, title, type;

COMMIT;

\ir demo-posts-images.sql
