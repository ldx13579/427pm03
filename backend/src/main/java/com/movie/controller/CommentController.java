package com.movie.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.Result;
import com.movie.dto.CommentDTO;
import com.movie.entity.Comment;
import com.movie.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @PostMapping("/add")
    public Result<Comment> addComment(
            @AuthenticationPrincipal Long userId,
            @Validated @RequestBody CommentDTO commentDTO) {
        Comment comment = commentService.addComment(userId, commentDTO);
        return Result.success("发布成功", comment);
    }

    @PutMapping("/update")
    public Result<Comment> updateComment(
            @AuthenticationPrincipal Long userId,
            @Validated @RequestBody CommentDTO commentDTO) {
        Comment comment = commentService.updateComment(userId, commentDTO);
        return Result.success("更新成功", comment);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteComment(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        commentService.deleteComment(userId, id);
        return Result.success();
    }

    @GetMapping("/movie/{movieId}")
    public Result<Page<Comment>> getCommentsByMovie(
            @AuthenticationPrincipal(required = false) Long currentUserId,
            @PathVariable Long movieId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Comment> comments = commentService.getCommentsByMovie(movieId, pageNum, pageSize, currentUserId);
        return Result.success(comments);
    }

    @GetMapping("/my")
    public Result<Page<Comment>> getMyComments(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Comment> comments = commentService.getMyComments(userId, pageNum, pageSize);
        return Result.success(comments);
    }

    @PostMapping("/{id}/toggle-like")
    public Result<Map<String, Object>> toggleLike(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        Map<String, Object> result = commentService.toggleLike(userId, id);
        return Result.success(result);
    }

    @PostMapping("/{id}/like")
    @Deprecated
    public Result<Map<String, Object>> likeComment(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        Map<String, Object> result = commentService.toggleLike(userId, id);
        return Result.success(result);
    }
}
