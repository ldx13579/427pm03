package com.movie.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.Result;
import com.movie.dto.MovieDTO;
import com.movie.entity.Movie;
import com.movie.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    @Autowired
    private MovieService movieService;

    @GetMapping("/list")
    public Result<Page<Movie>> getMovieList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortOrder) {
        Page<Movie> movies = movieService.getMovieList(pageNum, pageSize, keyword, genre, region, sortBy, sortOrder);
        return Result.success(movies);
    }

    @GetMapping("/detail/{id}")
    public Result<Movie> getMovieDetail(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        return Result.success(movie);
    }

    @GetMapping("/top")
    public Result<List<Movie>> getTopMovies(@RequestParam(defaultValue = "10") Integer limit) {
        List<Movie> movies = movieService.getTopMovies(limit);
        return Result.success(movies);
    }

    @GetMapping("/{id}/rating-distribution")
    public Result<List<Map<String, Object>>> getRatingDistribution(@PathVariable Long id) {
        List<Map<String, Object>> distribution = movieService.getRatingDistribution(id);
        return Result.success(distribution);
    }
}
