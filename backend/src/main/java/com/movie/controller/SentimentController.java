package com.movie.controller;

import com.movie.common.Result;
import com.movie.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sentiment")
public class SentimentController {

    @Autowired
    private CommentService commentService;

    @GetMapping("/movie/{movieId}/curve")
    public Result<List<Map<String, Object>>> getMovieSentimentCurve(@PathVariable Long movieId) {
        List<Map<String, Object>> curve = commentService.getSentimentCurveByMovie(movieId);
        return Result.success(curve);
    }

    @GetMapping("/movie/{movieId}/stats")
    public Result<Map<String, Object>> getMovieSentimentStats(@PathVariable Long movieId) {
        Map<String, Object> stats = commentService.getSentimentStatsByMovie(movieId);
        return Result.success(stats);
    }

    @GetMapping("/user/curve")
    public Result<List<Map<String, Object>>> getUserSentimentCurve(@AuthenticationPrincipal Long userId) {
        List<Map<String, Object>> curve = commentService.getUserSentimentCurve(userId);
        return Result.success(curve);
    }
}
