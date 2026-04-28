package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.dto.CommentDTO;
import com.movie.entity.Comment;
import com.movie.mapper.CommentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CommentService {

    @Autowired
    private CommentMapper commentMapper;

    @Transactional
    public Comment addComment(Long userId, CommentDTO commentDTO) {
        Comment comment = new Comment();
        BeanUtils.copyProperties(commentDTO, comment);
        comment.setUserId(userId);
        comment.setLikes(0);
        commentMapper.insert(comment);
        return comment;
    }

    @Transactional
    public Comment updateComment(Long userId, CommentDTO commentDTO) {
        Comment existComment = commentMapper.selectById(commentDTO.getId());
        if (existComment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!existComment.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改他人短评");
        }

        existComment.setContent(commentDTO.getContent());
        commentMapper.updateById(existComment);
        return existComment;
    }

    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除他人短评");
        }

        commentMapper.deleteById(commentId);
    }

    public Page<Comment> getCommentsByMovie(Long movieId, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .orderByDesc("likes", "create_time");
        return commentMapper.selectPage(page, queryWrapper);
    }

    public Page<Comment> getMyComments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return commentMapper.selectPage(page, queryWrapper);
    }

    @Transactional
    public void likeComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        comment.setLikes(comment.getLikes() == null ? 1 : comment.getLikes() + 1);
        commentMapper.updateById(comment);
    }
}
