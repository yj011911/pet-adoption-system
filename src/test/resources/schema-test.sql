-- H2 测试数据库建表脚本（MySQL 兼容模式）

CREATE TABLE IF NOT EXISTS `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` int DEFAULT 0,
  `status` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `nickname` varchar(50) DEFAULT NULL,
  `avatar` varchar(500) DEFAULT NULL,
  `phone` varchar(20) DEFAULT NULL,
  `email` varchar(100) DEFAULT NULL,
  `bio` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`)
);

CREATE TABLE IF NOT EXISTS `pets` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `health_status` varchar(20) DEFAULT '良好',
  `age` int DEFAULT NULL,
  `gender` varchar(10) DEFAULT '未知',
  `species` varchar(50) DEFAULT '猫',
  `deleted` int NOT NULL DEFAULT 0,
  `image` varchar(255) DEFAULT NULL,
  `pet_adoption_status` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `adoptions` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `applicant_username` varchar(50) NOT NULL,
  `status` int DEFAULT 0,
  `apply_reason` varchar(500) DEFAULT NULL,
  `reviewer` varchar(50) DEFAULT NULL,
  `review_comment` varchar(500) DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `operation_logs` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `action` varchar(50) NOT NULL,
  `detail` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `login_records` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `ip` varchar(50) DEFAULT NULL,
  `success` int DEFAULT 1,
  `detail` varchar(200) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `notifications` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `type` varchar(30) NOT NULL,
  `title` varchar(100) DEFAULT NULL,
  `message` varchar(300) DEFAULT NULL,
  `ref_id` int DEFAULT NULL,
  `is_read` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `appointments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `visit_date` date NOT NULL,
  `time_slot` varchar(30) NOT NULL,
  `phone` varchar(20) DEFAULT NULL,
  `remark` varchar(300) DEFAULT NULL,
  `status` int DEFAULT 0,
  `reviewer` varchar(50) DEFAULT NULL,
  `review_comment` varchar(300) DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `pet_images` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `image_url` varchar(500) NOT NULL,
  `sort_order` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `favorites` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `pet_id` int NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_pet` (`username`, `pet_id`)
);

CREATE TABLE IF NOT EXISTS `pet_comments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pet_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `content` varchar(500) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `announcements` (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(255) NOT NULL,
  `content` text NOT NULL,
  `creator` varchar(100) DEFAULT NULL,
  `status` int DEFAULT 1,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

-- ====== 健康档案相关表 ======

CREATE TABLE IF NOT EXISTS `vaccinations` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `vaccine_name` varchar(100) NOT NULL,
    `vaccine_batch` varchar(50) DEFAULT NULL,
    `vaccinate_date` date NOT NULL,
    `next_date` date DEFAULT NULL,
    `veterinarian` varchar(50) DEFAULT NULL,
    `hospital` varchar(100) DEFAULT NULL,
    `notes` varchar(500) DEFAULT NULL,
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_vaccination_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `medical_records` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `visit_date` date NOT NULL,
    `symptoms` varchar(1000) NOT NULL,
    `diagnosis` varchar(1000) DEFAULT NULL,
    `prescription` varchar(1000) DEFAULT NULL,
    `treatment` varchar(1000) DEFAULT NULL,
    `cost` decimal(10,2) DEFAULT NULL,
    `hospital` varchar(100) DEFAULT NULL,
    `veterinarian` varchar(50) DEFAULT NULL,
    `attachments` varchar(2000) DEFAULT NULL,
    `notes` varchar(1000) DEFAULT NULL,
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_medical_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `health_checkups` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `checkup_type` varchar(100) NOT NULL,
    `last_date` date DEFAULT NULL,
    `next_date` date NOT NULL,
    `reminder_sent` tinyint DEFAULT 0,
    `interval_days` int DEFAULT 365,
    `notes` varchar(500) DEFAULT NULL,
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_checkup_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `pet_metrics` (
    `id` int NOT NULL AUTO_INCREMENT,
    `pet_id` int NOT NULL,
    `record_date` date NOT NULL,
    `weight` decimal(5,2) DEFAULT NULL,
    `temperature` decimal(4,1) DEFAULT NULL,
    `heart_rate` int DEFAULT NULL,
    `notes` varchar(500) DEFAULT NULL,
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_metric_pet` FOREIGN KEY (`pet_id`) REFERENCES `pets` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `species_dict` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `category` varchar(50) DEFAULT '',
  `sort_order` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE (`name`)
);

-- ====== 《发现》社区模块 ======

CREATE TABLE IF NOT EXISTS `posts` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `type` int DEFAULT 0,
  `content` varchar(1000) NOT NULL,
  `images` varchar(2000) DEFAULT NULL,
  `like_count` int DEFAULT 0,
  `comment_count` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `post_likes` (
  `id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `username`)
);

CREATE TABLE IF NOT EXISTS `post_comments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `content` varchar(500) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `post_reports` (
  `id` int NOT NULL AUTO_INCREMENT,
  `target_type` int NOT NULL,
  `target_id` int NOT NULL,
  `reporter` varchar(50) NOT NULL,
  `reason` varchar(200) DEFAULT NULL,
  `status` int DEFAULT 0,
  `handler` varchar(50) DEFAULT NULL,
  `handle_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);
