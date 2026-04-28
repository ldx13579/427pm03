package com.movie.controller;

import com.movie.common.Result;
import com.movie.service.AdvancedAnomalyDetectionService;
import com.movie.service.AnomalyDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/trust-rating")
public class TrustRatingController {

    @Autowired
    private AnomalyDetectionService anomalyDetectionService;

    @Autowired
    private AdvancedAnomalyDetectionService advancedAnomalyDetectionService;

    @GetMapping("/movie/{movieId}")
    public Result<Map<String, Object>> getTrustRatingInfo(@PathVariable Long movieId) {
        Map<String, Object> info = anomalyDetectionService.getTrustRatingInfo(movieId);
        if (info == null) {
            return Result.error("电影不存在");
        }
        return Result.success(info);
    }

    @PostMapping("/detect/{movieId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> detectAnomalies(@PathVariable Long movieId) {
        anomalyDetectionService.detectAndProcessAnomalies(movieId);
        return Result.success("异常检测已完成");
    }

    @PostMapping("/detect-advanced/{movieId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> detectAdvancedAnomalies(@PathVariable Long movieId) {
        advancedAnomalyDetectionService.detectAndProcessAdvancedAnomalies(movieId);
        return Result.success("高级异常检测已完成");
    }

    @PostMapping("/refresh-baselines")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> refreshBaselines() {
        advancedAnomalyDetectionService.refreshGenreBaselines();
        return Result.success("类型评分基线已刷新");
    }

    @PostMapping("/calibrate-user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> calibrateUserPattern(@PathVariable Long userId) {
        advancedAnomalyDetectionService.calibrateUserRatingPattern(userId);
        return Result.success("用户评分模式已校准");
    }
}
