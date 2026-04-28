-- 数据库更新脚本 - 2024新功能

-- 1. 为 comment 表添加新字段
ALTER TABLE `comment` ADD COLUMN `is_spoiler` TINYINT DEFAULT 0 COMMENT '是否含剧透：0否 1是' AFTER `likes`;
ALTER TABLE `comment` ADD COLUMN `sentiment_score` DOUBLE COMMENT '情感得分(0.0-1.0)' AFTER `is_spoiler`;
ALTER TABLE `comment` ADD COLUMN `report_count` INT DEFAULT 0 COMMENT '举报次数' AFTER `sentiment_score`;
ALTER TABLE `comment` ADD COLUMN `report_status` TINYINT DEFAULT 0 COMMENT '举报处理状态：0未处理 1已处理' AFTER `report_count`;

-- 2. 为 rating 表添加新字段
ALTER TABLE `rating` ADD COLUMN `is_anomalous` TINYINT DEFAULT 0 COMMENT '是否异常评分：0否 1是' AFTER `score`;
ALTER TABLE `rating` ADD COLUMN `weight` DECIMAL(3,2) DEFAULT 1.00 COMMENT '评分权重' AFTER `is_anomalous`;
ALTER TABLE `rating` ADD COLUMN `filter_reason` VARCHAR(255) COMMENT '过滤原因' AFTER `weight`;

-- 3. 为 movie 表添加新字段
ALTER TABLE `movie` ADD COLUMN `box_office` DECIMAL(15,2) DEFAULT 0.00 COMMENT '票房（万元）' AFTER `status`;
ALTER TABLE `movie` ADD COLUMN `trust_rating` DECIMAL(3,1) DEFAULT 0.0 COMMENT '可信评分（异常过滤后）' AFTER `box_office`;
ALTER TABLE `movie` ADD COLUMN `trust_rating_count` INT DEFAULT 0 COMMENT '可信评分人数' AFTER `trust_rating`;

-- 4. 创建举报表
CREATE TABLE IF NOT EXISTS `report` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '举报ID',
    `user_id` BIGINT NOT NULL COMMENT '举报人ID',
    `comment_id` BIGINT NOT NULL COMMENT '被举报短评ID',
    `reason` VARCHAR(100) COMMENT '举报原因',
    `description` VARCHAR(500) COMMENT '详细描述',
    `status` TINYINT DEFAULT 0 COMMENT '处理状态：0待处理 1已处理 2已驳回',
    `handled_by` BIGINT COMMENT '处理人ID',
    `handle_note` VARCHAR(500) COMMENT '处理备注',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_comment_id` (`comment_id`),
    INDEX `idx_status` (`status`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`),
    FOREIGN KEY (`comment_id`) REFERENCES `comment`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报表';

-- 5. 创建异常检测记录表
CREATE TABLE IF NOT EXISTS `anomaly_record` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `movie_id` BIGINT NOT NULL COMMENT '电影ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `rating_id` BIGINT NOT NULL COMMENT '评分ID',
    `anomaly_type` VARCHAR(50) COMMENT '异常类型',
    `score` INT COMMENT '异常分值',
    `new_weight` DECIMAL(3,2) COMMENT '调整后权重',
    `reason` VARCHAR(255) COMMENT '检测原因',
    `detected_time` DATETIME COMMENT '检测时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_movie_id` (`movie_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_anomaly_type` (`anomaly_type`),
    FOREIGN KEY (`movie_id`) REFERENCES `movie`(`id`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`),
    FOREIGN KEY (`rating_id`) REFERENCES `rating`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常检测记录表';

-- 6. 创建名人影响力表
CREATE TABLE IF NOT EXISTS `celebrity_influence` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `name` VARCHAR(100) NOT NULL COMMENT '姓名',
    `type` VARCHAR(20) COMMENT '类型：DIRECTOR导演 ACTOR演员',
    `movie_count` INT DEFAULT 0 COMMENT '参与电影数',
    `avg_rating` DECIMAL(3,1) DEFAULT 0.0 COMMENT '平均评分',
    `rating_std_dev` DECIMAL(4,2) DEFAULT 0.00 COMMENT '评分离散度',
    `total_box_office` DECIMAL(15,2) DEFAULT 0.00 COMMENT '总票房（万元）',
    `avg_box_office` DECIMAL(12,2) DEFAULT 0.00 COMMENT '平均票房（万元）',
    `influence_score` DECIMAL(5,4) DEFAULT 0.0000 COMMENT '影响力指数',
    `rank` INT COMMENT '排名',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_name` (`name`),
    INDEX `idx_type` (`type`),
    INDEX `idx_influence_score` (`influence_score`),
    UNIQUE KEY `uk_name_type` (`name`, `type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='名人影响力表';
