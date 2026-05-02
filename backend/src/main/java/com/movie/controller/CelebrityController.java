package com.movie.controller;

import com.movie.common.Result;
import com.movie.entity.CelebrityInfluence;
import com.movie.service.CelebrityInfluenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/celebrity")
public class CelebrityController {

    @Autowired
    private CelebrityInfluenceService celebrityInfluenceService;

    @PostMapping("/refresh-all")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> refreshAllInfluence() {
        celebrityInfluenceService.refreshAllInfluence();
        return Result.success("影人影响力数据已刷新");
    }

    @GetMapping("/top")
    public Result<List<CelebrityInfluence>> getTopCelebrities(
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "10") int limit) {
        List<CelebrityInfluence> celebrities = celebrityInfluenceService.getTopCelebrities(type, limit);
        return Result.success(celebrities);
    }

    @GetMapping("/movie")
    public Result<List<CelebrityInfluence>> getMovieCelebrities(
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actors) {
        List<CelebrityInfluence> celebrities = celebrityInfluenceService.getMovieCelebrities(director, actors);
        return Result.success(celebrities);
    }

    @GetMapping("/detail")
    public Result<Map<String, Object>> getCelebrityDetail(
            @RequestParam String name,
            @RequestParam String type) {
        CelebrityInfluence celebrity = celebrityInfluenceService.getCelebrityDetail(name, type);
        if (celebrity == null) {
            return Result.error("影人不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("celebrity", celebrity);
        result.put("stabilityDescription", celebrity.getStabilityDescription());
        result.put("boxOfficeDescription", celebrity.getBoxOfficeDescription());
        result.put("levelLabel", celebrity.getLevelLabel());
        result.put("levelColor", celebrity.getLevelColor());
        result.put("tagList", celebrity.getTagList());

        return Result.success(result);
    }
}
