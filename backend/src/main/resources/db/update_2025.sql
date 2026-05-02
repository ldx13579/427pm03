-- 数据库更新脚本 - 2025改进
-- 执行顺序：请按顺序执行

-- ========== 第1部分：点赞表重构 ==========
-- 1.1 创建评论点赞关联表
CREATE TABLE IF NOT EXISTS `comment_like` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '点赞记录ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `comment_id` BIGINT NOT NULL COMMENT '评论ID',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_comment_id` (`comment_id`),
    UNIQUE KEY `uk_user_comment` (`user_id`, `comment_id`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`),
    FOREIGN KEY (`comment_id`) REFERENCES `comment`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

-- 1.2 迁移历史点赞数据到新表（可选，根据实际数据情况）
-- 注意：此步骤需要手动执行，因为原表没有记录用户ID
-- 建议：原comment.likes字段仅记录数量，不记录用户，无法完全迁移

-- 1.3 移除原comment表的likes字段（可选，建议先保留作为备份）
-- ALTER TABLE `comment` DROP COLUMN `likes`;

-- ========== 第2部分：优化举报表 ==========
-- 2.1 为举报表添加唯一约束，防止同一用户重复举报同一评论
ALTER TABLE `report` ADD UNIQUE KEY `uk_user_comment` (`user_id`, `comment_id`);

-- 2.2 添加举报冷却时间字段（用于频率限制）
ALTER TABLE `report` ADD COLUMN `last_report_time` DATETIME COMMENT '上次举报时间' AFTER `handle_note`;

-- ========== 第3部分：用户评分频率历史记录（用于异常检测） ==========
CREATE TABLE IF NOT EXISTS `user_rating_pattern` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `avg_daily_ratings` DECIMAL(5,2) DEFAULT 0.00 COMMENT '日均评分次数',
    `avg_ratings_per_movie` DECIMAL(5,2) DEFAULT 0.00 COMMENT '每电影平均评分次数',
    `extreme_rating_ratio` DECIMAL(4,3) DEFAULT 0.000 COMMENT '极端评分比例',
    `total_ratings` INT DEFAULT 0 COMMENT '总评分数',
    `last_calibrate_time` DATETIME COMMENT '上次校准时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_user_id` (`user_id`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户评分模式表';

-- ========== 第4部分：同类影片评分分布基线 ==========
CREATE TABLE IF NOT EXISTS `genre_rating_baseline` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `genre` VARCHAR(50) NOT NULL COMMENT '类型（如：动作、喜剧）',
    `region` VARCHAR(50) COMMENT '地区（可选）',
    `sample_count` INT DEFAULT 0 COMMENT '样本电影数',
    `avg_extreme_one_ratio` DECIMAL(5,4) DEFAULT 0.0000 COMMENT '1分平均比例',
    `avg_extreme_ten_ratio` DECIMAL(5,4) DEFAULT 0.0000 COMMENT '10分平均比例',
    `extreme_one_ratio_std` DECIMAL(5,4) DEFAULT 0.0000 COMMENT '1分比例标准差',
    `extreme_ten_ratio_std` DECIMAL(5,4) DEFAULT 0.0000 COMMENT '10分比例标准差',
    `anomaly_threshold_multiplier` DECIMAL(3,1) DEFAULT 2.0 COMMENT '异常检测倍数（均值+N倍标准差）',
    `last_update_time` DATETIME COMMENT '上次更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_genre_region` (`genre`, `region`),
    INDEX `idx_genre` (`genre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='类型评分基线表';

-- ========== 第5部分：滑动时间窗口检测优化（添加索引提高性能） ==========
-- 为rating表添加复合索引，提高时间窗口查询性能
ALTER TABLE `rating` ADD INDEX `idx_movie_time` (`movie_id`, `create_time`);
ALTER TABLE `rating` ADD INDEX `idx_user_time` (`user_id`, `create_time`);
