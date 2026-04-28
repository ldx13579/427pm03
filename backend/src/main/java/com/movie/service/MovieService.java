package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.dto.MovieDTO;
import com.movie.entity.Movie;
import com.movie.mapper.MovieMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class MovieService {

    @Autowired
    private MovieMapper movieMapper;

    @Transactional
    public Movie addMovie(MovieDTO movieDTO) {
        Movie movie = new Movie();
        BeanUtils.copyProperties(movieDTO, movie);
        movie.setStatus(1);
        movieMapper.insert(movie);
        return movie;
    }

    @Transactional
    public Movie updateMovie(MovieDTO movieDTO) {
        Movie existMovie = movieMapper.selectById(movieDTO.getId());
        if (existMovie == null) {
            throw new RuntimeException("电影不存在");
        }

        BeanUtils.copyProperties(movieDTO, existMovie);
        movieMapper.updateById(existMovie);
        return existMovie;
    }

    @Transactional
    public void deleteMovie(Long id) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new RuntimeException("电影不存在");
        }
        movieMapper.deleteById(id);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new RuntimeException("电影不存在");
        }
        movie.setStatus(status);
        movieMapper.updateById(movie);
    }

    public Movie getMovieById(Long id) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new RuntimeException("电影不存在");
        }
        
        movie.setViewCount(movie.getViewCount() == null ? 1 : movie.getViewCount() + 1);
        movieMapper.updateById(movie);
        
        return movie;
    }

    public Page<Movie> getMovieList(Integer pageNum, Integer pageSize,
                                      String keyword, String genre, String region,
                                      String sortBy, String sortOrder) {
        Page<Movie> page = new Page<>(pageNum, pageSize);

        QueryWrapper<Movie> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1);

        if (StringUtils.hasText(keyword)) {
            queryWrapper.and(w -> w
                    .like("title", keyword)
                    .or().like("director", keyword)
                    .or().like("actors", keyword)
            );
        }

        if (StringUtils.hasText(genre)) {
            queryWrapper.like("genre", genre);
        }

        if (StringUtils.hasText(region)) {
            queryWrapper.like("region", region);
        }

        if (StringUtils.hasText(sortBy)) {
            boolean isAsc = "asc".equalsIgnoreCase(sortOrder);
            switch (sortBy) {
                case "rating":
                    queryWrapper.orderBy(true, isAsc, "avg_rating");
                    break;
                case "releaseDate":
                    queryWrapper.orderBy(true, isAsc, "release_date");
                    break;
                case "viewCount":
                    queryWrapper.orderBy(true, isAsc, "view_count");
                    break;
                case "ratingCount":
                    queryWrapper.orderBy(true, isAsc, "rating_count");
                    break;
                default:
                    queryWrapper.orderByDesc("create_time");
            }
        } else {
            queryWrapper.orderByDesc("create_time");
        }

        return movieMapper.selectPage(page, queryWrapper);
    }

    public Page<Movie> getAdminMovieList(Integer pageNum, Integer pageSize,
                                           String keyword, Integer status) {
        Page<Movie> page = new Page<>(pageNum, pageSize);

        QueryWrapper<Movie> queryWrapper = new QueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            queryWrapper.and(w -> w
                    .like("title", keyword)
                    .or().like("director", keyword)
            );
        }

        if (status != null) {
            queryWrapper.eq("status", status);
        }

        queryWrapper.orderByDesc("create_time");

        return movieMapper.selectPage(page, queryWrapper);
    }

    public List<Map<String, Object>> getRatingDistribution(Long movieId) {
        return movieMapper.selectRatingDistribution(movieId);
    }

    public List<Movie> getTopMovies(Integer limit) {
        return movieMapper.selectTopMovies(limit);
    }
}
