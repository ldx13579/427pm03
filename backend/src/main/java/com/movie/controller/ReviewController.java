package com.movie.controller;

import com.movie.dto.ReviewRequest;
import com.movie.entity.Movie;
import com.movie.entity.Review;
import com.movie.entity.User;
import com.movie.exception.BusinessException;
import com.movie.service.MovieService;
import com.movie.service.ReviewService;
import com.movie.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private UserService userService;

    @Autowired
    private MovieService movieService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Review>> getReviewsByUserId(@PathVariable Long userId) {
        List<Review> reviews = reviewService.getReviewsByUserId(userId);
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/movie/{movieId}")
    public ResponseEntity<List<Review>> getReviewsByMovieId(@PathVariable Long movieId) {
        if (!movieService.getMovieById(movieId).isPresent()) {
            throw BusinessException.notFound("电影不存在");
        }
        List<Review> reviews = reviewService.getReviewsByMovieId(movieId);
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getReviewById(@PathVariable Long id) {
        Optional<Review> review = reviewService.getReviewById(id);
        if (review.isPresent()) {
            return ResponseEntity.ok(review.get());
        } else {
            throw BusinessException.notFound("评论不存在");
        }
    }

    @PostMapping("/movie/{movieId}")
    public ResponseEntity<?> createReview(
            @PathVariable Long movieId,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Movie> movieOpt = movieService.getMovieById(movieId);
        if (!movieOpt.isPresent()) {
            throw BusinessException.notFound("电影不存在");
        }

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));

        Review review = reviewService.createReview(user, movieOpt.get(), request);
        return ResponseEntity.ok(review);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateReview(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Review> reviewOpt = reviewService.getReviewById(id);
        if (!reviewOpt.isPresent()) {
            throw BusinessException.notFound("评论不存在");
        }

        Review review = reviewOpt.get();
        if (!review.getUser().getUsername().equals(userDetails.getUsername())) {
            throw BusinessException.forbidden("无权限修改此评论");
        }

        Review updatedReview = reviewService.updateReview(id, request);
        return ResponseEntity.ok(updatedReview);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteReview(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Review> reviewOpt = reviewService.getReviewById(id);
        if (!reviewOpt.isPresent()) {
            throw BusinessException.notFound("评论不存在");
        }

        Review review = reviewOpt.get();
        if (!review.getUser().getUsername().equals(userDetails.getUsername())) {
            throw BusinessException.forbidden("无权限删除此评论");
        }

        reviewService.deleteReview(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "删除成功");
        return ResponseEntity.ok(response);
    }
}
