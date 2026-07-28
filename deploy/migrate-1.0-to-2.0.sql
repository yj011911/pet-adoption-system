SET NAMES utf8mb4;

-- ============================================================
-- 宠物管理系统 1.0 → 2.0 数据库升级脚本（幂等，可重复执行）
--
-- 适用场景：服务器上已存在 1.0 版本的 pet_db（Docker volume 持久化，
--   容器重建不会重跑 schema.sql 初始化脚本），需手动执行本脚本升级。
--
-- 执行方式（服务器上）：
--   docker compose exec -T mysql mysql -upetuser -p"$MYSQL_APP_PASSWORD" pet_db < deploy/migrate-1.0-to-2.0.sql
--   （或用 root：docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pet_db < ...）
--
-- 内容：
--   1. 老表补列（users / pets / adoptions / announcements）
--   2. 新建 2.0 新增表（通知/预约/登录记录/社区/健康档案等）
--   3. 补全 ngram 全文索引（pets / posts / announcements）
--   4. 补品种字典种子数据（INSERT IGNORE，不覆盖已有）
-- ============================================================

-- ====== 辅助存储过程：列/索引不存在才添加 ======
DROP PROCEDURE IF EXISTS `migrate_add_column`;
DROP PROCEDURE IF EXISTS `migrate_add_index`;

DELIMITER //
CREATE PROCEDURE `migrate_add_column`(IN tbl VARCHAR(64), IN col VARCHAR(64), IN col_ddl VARCHAR(500))
BEGIN
  IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl)
     AND NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col) THEN
    SET @ddl = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', col_ddl);
    PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
  END IF;
END //

CREATE PROCEDURE `migrate_add_index`(IN tbl VARCHAR(64), IN idx VARCHAR(64), IN idx_ddl VARCHAR(500))
BEGIN
  IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl)
     AND NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND INDEX_NAME = idx) THEN
    SET @ddl = CONCAT('ALTER TABLE `', tbl, '` ADD ', idx_ddl);
    PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
  END IF;
END //
DELIMITER ;

-- ============================================================
-- 1. 老表补列
-- ============================================================

-- users：个人资料 + 手机号/邮箱 + 禁用状态
CALL migrate_add_column('users', 'status',   '`status` int DEFAULT ''0'' COMMENT ''状态：0-正常，1-禁用''');
CALL migrate_add_column('users', 'nickname', '`nickname` varchar(50) DEFAULT NULL');
CALL migrate_add_column('users', 'avatar',   '`avatar` varchar(500) DEFAULT NULL');
CALL migrate_add_column('users', 'phone',    '`phone` varchar(20) DEFAULT NULL');
CALL migrate_add_column('users', 'email',    '`email` varchar(100) DEFAULT NULL');
CALL migrate_add_column('users', 'bio',      '`bio` varchar(500) DEFAULT NULL');

-- pets：基础列补齐（部分 1.0 老库缺 health_status 等列）+ 逻辑删除 + 图片 + 领养状态机
CALL migrate_add_column('pets', 'health_status',       '`health_status` varchar(20) DEFAULT ''良好'' COMMENT ''健康状态: 优秀/良好/一般/较差''');
CALL migrate_add_column('pets', 'age',                 '`age` int DEFAULT NULL');
CALL migrate_add_column('pets', 'gender',              '`gender` varchar(10) DEFAULT ''未知'' COMMENT ''性别：公/母/未知''');
CALL migrate_add_column('pets', 'species',             '`species` varchar(50) DEFAULT ''猫'' COMMENT ''种类''');
CALL migrate_add_column('pets', 'deleted',             '`deleted` int NOT NULL DEFAULT ''0'' COMMENT ''逻辑删除：0-未删除，1-已删除''');
CALL migrate_add_column('pets', 'image',               '`image` varchar(255) DEFAULT NULL COMMENT ''宠物图片路径''');
CALL migrate_add_column('pets', 'pet_adoption_status', '`pet_adoption_status` int NOT NULL DEFAULT ''0'' COMMENT ''领养状态：0-可领养 1-申请中 2-已领养''');

-- users：创建时间（部分老库缺失）
CALL migrate_add_column('users', 'create_time', '`create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');

-- adoptions：审核流字段
CALL migrate_add_column('adoptions', 'apply_reason',   '`apply_reason` varchar(500) DEFAULT NULL COMMENT ''申请留言''');
CALL migrate_add_column('adoptions', 'reviewer',       '`reviewer` varchar(50) DEFAULT NULL COMMENT ''审核人用户名''');
CALL migrate_add_column('adoptions', 'review_comment', '`review_comment` varchar(500) DEFAULT NULL COMMENT ''审核意见''');
CALL migrate_add_column('adoptions', 'review_time',    '`review_time` datetime DEFAULT NULL COMMENT ''审核时间''');
CALL migrate_add_index('adoptions', 'idx_pet_status',  'KEY `idx_pet_status` (`pet_id`, `status`)');

