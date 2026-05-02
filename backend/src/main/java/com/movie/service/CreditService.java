package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.movie.entity.Comment;
import com.movie.entity.CreditHistory;
import com.movie.entity.User;
import com.movie.mapper.CommentMapper;
import com.movie.mapper.CreditHistoryMapper;
import com.movie.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class CreditService {

    private static final int DEFAULT_CREDIT_SCORE = 100;
    private static final int MIN_CREDIT_SCORE = 0;
    private static final int SPOILER_REPORT_DEDUCTION = 10;
    private static final int MULTIPLE_SPOILER_DEDUCTION = 20;
    private static final int MALICIOUS_REPORT_DEDUCTION = 5;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CreditHistoryMapper creditHistoryMapper;

    @Autowired
    private CommentMapper commentMapper;

    public int getUserCreditScore(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return DEFAULT_CREDIT_SCORE;
        }
        return user.getCreditScore() != null ? user.getCreditScore() : DEFAULT_CREDIT_SCORE;
    }

    @Transactional
    public synchronized int deductCreditScore(Long userId, int amount, String reason, Long relatedCommentId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return -1;
        }

        int oldScore = user.getCreditScore() != null ? user.getCreditScore() : DEFAULT_CREDIT_SCORE;
        int newScore = Math.max(MIN_CREDIT_SCORE, oldScore - amount);

        if (oldScore == newScore) {
            log.info("用户 {} 信用分已达下限，无法继续扣除", userId);
            return oldScore;
        }

        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", userId)
                .set("credit_score", newScore)
                .set("last_credit_change_time", LocalDateTime.now())
                .set("credit_change_reason", reason);
        userMapper.update(null, updateWrapper);

        CreditHistory history = new CreditHistory();
        history.setUserId(userId);
        history.setOldScore(oldScore);
        history.setNewScore(newScore);
        history.setChangeAmount(-amount);
        history.setReason(reason);
        history.setRelatedCommentId(relatedCommentId);
        creditHistoryMapper.insert(history);

        log.warn("用户 {} 信用分扣除: {} → {}, 原因: {}", userId, oldScore, newScore, reason);

        return newScore;
    }

    @Transactional
    public synchronized int recoverCreditScore(Long userId, int amount, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return -1;
        }

        int oldScore = user.getCreditScore() != null ? user.getCreditScore() : DEFAULT_CREDIT_SCORE;
        int newScore = Math.min(DEFAULT_CREDIT_SCORE, oldScore + amount);

        if (oldScore == newScore) {
            log.info("用户 {} 信用分已达上限，无法继续恢复", userId);
            return oldScore;
        }

        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", userId)
                .set("credit_score", newScore)
                .set("last_credit_change_time", LocalDateTime.now())
                .set("credit_change_reason", reason);
        userMapper.update(null, updateWrapper);

        CreditHistory history = new CreditHistory();
        history.setUserId(userId);
        history.setOldScore(oldScore);
        history.setNewScore(newScore);
        history.setChangeAmount(amount);
        history.setReason(reason);
        creditHistoryMapper.insert(history);

        log.info("用户 {} 信用分恢复: {} → {}, 原因: {}", userId, oldScore, newScore, reason);

        return newScore;
    }

    @Transactional
    public void processAutoFoldAndDeductCredit(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return;
        }

        if (comment.getReportThresholdReached() != null && comment.getReportThresholdReached() == 1) {
            log.info("评论 {} 已处理过自动折叠，跳过", commentId);
            return;
        }

        Integer reportCount = comment.getReportCount();
        if (reportCount == null || reportCount < 3) {
            log.info("评论 {} 举报次数 {} 未达阈值", commentId, reportCount);
            return;
        }

        if (comment.getIsSpoiler() != null && comment.getIsSpoiler() == 1) {
            log.info("评论 {} 已标记为剧透，跳过自动折叠", commentId);
            return;
        }

        UpdateWrapper<Comment> commentUpdate = new UpdateWrapper<>();
        commentUpdate.eq("id", commentId)
                .set("is_auto_folded", 1)
                .set("report_threshold_reached", 1)
                .set("folded_time", LocalDateTime.now());
        commentMapper.update(null, commentUpdate);

        int deduction = reportCount >= 5 ? MULTIPLE_SPOILER_DEDUCTION : SPOILER_REPORT_DEDUCTION;
        deductCreditScore(
                comment.getUserId(),
                deduction,
                "评论被多次举报为恶意剧透且未标记",
                commentId
        );

        log.warn("评论 {} 因 {} 次举报被自动折叠，用户 {} 信用分扣除 {} 分",
                commentId, reportCount, comment.getUserId(), deduction);
    }

    public boolean canPostComment(Long userId) {
        int creditScore = getUserCreditScore(userId);
        return creditScore > 0;
    }

    public String getCreditLevel(Long userId) {
        int score = getUserCreditScore(userId);
        if (score >= 90) return "优秀";
        if (score >= 70) return "良好";
        if (score >= 50) return "一般";
        if (score >= 30) return "较差";
        return "极差";
    }

    public Map<String, Object> getCreditInfo(Long userId) {
        User user = userMapper.selectById(userId);
        Map<String, Object> info = new java.util.HashMap<>();

        int score = DEFAULT_CREDIT_SCORE;
        if (user != null && user.getCreditScore() != null) {
            score = user.getCreditScore();
        }

        info.put("score", score);
        info.put("level", getCreditLevel(userId));
        info.put("canPost", score > 0);
        info.put("lastChangeTime", user != null ? user.getLastCreditChangeTime() : null);
        info.put("lastChangeReason", user != null ? user.getCreditChangeReason() : null);

        return info;
    }
}
