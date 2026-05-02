-- 数据库更新脚本 - 2025改进（第二阶段）
-- 执行顺序：请按顺序执行

-- ========== 第1部分：点赞表重构（已完成） ==========
-- 1.1 已创建 comment_like 表，带有唯一约束 uk_user_comment
-- 1.2 comment.likes 字段已标记为 @TableField(exist = false)，不再从数据库读取
--     代码已改为从 comment_like 表实时查询点赞数

-- 建议：保留 comment.likes 字段作为历史数据备份，不建议直接删除
-- 如需清理，可在确认数据迁移后执行：
-- ALTER TABLE `comment` DROP COLUMN `likes`;

-- ========== 第2部分：异常检测增强 ==========

-- 2.1 滑动时间窗口全量回溯
-- 说明：代码已实现全量评分数据回溯，不再限制24小时时间范围
-- 相关配置：
-- - BASELINE_MINUTES = 60（60分钟滑动窗口）
-- - ABNORMAL_RATIO_MULTIPLIER = 2.5（超过历史基线2.5倍判定为异常）

-- 2.2 用户历史频率基线判定
-- 代码逻辑：
-- 1. 查询用户历史评分模式（user_rating_pattern表）
-- 2. 对比当前窗口评分频率 vs 历史日均评分频率
-- 3. 当当前频率 > 历史基线 * 2.5 时标记为异常
-- 4. 新用户（<10条历史评分）采用简单阈值：5条以上连续评分

-- ========== 第3部分：行为模式评分筛选 ==========

-- 3.1 四维评分模型（权重已在代码中定义）
-- - 近期活跃度（ACTIVITY_WEIGHT = 0.25）
-- - 评分方差（VARIANCE_WEIGHT = 0.35）
-- - 极端评分比例（EXTREME_RATIO_WEIGHT = 0.25）
-- - 时间集中度（CONCENTRATION_WEIGHT = 0.15）

-- 3.2 各维度评分标准：
-- 
-- 【近期活跃度评分】
-- 条件：近7天日均评分 / 历史日均评分
-- - > 3.0 倍 → 1.0分
-- - > 2.0 倍 → 0.8分
-- - > 1.5 倍 → 0.6分
-- - 否则 → 0.3分
--
-- 【评分方差评分】（分数越集中方差越低，越可疑）
-- 条件：用户历史评分标准差
-- - < 1.0 → 1.0分（极其集中）
-- - < 2.0 → 0.8分（非常集中）
-- - < 3.0 → 0.5分（较集中）
-- - < 4.0 → 0.3分
-- - 否则 → 0.1分
--
-- 【极端评分比例评分】
-- 条件：历史1分/10分占比
-- - > 80% → 1.0分
-- - > 60% → 0.8分
-- - > 40% → 0.6分
-- - > 25% → 0.4分
-- - 否则 → 0.2分
--
-- 【时间集中度评分】
-- 条件：±30分钟内相同极端评分数
-- - >= 10条 → 1.0分
-- - >= 7条 → 0.9分
-- - >= 5条 → 0.8分
-- - >= 3条 → 0.6分
-- - >= 2条 → 0.4分
-- - 否则 → 0.2分

-- 3.3 标记阈值：
-- - 行为总分 > 0.5 分才标记为异常
-- - 待标记数量 = 向上取整(总数量 * min(偏离值*1.5, 0.6))

-- ========== 第4部分：实时点赞计数（关键改进） ==========

-- 4.1 代码实现说明：
-- 
-- 原来的做法（已废弃）：
-- - comment.likes 字段存储点赞数量
-- - 每次点赞时同时更新 comment.likes 和 comment_like 表
-- - 问题：并发更新可能导致数据不一致，需要事务控制
--
-- 新的做法（已实现）：
-- - comment.likes 标记为 @TableField(exist = false)
-- - 完全从 comment_like 关联表实时查询点赞数
-- - 新增 isLiked 字段，表示当前用户是否已点赞该评论
--
-- 4.2 查询时的处理（CommentService.getCommentsByMovie）：
-- 1. 先查询评论列表
-- 2. 批量查询所有评论的点赞数（commentLikeMapper.countByCommentId）
-- 3. 批量查询当前用户的点赞状态
-- 4. 将 likes 和 isLiked 填充到 Comment 对象
--
-- 4.3 批量查询优化：
-- 避免 N+1 查询问题，采用一次查询所有评论的点赞状态

-- ========== 第5部分：举报接口增强 ==========

-- 5.1 三重去重保护（已实现）：
-- 
-- 【第1层：数据库唯一约束】
-- - report 表添加 UNIQUE KEY uk_user_comment (user_id, comment_id)
-- - 从根本上防止同一用户重复举报同一评论
--
-- 【第2层：冷却时间检查】
-- - 同一评论 60 分钟内不能重复举报
-- - 即使逻辑删除也检查最近60分钟的记录
-- - 返回剩余冷却时间给前端提示
--
-- 【第3层：频率限制】
-- - 每用户每小时最多 5 次举报
-- - 超过上限提示 60 分钟后再试
--
-- 5.2 前端友好提示：
-- - 重复举报：返回 duplicate=true
-- - 冷却中：返回 cooldown=true + cooldownMinutes
-- - 超限：返回 rateLimited=true

-- ========== 第6部分：执行顺序建议 ==========

-- 6.1 首次部署时执行：
-- 1. 执行 update_2025.sql（第一阶段，创建新表）
-- 2. 可选：手动迁移或忽略 comment.likes 历史数据
-- 3. 启动应用程序

-- 6.2 建议的管理员操作：
-- 1. 调用 POST /api/trust-rating/refresh-baselines 初始化类型评分基线
-- 2. 对有较多评分的用户，调用 POST /api/trust-rating/calibrate-user/{userId} 校准评分模式
-- 3. 对可能存在刷分的电影，调用 POST /api/trust-rating/detect-advanced/{movieId} 执行高级检测

-- ========== 第7部分：新增API接口说明 ==========

-- 7.1 异常检测相关（需要ADMIN权限）：
-- POST /api/trust-rating/detect-advanced/{movieId}
--   - 执行高级异常检测（全量回溯 + 行为模式评分）
--
-- POST /api/trust-rating/refresh-baselines
--   - 刷新所有类型的评分基线
--
-- POST /api/trust-rating/calibrate-user/{userId}
--   - 校准指定用户的评分模式

-- 7.2 评论查询增强：
-- GET /api/comments/movie/{movieId}
--   - 新增返回 isLiked 字段（当前用户是否已点赞）
--   - likes 字段从关联表实时查询

-- 7.3 点赞接口：
-- POST /api/comments/{id}/toggle-like
--   - 返回 {liked: boolean, likeCount: number, commentId: number}
