package com.movie.controller;

import com.movie.entity.Favorite;
import com.movie.entity.Movie;
import com.movie.entity.User;
import com.movie.exception.BusinessException;
import com.movie.service.FavoriteService;
import com.movie.service.MovieService;
import com.movie.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/favorites")
@CrossOrigin(origins = "*", maxAge = 3600)
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @Autowired
    private UserService userService;

    @Autowired
    private MovieService movieService;

    @GetMapping
    public ResponseEntity<List<Favorite>> getMyFavorites(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
        List<Favorite> favorites = favoriteService.getFavoritesByUserId(user.getId());
        return ResponseEntity.ok(favorites);
    }

    @PostMapping("/movie/{movieId}")
    public ResponseEntity<?> addFavorite(
            @PathVariable Long movieId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Movie> movieOpt = movieService.getMovieById(movieId);
        if (!movieOpt.isPresent()) {
            throw BusinessException.notFound("电影不存在");
        }

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));

        Favorite favorite = favoriteService.addFavorite(user, movieOpt.get());
        return ResponseEntity.ok(favorite);
    }

    @DeleteMapping("/movie/{movieId}")
    public ResponseEntity<?> removeFavorite(
            @PathVariable Long movieId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Movie> movieOpt = movieService.getMovieById(movieId);
        if (!movieOpt.isPresent()) {
            throw BusinessException.notFound("电影不存在");
        }

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));

        favoriteService.removeFavorite(user, movieOpt.get());
        Map<String, String> response = new HashMap<>();
        response.put("message", "已取消收藏");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/check/{movieId}")
    public ResponseEntity<?> checkFavorite(
            @PathVariable Long movieId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Optional<Movie> movieOpt = movieService.getMovieById(movieId);
        if (!movieOpt.isPresent()) {
            throw BusinessException.notFound("电影不存在");
        }

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));

        boolean isFavorite = favoriteService.isFavorite(user, movieOpt.get());
        Map<String, Object> response = new HashMap<>();
        response.put("isFavorite", isFavorite);
        return ResponseEntity.ok(response);
    }
}
