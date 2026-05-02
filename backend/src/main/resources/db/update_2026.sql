-- 数据库更新脚本 - 2026功能迭代
-- 执行顺序：请按顺序执行

-- ========== 第1部分：信用分系统 ==========
-- 1.1 为用户表添加信用分字段
ALTER TABLE `user` ADD COLUMN `credit_score` INT DEFAULT 100 COMMENT '信用分(0-100，默认100)' AFTER `avatar`;
ALTER TABLE `user` ADD COLUMN `last_credit_change_time` DATETIME COMMENT '上次信用分变更时间' AFTER `credit_score`;
ALTER TABLE `user` ADD COLUMN `credit_change_reason` VARCHAR(255) COMMENT '信用分变更原因' AFTER `last_credit_change_time`;

-- 1.2 为评论表添加自动折叠和可见性字段
ALTER TABLE `comment` ADD COLUMN `is_auto_folded` TINYINT DEFAULT 0 COMMENT '是否被自动折叠(0-否,1-是)' AFTER `report_status`;
ALTER TABLE `comment` ADD COLUMN `report_threshold_reached` TINYINT DEFAULT 0 COMMENT '举报次数是否触发阈值' AFTER `is_auto_folded`;
ALTER TABLE `comment` ADD COLUMN `folded_time` DATETIME COMMENT '折叠时间' AFTER `report_threshold_reached`;

-- 1.3 信用分变更记录表（用于追溯）
CREATE TABLE IF NOT EXISTS `credit_history` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `old_score` INT COMMENT '变更前分数',
    `new_score` INT COMMENT '变更后分数',
    `change_amount` INT COMMENT '变更数值(负为扣分)',
    `reason` VARCHAR(255) COMMENT '变更原因',
    `related_comment_id` BIGINT COMMENT '关联评论ID',
    `operator_id` BIGINT COMMENT '操作人ID(系统为NULL)',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_create_time` (`create_time`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分变更记录表';

-- ========== 第2部分：情绪曲线优化 ==========
-- 2.1 电影评分时间戳字段（已存在，确认）
-- rating 表已有 create_time

-- 2.2 为评分添加观看时间估算（可选，用于更精准的情绪曲线）
ALTER TABLE `rating` ADD COLUMN `estimated_view_time_minute` INT COMMENT '估算观看时间点(分钟)' AFTER `filter_reason`;

-- 2.3 情绪曲线缓存表（可选，提升查询性能）
CREATE TABLE IF NOT EXISTS `sentiment_curve_cache` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `movie_id` BIGINT NOT NULL COMMENT '电影ID',
    `user_id` BIGINT COMMENT '用户ID(空表示平均曲线)',
    `curve_data` TEXT COMMENT '曲线数据(JSON格式)',
    `data_hash` VARCHAR(64) COMMENT '数据哈希(用于判断是否需要更新)',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_movie_user` (`movie_id`, `user_id`),
    FOREIGN KEY (`movie_id`) REFERENCES `movie`(`id`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='情绪曲线缓存表';

-- ========== 第3部分：影人影响力增强 ==========
-- 3.1 为影人影响力表添加更多字段
ALTER TABLE `celebrity_influence` ADD COLUMN `interpretation` VARCHAR(500) COMMENT '影响力解读文本' AFTER `rank`;
ALTER TABLE `celebrity_influence` ADD COLUMN `trend_direction` VARCHAR(20) COMMENT '趋势方向(UP/DOWN/STABLE)' AFTER `interpretation`;
ALTER TABLE `celebrity_influence` ADD COLUMN `trend_value` DECIMAL(5,2) COMMENT '趋势变化值' AFTER `trend_direction`;
ALTER TABLE `celebrity_influence` ADD COLUMN `level` VARCHAR(20) COMMENT '影响力等级(S/A/B/C/D)' AFTER `trend_value`;
ALTER TABLE `celebrity_influence` ADD COLUMN `tags` VARCHAR(500) COMMENT '标签(JSON数组)' AFTER `level`;

-- 3.2 电影首周票房字段
ALTER TABLE `movie` ADD COLUMN `first_week_box_office` DECIMAL(15,2) DEFAULT 0.00 COMMENT '首周票房(万元)' AFTER `box_office`;
ALTER TABLE `movie` ADD COLUMN `total_box_office` DECIMAL(15,2) DEFAULT 0.00 COMMENT '总票房(万元)' AFTER `first_week_box_office`;

-- ========== 第4部分：举报阈值配置 ==========
-- 4.1 举报自动折叠阈值
-- 默认值：同一评论被5次不同用户举报且未标记剧透 → 自动折叠
-- 可在代码中配置，如需持久化可创建系统配置表
