-- ============================================================
--  二手交易平台 · 数据库结构
--  数据库：jdbc_learning
--  最后更新：2026-11-06
-- ------------------------------------------------------------
--  说明：
--    1. 本文件只包含【表结构】，不含数据。
--    2. 建表顺序按依赖关系排列 —— 被引用的表先建、先删。
--    3. 全表使用 InnoDB 引擎（InnoDB 才支持外键和事务）。
--    4. 执行方式：
--         mysql -uroot -p < schema.sql
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `jdbc_learning`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `jdbc_learning`;

-- 先删后建，方便反复执行本文件
-- 删除顺序与建表顺序相反：先删子表，再删父表
DROP TABLE IF EXISTS `t_order`;
DROP TABLE IF EXISTS `t_favorite`;
DROP TABLE IF EXISTS `t_product`;
DROP TABLE IF EXISTS `t_category`;
DROP TABLE IF EXISTS `t_user`;


-- ------------------------------------------------------------
-- 1. t_user 用户表
--    卖家和买家共用一张表，通过商品的 seller_id 区分身份
-- ------------------------------------------------------------
CREATE TABLE `t_user` (
  `id`       int          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `nickname` varchar(50)  NOT NULL                COMMENT '昵称',
  `phone`    varchar(20)  NOT NULL                COMMENT '手机号，登录账号，全局唯一',
  `password` varchar(100) NOT NULL                COMMENT '密码。当前为明文，上线前必须改为 BCrypt 哈希',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';


-- ------------------------------------------------------------
-- 2. t_category 商品分类表
--    商品表只存 category_id，不存分类名 —— 改分类名时只改一处
-- ------------------------------------------------------------
CREATE TABLE `t_category` (
  `id`   int         NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(20) NOT NULL                COMMENT '分类名称，如：数码 书籍 生活用品',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类表';


-- ------------------------------------------------------------
-- 3. t_product 商品表
--    核心业务表。category_id 和 seller_id 都是外键
-- ------------------------------------------------------------
CREATE TABLE `t_product` (
  `id`          int           NOT NULL AUTO_INCREMENT COMMENT '商品ID',
  `title`       varchar(100)  NOT NULL                COMMENT '标题',
  `description` varchar(200)  NOT NULL                COMMENT '描述',
  `money`       decimal(10,2) NOT NULL                COMMENT '价格，保留两位小数；用 decimal 不用 float，避免精度丢失',
  `photos`      varchar(100)  NOT NULL                COMMENT '图片路径。当前只支持一张，后续可扩展为逗号分隔或独立图片表',
  `category_id` int           NOT NULL                COMMENT '所属分类ID，外键 → t_category.id',
  `status`      tinyint       NOT NULL                COMMENT '状态：1=在售，0=下架',
  `seller_id`   int           NOT NULL                COMMENT '卖家ID，外键 → t_user.id',
  PRIMARY KEY (`id`),
  KEY `idx_product_status` (`status`),
  KEY `fk_product_category` (`category_id`),
  KEY `fk_product_seller` (`seller_id`),
  CONSTRAINT `fk_product_category` FOREIGN KEY (`category_id`)
    REFERENCES `t_category` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_product_seller` FOREIGN KEY (`seller_id`)
    REFERENCES `t_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';


-- ------------------------------------------------------------
-- 4. t_favorite 收藏表
--    联合唯一索引 (user_id, product_id)：同一个人不能重复收藏同一件商品
--    注意：是「组合」唯一，不是两列各自唯一
-- ------------------------------------------------------------
CREATE TABLE `t_favorite` (
  `id`         int NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id`    int NOT NULL                COMMENT '收藏人ID，外键 → t_user.id',
  `product_id` int NOT NULL                COMMENT '被收藏的商品ID，外键 → t_product.id',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_product` (`user_id`, `product_id`),
  KEY `fk_favorite_user` (`user_id`),
  KEY `fk_favorite_product` (`product_id`),
  CONSTRAINT `fk_favorite_user` FOREIGN KEY (`user_id`)
    REFERENCES `t_user` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_favorite_product` FOREIGN KEY (`product_id`)
    REFERENCES `t_product` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表';


-- ------------------------------------------------------------
-- 5. t_order 订单表
--    money 是【下单时的成交价】快照，不跟着商品改价而变
-- ------------------------------------------------------------
CREATE TABLE `t_order` (
  `id`         int           NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `buyer_id`   int           NOT NULL                COMMENT '买家ID，外键 → t_user.id',
  `product_id` int           NOT NULL                COMMENT '商品ID，外键 → t_product.id',
  `money`      decimal(10,2) NOT NULL                COMMENT '成交金额快照。商品后续改价不影响历史订单',
  `created_at` datetime      NOT NULL                COMMENT '下单时间',
  PRIMARY KEY (`id`),
  KEY `fk_order_buyer` (`buyer_id`),
  KEY `fk_order_product` (`product_id`),
  CONSTRAINT `fk_order_buyer` FOREIGN KEY (`buyer_id`)
    REFERENCES `t_user` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_order_product` FOREIGN KEY (`product_id`)
    REFERENCES `t_product` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';


SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
--  设计要点小结
-- ------------------------------------------------------------
--  外键（6 条）：保证引用的记录一定存在，任何入口写入都绕不过
--  唯一索引（3 条）：
--    uk_user_phone            手机号是登录账号，不能重复
--    uk_category_name         分类名不能重复
--    uk_favorite_user_product 联合唯一，防止重复收藏
--  普通索引（1 条 + 外键自动生成）：
--    idx_product_status       列表页 WHERE status = 1
--    外键列 MySQL 会自动建索引，无需手动添加
--  删除策略：全部 RESTRICT —— 有引用就不许删，绝不使用 CASCADE
-- ============================================================