-- announcements：草稿/发布状态 + 更新时间（仅当老库已有公告表时补列）
CALL migrate_add_column('announcements', 'status',      '`status` int DEFAULT ''1'' COMMENT ''状态：0-草稿，1-已发布''');
CALL migrate_add_column('announcements', 'update_time', '`update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP');

-- ============================================================
-- 2. 新建 2.0 新增表（已存在则跳过）
-- ============================================================

-- 公告表（部分 1.0 部署没有此表，全文索引直接内联；已存在则跳过，由上方补列+末尾补索引兼容）
CREATE TABLE IF NOT EXISTS `announcements` (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(255) NOT NULL COMMENT '公告标题',
  `content` text NOT NULL COMMENT '公告内容',
  `creator` varchar(100) DEFAULT NULL COMMENT '创建者用户名',
  `status` int DEFAULT '1' COMMENT '状态：0-草稿，1-已发布',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  FULLTEXT KEY `ft_ann_title_content` (`title`, `content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告表';

-- 操作日志表（部分 1.0 部署没有此表）
CREATE TABLE IF NOT EXISTS `operation_logs` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `action` varchar(50) NOT NULL,
  `detail` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 品种字典表
CREATE TABLE IF NOT EXISTS `species_dict` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL COMMENT '品种名称',
  `category` varchar(50) DEFAULT '' COMMENT '分类：狗/猫/其他',
  `sort_order` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='品种字典表';

-- 登录记录表
CREATE TABLE IF NOT EXISTS `login_records` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `ip` varchar(50) DEFAULT NULL,
  `success` int DEFAULT 1,
  `detail` varchar(200) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_username_time` (`username`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 站内通知表
CREATE TABLE IF NOT EXISTS `notifications` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `type` varchar(30) NOT NULL,
  `title` varchar(100) DEFAULT NULL,
  `message` varchar(300) DEFAULT NULL,
  `ref_id` int DEFAULT NULL,
  `is_read` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_username_time` (`username`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 看宠预约表
CREATE TABLE IF NOT EXISTS `appointments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `username` varchar(50) NOT NULL COMMENT '预约人用户名',
  `visit_date` date NOT NULL COMMENT '预约到店日期',
  `time_slot` varchar(30) NOT NULL COMMENT '时间段：上午/下午/晚上',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `remark` varchar(300) DEFAULT NULL COMMENT '备注留言',
  `status` int DEFAULT '0' COMMENT '状态：0-待确认 1-已确认 2-已拒绝 3-已取消',
  `reviewer` varchar(50) DEFAULT NULL COMMENT '处理人用户名',
  `review_comment` varchar(300) DEFAULT NULL COMMENT '处理意见',
  `review_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_appt_username` (`username`),
  KEY `idx_appt_pet` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 宠物图片表
CREATE TABLE IF NOT EXISTS `pet_images` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `image_url` varchar(500) NOT NULL,
  `sort_order` int DEFAULT '0',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_pet_id` (`pet_id`),
  CONSTRAINT `fk_pet_image_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 收藏表
CREATE TABLE IF NOT EXISTS `favorites` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `pet_id` int NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_pet` (`username`, `pet_id`),
  CONSTRAINT `fk_favorite_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 宠物评论表
CREATE TABLE IF NOT EXISTS `pet_comments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `content` varchar(500) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_pet_id` (`pet_id`),
  CONSTRAINT `fk_pet_comment_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 疫苗记录表
CREATE TABLE IF NOT EXISTS `vaccinations` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `vaccine_name` varchar(100) NOT NULL COMMENT '疫苗名称',
    `vaccine_batch` varchar(50) DEFAULT NULL COMMENT '疫苗批号',
    `vaccinate_date` date NOT NULL COMMENT '接种日期',
    `next_date` date DEFAULT NULL COMMENT '下次接种日期',
    `veterinarian` varchar(50) DEFAULT NULL COMMENT '接种兽医',
    `hospital` varchar(100) DEFAULT NULL COMMENT '接种医院',
    `notes` varchar(500) DEFAULT NULL COMMENT '备注',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_vaccination_pet_id` (`pet_id`),
    KEY `idx_vaccination_next_date` (`next_date`),
    CONSTRAINT `fk_vaccination_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='疫苗记录表';

-- 病历记录表
CREATE TABLE IF NOT EXISTS `medical_records` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `visit_date` date NOT NULL COMMENT '就诊日期',
    `symptoms` varchar(1000) NOT NULL COMMENT '症状描述',
    `diagnosis` varchar(1000) DEFAULT NULL COMMENT '诊断结果',
    `prescription` varchar(1000) DEFAULT NULL COMMENT '处方用药',
    `treatment` varchar(1000) DEFAULT NULL COMMENT '治疗方案',
    `cost` decimal(10,2) DEFAULT NULL COMMENT '费用(元)',
    `hospital` varchar(100) DEFAULT NULL COMMENT '就诊医院',
    `veterinarian` varchar(50) DEFAULT NULL COMMENT '主治兽医',
    `attachments` varchar(2000) DEFAULT NULL COMMENT '附件(JSON数组)',
    `notes` varchar(1000) DEFAULT NULL COMMENT '备注',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_medical_pet_id` (`pet_id`),
    KEY `idx_medical_visit_date` (`visit_date`),
    CONSTRAINT `fk_medical_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='病历记录表';

-- 体检计划表
CREATE TABLE IF NOT EXISTS `health_checkups` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `checkup_type` varchar(100) NOT NULL COMMENT '体检类型',
    `last_date` date DEFAULT NULL COMMENT '上次体检日期',
    `next_date` date NOT NULL COMMENT '下次体检日期',
    `reminder_sent` tinyint(1) DEFAULT '0' COMMENT '是否已发送提醒',
    `interval_days` int DEFAULT '365' COMMENT '体检间隔(天)',
    `notes` varchar(500) DEFAULT NULL COMMENT '备注',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_checkup_pet_id` (`pet_id`),
    KEY `idx_checkup_next_date` (`next_date`),
    KEY `idx_checkup_reminder` (`reminder_sent`, `next_date`),
    CONSTRAINT `fk_checkup_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体检计划表';

-- 体重体温记录表
CREATE TABLE IF NOT EXISTS `pet_metrics` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `record_date` date NOT NULL COMMENT '记录日期',
    `weight` decimal(5,2) DEFAULT NULL COMMENT '体重(kg)',
    `temperature` decimal(4,1) DEFAULT NULL COMMENT '体温(C)',
    `heart_rate` int DEFAULT NULL COMMENT '心率(次/分)',
    `notes` varchar(500) DEFAULT NULL COMMENT '备注',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_metric_pet_id` (`pet_id`),
    KEY `idx_metric_record_date` (`record_date`),
    CONSTRAINT `fk_metric_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体重体温记录表';

-- 《发现》社区：帖子表
CREATE TABLE IF NOT EXISTS `posts` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '作者用户名',
  `type` int DEFAULT 0 COMMENT '帖子类型: 0-日常分享, 1-求助',
  `content` varchar(1000) NOT NULL COMMENT '帖子正文',
  `images` varchar(2000) DEFAULT NULL COMMENT '图片URL列表，逗号分隔，最多9张',
  `like_count` int DEFAULT 0 COMMENT '点赞数（冗余计数）',
  `comment_count` int DEFAULT 0 COMMENT '评论数（冗余计数）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_type_time` (`type`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 帖子点赞表
CREATE TABLE IF NOT EXISTS `post_likes` (
  `id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `username`),
  CONSTRAINT `fk_post_like_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 帖子评论表
CREATE TABLE IF NOT EXISTS `post_comments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `content` varchar(500) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_post_id` (`post_id`),
  CONSTRAINT `fk_post_comment_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 帖子/评论举报表
CREATE TABLE IF NOT EXISTS `post_reports` (
  `id` int NOT NULL AUTO_INCREMENT,
  `target_type` int NOT NULL COMMENT '举报目标类型: 0-帖子, 1-评论',
  `target_id` int NOT NULL COMMENT '目标ID（帖子ID或评论ID）',
  `reporter` varchar(50) NOT NULL COMMENT '举报人用户名',
  `reason` varchar(200) DEFAULT NULL COMMENT '举报原因',
  `status` int DEFAULT 0 COMMENT '处理状态: 0-待处理, 1-已处理',
  `handler` varchar(50) DEFAULT NULL COMMENT '处理人用户名',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 3. ngram 全文索引（需 MySQL 8，ngram 解析器内置；已存在则跳过）
-- ============================================================
CALL migrate_add_index('pets',          'ft_pets_name_species',  'FULLTEXT KEY `ft_pets_name_species` (`name`, `species`) WITH PARSER ngram');
CALL migrate_add_index('posts',         'ft_posts_content',      'FULLTEXT KEY `ft_posts_content` (`content`) WITH PARSER ngram');
CALL migrate_add_index('announcements', 'ft_ann_title_content',  'FULLTEXT KEY `ft_ann_title_content` (`title`, `content`) WITH PARSER ngram');

-- ============================================================
-- 4. 种子数据（仅缺失时插入，不覆盖已有数据）
-- ============================================================
INSERT IGNORE INTO `species_dict` (`name`, `category`, `sort_order`) VALUES
('狗', '狗', 1),
('猫', '猫', 2),
('仓鼠', '其他', 3);

-- ====== 清理辅助存储过程 ======
DROP PROCEDURE IF EXISTS `migrate_add_column`;
DROP PROCEDURE IF EXISTS `migrate_add_index`;

-- 完成。可用以下语句抽查：
--   SHOW TABLES;
--   SHOW COLUMNS FROM users;
--   SHOW INDEX FROM pets WHERE Key_name = 'ft_pets_name_species';
