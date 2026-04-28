package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.movie.entity.Comment;
import com.movie.entity.CommentLike;
import com.movie.mapper.CommentLikeMapper;
import com.movie.mapper.CommentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class CommentLikeService {

    @Autowired
    private CommentLikeMapper commentLikeMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Transactional
    public Map<String, Object> toggleLike(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }

        QueryWrapper<CommentLike> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("comment_id", commentId);

        CommentLike existingLike = commentLikeMapper.selectOne(queryWrapper);

        boolean isLiked;

        if (existingLike != null) {
            if (existingLike.getDeleted() == 1) {
                UpdateWrapper<CommentLike> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", existingLike.getId())
                        .set("deleted", 0);
                commentLikeMapper.update(null, updateWrapper);
                isLiked = true;
                log.info("用户 {} 恢复点赞评论 {}", userId, commentId);
            } else {
                UpdateWrapper<CommentLike> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", existingLike.getId())
                        .set("deleted", 1);
                commentLikeMapper.update(null, updateWrapper);
                isLiked = false;
                log.info("用户 {} 取消点赞评论 {}", userId, commentId);
            }
        } else {
            CommentLike newLike = new CommentLike();
            newLike.setUserId(userId);
            newLike.setCommentId(commentId);
            commentLikeMapper.insert(newLike);
            isLiked = true;
            log.info("用户 {} 点赞评论 {}", userId, commentId);
        }

        int likeCount = getLikeCount(commentId);

        Map<String, Object> result = new HashMap<>();
        result.put("liked", isLiked);
        result.put("likeCount", likeCount);
        result.put("commentId", commentId);

        return result;
    }

    public boolean hasLiked(Long userId, Long commentId) {
        int count = commentLikeMapper.countByUserAndComment(userId, commentId);
        return count > 0;
    }

    public int getLikeCount(Long commentId) {
        return commentLikeMapper.countByCommentId(commentId);
    }

    public Map<Long, Integer> getLikeCountsForComments(Long... commentIds) {
        Map<Long, Integer> counts = new HashMap<>();
        if (commentIds == null || commentIds.length == 0) {
            return counts;
        }

        for (Long commentId : commentIds) {
            counts.put(commentId, getLikeCount(commentId));
        }

        return counts;
    }

    public Map<Long, Boolean> getUserLikeStatus(Long userId, Long... commentIds) {
        Map<Long, Boolean> statuses = new HashMap<>();
        if (commentIds == null || commentIds.length == 0 || userId == null) {
            return statuses;
        }

        for (Long commentId : commentIds) {
            statuses.put(commentId, hasLiked(userId, commentId));
        }

        return statuses;
    }
}
