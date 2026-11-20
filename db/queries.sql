-- ============================================================
--  二手交易平台 · 常用查询
--  数据库：jdbc_learning
--  最后更新：2026-11-07
-- ------------------------------------------------------------
--  说明：
--    1. 本文件只有 SELECT，不改变任何数据，随便跑。
--    2. 配套的表结构见同目录 schema.sql
--    3. 执行方式：DBeaver 打开后点「执行 SQL 脚本」
-- ============================================================

USE `jdbc_learning`;


-- ------------------------------------------------------------
-- 1. 在售商品列表：标题、价格、分类名
--    用到：两表 JOIN
--    分类名不在 t_product 里，只存了 category_id，所以要连到 t_category 去取
-- ------------------------------------------------------------
SELECT p.title, p.money, c.name AS category_name
FROM t_product p
JOIN t_category c ON p.category_id = c.id
WHERE p.status = 1;


-- ------------------------------------------------------------
-- 2. 订单详情：订单号、买家昵称、商品标题、成交价、下单时间
--    用到：三表 JOIN（以 t_order 为中心，往两边各接一张）
--    注意取的是 o.money（成交价快照），不是 p.money（商品现价）
-- ------------------------------------------------------------
SELECT o.id AS order_id, u.nickname, p.title, o.money, o.created_at
FROM t_order o
JOIN t_user u ON o.buyer_id = u.id
JOIN t_product p ON o.product_id = p.id;


-- ------------------------------------------------------------
-- 3. 统计每个分类下的商品数（包括一件商品都没有的分类）
--    用到：LEFT JOIN + GROUP BY
--    ★ 必须是 LEFT JOIN：以分类表为主，没有商品的分类也要留下一行（数量 0）
--    ★ 必须写 COUNT(p.id) 而不是 COUNT(*)：没商品的分类会补一个 NULL 的 p.id，
--      COUNT(*) 会把这行数成 1，COUNT(p.id) 不数 NULL，才是真正的 0
-- ------------------------------------------------------------
SELECT c.name AS category_name, COUNT(p.id) AS product_count
FROM t_category c
LEFT JOIN t_product p ON p.category_id = c.id
GROUP BY c.id, c.name;


-- ------------------------------------------------------------
-- 4. 商品数 >= 2 的分类
--    用到：GROUP BY + HAVING
--    ★ HAVING 是「分组之后再筛」，所以能写聚合函数 COUNT(...)
--      WHERE 是「分组之前筛单行」，写不了 COUNT(...)
-- ------------------------------------------------------------
SELECT c.name AS category_name, COUNT(p.id) AS product_count
FROM t_category c
JOIN t_product p ON p.category_id = c.id
GROUP BY c.id, c.name
HAVING COUNT(p.id) >= 2;


-- ------------------------------------------------------------
-- 5. 用户 2 收藏的商品：标题、价格、分类名
--    用到：三表 JOIN（以 t_favorite 为中心）
--    路线：收藏表 → 商品表 → 分类表
-- ------------------------------------------------------------
SELECT p.title, p.money, c.name AS category_name
FROM t_favorite f
JOIN t_product p ON f.product_id = p.id
JOIN t_category c ON p.category_id = c.id
WHERE f.user_id = 2;
