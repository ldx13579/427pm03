package com.movie.controller;

import com.movie.common.Result;
import com.movie.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/credit")
public class CreditController {

    @Autowired
    private CreditService creditService;

    @GetMapping("/my")
    public Result<Map<String, Object>> getMyCreditInfo(
            @AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return Result.error("请先登录");
        }
        Map<String, Object> info = creditService.getCreditInfo(userId);
        return Result.success(info);
    }

    @GetMapping("/check-post")
    public Result<Boolean> canPostComment(
            @AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return Result.error("请先登录");
        }
        boolean canPost = creditService.canPostComment(userId);
        return Result.success(canPost);
    }

    @PostMapping("/recover")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Integer> recoverCreditScore(
            @RequestParam Long userId,
            @RequestParam int amount,
            @RequestParam String reason) {
        int newScore = creditService.recoverCreditScore(userId, amount, reason);
        return Result.success("信用分已恢复", newScore);
    }
}
