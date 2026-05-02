package com.movie.controller;

import com.movie.common.Result;
import com.movie.service.SentimentCurveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sentiment-curve")
public class SentimentCurveController {

    @Autowired
    private SentimentCurveService sentimentCurveService;

    @GetMapping("/user")
    public Result<Map<String, Object>> getUserEmotionCurve(
            @AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return Result.error("请先登录");
        }
        Map<String, Object> curve = sentimentCurveService.getUserEmotionCurve(userId);
        return Result.success(curve);
    }

    @GetMapping("/movie/{movieId}/average")
    public Result<Map<String, Object>> getMovieAverageEmotionCurve(
            @PathVariable Long movieId) {
        Map<String, Object> curve = sentimentCurveService.getMovieAverageEmotionCurve(movieId);
        return Result.success(curve);
    }

    @GetMapping("/movie/{movieId}/combined")
    public Result<Map<String, Object>> getCombinedEmotionCurve(
            @PathVariable Long movieId,
            @AuthenticationPrincipal(required = false) Long userId) {
        Map<String, Object> curve = sentimentCurveService.getCombinedEmotionCurve(movieId, userId);
        return Result.success(curve);
    }
}
