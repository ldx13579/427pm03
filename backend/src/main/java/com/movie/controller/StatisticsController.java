package com.movie.controller;

import com.movie.common.Result;
import com.movie.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/statistics")
@PreAuthorize("hasRole('ADMIN')")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        Map<String, Object> overview = statisticsService.getOverviewStatistics();
        return Result.success(overview);
    }

    @GetMapping("/rating-distribution")
    public Result<List<Map<String, Object>>> getRatingDistribution() {
        List<Map<String, Object>> distribution = statisticsService.getRatingDistribution();
        return Result.success(distribution);
    }

    @GetMapping("/top-movies")
    public Result<List<Map<String, Object>>> getTopMovies(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Map<String, Object>> movies = statisticsService.getTopMovies(limit);
        return Result.success(movies);
    }

    @GetMapping("/genre-stats")
    public Result<List<Map<String, Object>>> getGenreStatistics() {
        List<Map<String, Object>> stats = statisticsService.getGenreStatistics();
        return Result.success(stats);
    }

    @GetMapping("/region-stats")
    public Result<List<Map<String, Object>>> getRegionStatistics() {
        List<Map<String, Object>> stats = statisticsService.getRegionStatistics();
        return Result.success(stats);
    }
}
