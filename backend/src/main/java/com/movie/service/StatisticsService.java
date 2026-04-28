package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.Comment;
import com.movie.entity.Movie;
import com.movie.entity.Rating;
import com.movie.entity.User;
import com.movie.mapper.CommentMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.RatingMapper;
import com.movie.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Slf4j
@Service
public class StatisticsService {

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private UserMapper userMapper;

    public Map<String, Object> getOverviewStatistics() {
        Map<String, Object> stats = new HashMap<>();

        QueryWrapper<Movie> movieQuery = new QueryWrapper<>();
        movieQuery.eq("status", 1);
        stats.put("movieCount", movieMapper.selectCount(movieQuery));

        QueryWrapper<Rating> ratingQuery = new QueryWrapper<>();
        stats.put("ratingCount", ratingMapper.selectCount(ratingQuery));

        QueryWrapper<Comment> commentQuery = new QueryWrapper<>();
        stats.put("commentCount", commentMapper.selectCount(commentQuery));

        QueryWrapper<User> userQuery = new QueryWrapper<>();
        stats.put("userCount", userMapper.selectCount(userQuery));

        List<Rating> allRatings = ratingMapper.selectList(ratingQuery);
        if (!allRatings.isEmpty()) {
            double avgRating = allRatings.stream()
                    .mapToInt(Rating::getScore)
                    .average()
                    .orElse(0.0);
            stats.put("overallAvgRating", BigDecimal.valueOf(avgRating).setScale(1, RoundingMode.HALF_UP));
        } else {
            stats.put("overallAvgRating", BigDecimal.ZERO);
        }

        return stats;
    }

    public List<Map<String, Object>> getRatingDistribution() {
        List<Map<String, Object>> rawData = ratingMapper.selectOverallRatingDistribution();
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int i = 1; i <= 10; i++) {
            distribution.put(i, 0L);
        }

        for (Map<String, Object> row : rawData) {
            Integer score = ((Number) row.get("score")).intValue();
            Long count = ((Number) row.get("count")).longValue();
            distribution.put(score, count);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        distribution.forEach((score, count) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("score", score);
            item.put("count", count);
            result.add(item);
        });

        return result;
    }

    public List<Map<String, Object>> getTopMovies(Integer limit) {
        List<Movie> movies = movieMapper.selectTopMovies(limit);
        return movies.stream()
                .map(movie -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", movie.getId());
                    map.put("title", movie.getTitle());
                    map.put("poster", movie.getPoster());
                    map.put("avgRating", movie.getAvgRating());
                    map.put("ratingCount", movie.getRatingCount());
                    map.put("viewCount", movie.getViewCount());
                    return map;
                })
                .toList();
    }

    public List<Map<String, Object>> getGenreStatistics() {
        QueryWrapper<Movie> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1);
        List<Movie> movies = movieMapper.selectList(queryWrapper);

        Map<String, Integer> genreCount = new HashMap<>();
        for (Movie movie : movies) {
            if (movie.getGenre() != null && !movie.getGenre().isEmpty()) {
                String[] genres = movie.getGenre().split(",");
                for (String genre : genres) {
                    String trimmed = genre.trim();
                    if (!trimmed.isEmpty()) {
                        genreCount.put(trimmed, genreCount.getOrDefault(trimmed, 0) + 1);
                    }
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        genreCount.forEach((genre, count) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("genre", genre);
            item.put("count", count);
            result.add(item);
        });

        result.sort((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")));
        return result;
    }

    public List<Map<String, Object>> getRegionStatistics() {
        QueryWrapper<Movie> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1);
        queryWrapper.select("region", "COUNT(*) as count");
        queryWrapper.groupBy("region");
        queryWrapper.orderByDesc("count");

        List<Movie> movies = movieMapper.selectList(queryWrapper);
        Map<String, Integer> regionCount = new HashMap<>();

        for (Movie movie : movies) {
            String region = movie.getRegion();
            if (region != null && !region.isEmpty()) {
                String[] regions = region.split(",");
                for (String r : regions) {
                    String trimmed = r.trim();
                    if (!trimmed.isEmpty()) {
                        regionCount.put(trimmed, regionCount.getOrDefault(trimmed, 0) + 1);
                    }
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        regionCount.forEach((region, count) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("region", region);
            item.put("count", count);
            result.add(item);
        });

        result.sort((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")));
        return result;
    }
}
