package com.movie.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.Result;
import com.movie.dto.UserUpdateDTO;
import com.movie.entity.User;
import com.movie.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/profile")
    public Result<User> getProfile(@AuthenticationPrincipal Long userId) {
        User user = userService.updateUserInfo(userId, new UserUpdateDTO());
        return Result.success(user);
    }

    @PutMapping("/profile")
    public Result<User> updateProfile(
            @AuthenticationPrincipal Long userId,
            @Validated @RequestBody UserUpdateDTO userUpdateDTO) {
        User user = userService.updateUserInfo(userId, userUpdateDTO);
        return Result.success("更新成功", user);
    }

    @GetMapping("/favorites")
    public Result<Page<Map<String, Object>>> getMyFavorites(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Map<String, Object>> favorites = userService.getMyFavorites(userId, pageNum, pageSize);
        return Result.success(favorites);
    }

    @PostMapping("/favorites/{movieId}")
    public Result<Map<String, Object>> toggleFavorite(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long movieId) {
        userService.toggleFavorite(userId, movieId);
        boolean isFavorite = userService.isFavorite(userId, movieId);
        Map<String, Object> result = new HashMap<>();
        result.put("isFavorite", isFavorite);
        return Result.success(isFavorite ? "已收藏" : "已取消收藏", result);
    }

    @GetMapping("/favorites/check/{movieId}")
    public Result<Map<String, Object>> checkFavorite(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long movieId) {
        boolean isFavorite = userService.isFavorite(userId, movieId);
        Map<String, Object> result = new HashMap<>();
        result.put("isFavorite", isFavorite);
        return Result.success(result);
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> getUserStats(@AuthenticationPrincipal Long userId) {
        Map<String, Object> stats = userService.getUserStats(userId);
        return Result.success(stats);
    }
}
