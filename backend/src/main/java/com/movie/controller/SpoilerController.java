package com.movie.controller;

import com.movie.common.Result;
import com.movie.entity.Comment;
import com.movie.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/spoilers")
public class SpoilerController {

    @Autowired
    private CommentService commentService;

    @PostMapping("/mark/{commentId}")
    public Result<Comment> markAsSpoiler(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long commentId) {
        Comment comment = commentService.markAsSpoiler(userId, commentId);
        return Result.success("已标记为剧透", comment);
    }

    @PostMapping("/unmark/{commentId}")
    public Result<Comment> unmarkAsSpoiler(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long commentId) {
        Comment comment = commentService.unmarkAsSpoiler(userId, commentId);
        return Result.success("已取消剧透标记", comment);
    }

    @PostMapping("/report/{commentId}")
    public Result<Void> reportComment(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long commentId,
            @RequestBody Map<String, String> request) {
        String reason = request.get("reason");
        String description = request.get("description");
        
        if (reason == null || reason.trim().isEmpty()) {
            return Result.error("请选择举报原因");
        }
        
        commentService.reportComment(userId, commentId, reason, description);
        return Result.success("举报已提交，感谢您的反馈");
    }
}
