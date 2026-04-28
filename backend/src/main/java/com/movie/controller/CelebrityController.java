package com.movie.controller;

import com.movie.common.Result;
import com.movie.entity.CelebrityInfluence;
import com.movie.service.CelebrityInfluenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/celebrity")
public class CelebrityController {

    @Autowired
    private CelebrityInfluenceService celebrityInfluenceService;

    @GetMapping("/top/directors")
    public Result<List<CelebrityInfluence>> getTopDirectors(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<CelebrityInfluence> list = celebrityInfluenceService.getTopCelebrities("DIRECTOR", limit);
        return Result.success(list);
    }

    @GetMapping("/top/actors")
    public Result<List<CelebrityInfluence>> getTopActors(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<CelebrityInfluence> list = celebrityInfluenceService.getTopCelebrities("ACTOR", limit);
        return Result.success(list);
    }

    @GetMapping("/movie")
    public Result<List<CelebrityInfluence>> getMovieCelebrities(
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actors) {
        List<CelebrityInfluence> list = celebrityInfluenceService.getMovieCelebrities(director, actors);
        return Result.success(list);
    }

    @PostMapping("/refresh")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> refreshInfluence() {
        celebrityInfluenceService.refreshAllInfluence();
        return Result.success("影响力数据已刷新");
    }
}
