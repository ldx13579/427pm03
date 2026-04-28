package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.dto.RatingDTO;
import com.movie.entity.Movie;
import com.movie.entity.Rating;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.RatingMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Slf4j
@Service
public class RatingService {

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Transactional
    public Rating addOrUpdateRating(Long userId, RatingDTO ratingDTO) {
        Movie movie = movieMapper.selectById(ratingDTO.getMovieId());
        if (movie == null) {
            throw new RuntimeException("电影不存在，无法评分");
        }

        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("movie_id", ratingDTO.getMovieId());
        Rating existRating = ratingMapper.selectOne(queryWrapper);

        Rating rating;
        if (existRating != null) {
            rating = existRating;
            rating.setScore(ratingDTO.getScore());
            ratingMapper.updateById(rating);
        } else {
            rating = new Rating();
            BeanUtils.copyProperties(ratingDTO, rating);
            rating.setUserId(userId);
            ratingMapper.insert(rating);
        }

        updateMovieRating(ratingDTO.getMovieId());

        return rating;
    }

    @Transactional
    public void deleteRating(Long userId, Long ratingId) {
        Rating rating = ratingMapper.selectById(ratingId);
        if (rating == null) {
            throw new RuntimeException("评分不存在");
        }
        if (!rating.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除他人评分");
        }

        Long movieId = rating.getMovieId();
        ratingMapper.deleteById(ratingId);
        updateMovieRating(movieId);
    }

    public Rating getMyRating(Long userId, Long movieId) {
        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("movie_id", movieId);
        return ratingMapper.selectOne(queryWrapper);
    }

    public Page<Rating> getMyRatings(Long userId, Integer pageNum, Integer pageSize) {
        Page<Rating> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return ratingMapper.selectPage(page, queryWrapper);
    }

    private void updateMovieRating(Long movieId) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            return;
        }

        Map<String, Object> stats = ratingMapper.selectRatingStatsByMovieId(movieId);

        if (stats == null || stats.get("count") == null) {
            movie.setAvgRating(BigDecimal.ZERO);
            movie.setRatingCount(0);
        } else {
            Long count = ((Number) stats.get("count")).longValue();
            if (count == 0) {
                movie.setAvgRating(BigDecimal.ZERO);
                movie.setRatingCount(0);
            } else {
                Object avgScoreObj = stats.get("avgScore");
                BigDecimal avgRating;
                if (avgScoreObj == null) {
                    avgRating = BigDecimal.ZERO;
                } else if (avgScoreObj instanceof BigDecimal) {
                    avgRating = (BigDecimal) avgScoreObj;
                } else {
                    avgRating = BigDecimal.valueOf(((Number) avgScoreObj).doubleValue());
                }
                movie.setAvgRating(avgRating.setScale(1, RoundingMode.HALF_UP));
                movie.setRatingCount(count.intValue());
            }
        }

        movieMapper.updateById(movie);
    }
}
