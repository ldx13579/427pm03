package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.AnomalyRecord;
import com.movie.entity.Movie;
import com.movie.entity.Rating;
import com.movie.mapper.AnomalyRecordMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.RatingMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class AnomalyDetectionService {

    private static final int RAPID_RATING_MINUTES = 30;
    private static final int RAPID_RATING_THRESHOLD = 3;
    private static final double EXTREME_RATING_RATIO_THRESHOLD = 0.6;
    private static final int MIN_RATINGS_FOR_ANALYSIS = 20;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private AnomalyRecordMapper anomalyRecordMapper;

    @Transactional
    public void detectAndProcessAnomalies(Long movieId) {
        log.info("开始检测电影 {} 的异常评分", movieId);
        
        detectRapidRatings(movieId);
        detectExtremeRatings(movieId);
        recalculateTrustRating(movieId);
        
        log.info("完成电影 {} 的异常评分检测", movieId);
    }

    private void detectRapidRatings(Long movieId) {
        LocalDateTime thresholdTime = LocalDateTime.now().minusMinutes(RAPID_RATING_MINUTES);
        
        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .ge("create_time", thresholdTime)
                .orderByAsc("create_time");
        
        List<Rating> recentRatings = ratingMapper.selectList(queryWrapper);
        
        if (recentRatings.size() < RAPID_RATING_THRESHOLD) {
            return;
        }

        Map<Long, List<Rating>> userRatings = new HashMap<>();
        for (Rating rating : recentRatings) {
            userRatings.computeIfAbsent(rating.getUserId(), k -> new ArrayList<>()).add(rating);
        }

        for (Map.Entry<Long, List<Rating>> entry : userRatings.entrySet()) {
            List<Rating> ratings = entry.getValue();
            
            if (ratings.size() >= RAPID_RATING_THRESHOLD) {
                boolean allSameScore = ratings.stream()
                        .map(Rating::getScore)
                        .distinct()
                        .count() == 1;
                
                if (allSameScore) {
                    Integer score = ratings.get(0).getScore();
                    if (score == 1 || score == 10) {
                        for (Rating rating : ratings) {
                            markAsAnomalous(rating, "RAPID_BATCH", "短时间内批量" + (score == 1 ? "1分" : "10分") + "评分");
                        }
                    }
                }
            }
        }
    }

    private void detectExtremeRatings(Long movieId) {
        List<Map<String, Object>> extremeStats = anomalyRecordMapper.countExtremeRatings(movieId);
        
        if (extremeStats == null || extremeStats.isEmpty()) {
            return;
        }

        int oneCount = 0;
        int tenCount = 0;
        
        for (Map<String, Object> stat : extremeStats) {
            Integer score = ((Number) stat.get("score")).intValue();
            Long count = ((Number) stat.get("cnt")).longValue();
            
            if (score == 1) {
                oneCount = count.intValue();
            } else if (score == 10) {
                tenCount = count.intValue();
            }
        }

        QueryWrapper<Rating> totalQuery = new QueryWrapper<>();
        totalQuery.eq("movie_id", movieId)
                .ne("is_anomalous", 1);
        int totalNormal = ratingMapper.selectCount(totalQuery).intValue();

        if (totalNormal < MIN_RATINGS_FOR_ANALYSIS) {
            return;
        }

        double oneRatio = (double) oneCount / totalNormal;
        double tenRatio = (double) tenCount / totalNormal;

        if (oneRatio > EXTREME_RATING_RATIO_THRESHOLD) {
            QueryWrapper<Rating> oneQuery = new QueryWrapper<>();
            oneQuery.eq("movie_id", movieId)
                    .eq("score", 1)
                    .ne("is_anomalous", 1);
            List<Rating> oneRatings = ratingMapper.selectList(oneQuery);
            
            for (Rating rating : oneRatings) {
                markAsAnomalous(rating, "EXTREME_ONE", "1分比例异常高，可能为恶意刷低评分");
            }
        }

        if (tenRatio > EXTREME_RATING_RATIO_THRESHOLD) {
            QueryWrapper<Rating> tenQuery = new QueryWrapper<>();
            tenQuery.eq("movie_id", movieId)
                    .eq("score", 10)
                    .ne("is_anomalous", 1);
            List<Rating> tenRatings = ratingMapper.selectList(tenQuery);
            
            for (Rating rating : tenRatings) {
                markAsAnomalous(rating, "EXTREME_TEN", "10分比例异常高，可能为恶意刷高评分");
            }
        }
    }

    private void markAsAnomalous(Rating rating, String type, String reason) {
        if (rating.getIsAnomalous() != null && rating.getIsAnomalous() == 1) {
            return;
        }

        rating.setIsAnomalous(1);
        rating.setWeight(BigDecimal.ZERO);
        rating.setFilterReason(reason);
        ratingMapper.updateById(rating);

        AnomalyRecord record = new AnomalyRecord();
        record.setMovieId(rating.getMovieId());
        record.setUserId(rating.getUserId());
        record.setRatingId(rating.getId());
        record.setAnomalyType(type);
        record.setScore(rating.getScore());
        record.setNewWeight(BigDecimal.ZERO);
        record.setReason(reason);
        record.setDetectedTime(LocalDateTime.now());
        anomalyRecordMapper.insert(record);

        log.warn("标记异常评分: ratingId={}, userId={}, movieId={}, type={}, reason={}",
                rating.getId(), rating.getUserId(), rating.getMovieId(), type, reason);
    }

    @Transactional
    public void recalculateTrustRating(Long movieId) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            return;
        }

        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .ne("is_anomalous", 1);
        
        List<Rating> normalRatings = ratingMapper.selectList(queryWrapper);

        if (normalRatings.isEmpty()) {
            movie.setTrustRating(BigDecimal.ZERO);
            movie.setTrustRatingCount(0);
        } else {
            double sum = normalRatings.stream()
                    .mapToInt(Rating::getScore)
                    .sum();
            
            double avg = sum / normalRatings.size();
            movie.setTrustRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
            movie.setTrustRatingCount(normalRatings.size());
        }

        movieMapper.updateById(movie);
    }

    public Map<String, Object> getTrustRatingInfo(Long movieId) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            return null;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("trustRating", movie.getTrustRating());
        result.put("trustRatingCount", movie.getTrustRatingCount());
        result.put("originalAvgRating", movie.getAvgRating());
        result.put("originalRatingCount", movie.getRatingCount());

        QueryWrapper<AnomalyRecord> anomalyQuery = new QueryWrapper<>();
        anomalyQuery.eq("movie_id", movieId);
        int anomalyCount = anomalyRecordMapper.selectCount(anomalyQuery).intValue();
        result.put("anomalyCount", anomalyCount);

        result.put("hasFiltered", anomalyCount > 0);
        result.put("diff", movie.getTrustRating() != null && movie.getAvgRating() != null
                ? movie.getTrustRating().subtract(movie.getAvgRating())
                : BigDecimal.ZERO);

        return result;
    }
}
