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

@RestController
@RequestMapping("/api/admin/movies")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMovieController {

    @Autowired
    private MovieService movieService;

    @GetMapping("/list")
    public Result<Page<Movie>> getMovieList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        Page<Movie> movies = movieService.getAdminMovieList(pageNum, pageSize, keyword, status);
        return Result.success(movies);
    }

    @GetMapping("/{id}")
    public Result<Movie> getMovieById(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        return Result.success(movie);
    }

    @PostMapping("/add")
    public Result<Movie> addMovie(@Validated @RequestBody MovieDTO movieDTO) {
        Movie movie = movieService.addMovie(movieDTO);
        return Result.success("添加成功", movie);
    }

    @PutMapping("/update")
    public Result<Movie> updateMovie(@Validated @RequestBody MovieDTO movieDTO) {
        Movie movie = movieService.updateMovie(movieDTO);
        return Result.success("更新成功", movie);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteMovie(@PathVariable Long id) {
        movieService.deleteMovie(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        movieService.updateStatus(id, status);
        return Result.success();
    }
}
