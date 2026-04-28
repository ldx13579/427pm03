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

@Slf4j
@Service
public class CommentLikeService {

    @Autowired
    private CommentLikeMapper commentLikeMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Transactional
    public boolean toggleLike(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }

        QueryWrapper<CommentLike> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("comment_id", commentId);

        CommentLike existingLike = commentLikeMapper.selectOne(queryWrapper);

        if (existingLike != null) {
            if (existingLike.getDeleted() == 1) {
                UpdateWrapper<CommentLike> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", existingLike.getId())
                        .set("deleted", 0);
                commentLikeMapper.update(null, updateWrapper);
                incrementCommentLikeCount(commentId);
                log.info("用户 {} 取消取消点赞评论 {}", userId, commentId);
                return true;
            } else {
                UpdateWrapper<CommentLike> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", existingLike.getId())
                        .set("deleted", 1);
                commentLikeMapper.update(null, updateWrapper);
                decrementCommentLikeCount(commentId);
                log.info("用户 {} 取消点赞评论 {}", userId, commentId);
                return false;
            }
        } else {
            CommentLike newLike = new CommentLike();
            newLike.setUserId(userId);
            newLike.setCommentId(commentId);
            commentLikeMapper.insert(newLike);
            incrementCommentLikeCount(commentId);
            log.info("用户 {} 点赞评论 {}", userId, commentId);
            return true;
        }
    }

    public boolean hasLiked(Long userId, Long commentId) {
        int count = commentLikeMapper.countByUserAndComment(userId, commentId);
        return count > 0;
    }

    public int getLikeCount(Long commentId) {
        return commentLikeMapper.countByCommentId(commentId);
    }

    private void incrementCommentLikeCount(Long commentId) {
        UpdateWrapper<Comment> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", commentId)
                .setSql("likes = likes + 1");
        commentMapper.update(null, updateWrapper);
    }

    private void decrementCommentLikeCount(Long commentId) {
        UpdateWrapper<Comment> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", commentId)
                .gt("likes", 0)
                .setSql("likes = likes - 1");
        commentMapper.update(null, updateWrapper);
    }
}
