package com.movie.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.Result;
import com.movie.dto.RatingDTO;
import com.movie.entity.Rating;
import com.movie.service.RatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    @Autowired
    private RatingService ratingService;

    @PostMapping("/submit")
    public Result<Rating> submitRating(
            @AuthenticationPrincipal Long userId,
            @Validated @RequestBody RatingDTO ratingDTO) {
        Rating rating = ratingService.addOrUpdateRating(userId, ratingDTO);
        return Result.success("评分成功", rating);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteRating(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        ratingService.deleteRating(userId, id);
        return Result.success();
    }

    @GetMapping("/my")
    public Result<Page<Rating>> getMyRatings(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Rating> ratings = ratingService.getMyRatings(userId, pageNum, pageSize);
        return Result.success(ratings);
    }

    @GetMapping("/movie/{movieId}")
    public Result<Rating> getMyRatingByMovie(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long movieId) {
        Rating rating = ratingService.getMyRating(userId, movieId);
        return Result.success(rating);
    }
}
