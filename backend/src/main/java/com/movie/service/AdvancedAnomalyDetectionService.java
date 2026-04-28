package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.GenreRatingBaseline;
import com.movie.entity.Movie;
import com.movie.entity.Rating;
import com.movie.entity.UserRatingPattern;
import com.movie.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class AdvancedAnomalyDetectionService {

    private static final int SLIDING_WINDOW_MINUTES = 60;
    private static final int MIN_RATINGS_FOR_PATTERN = 10;
    private static final double ABNORMAL_RATIO_MULTIPLIER = 2.5;
    private static final int RATING_FREQUENCY_BASELINE = 2;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private AnomalyRecordMapper anomalyRecordMapper;

    @Autowired
    private UserRatingPatternMapper userRatingPatternMapper;

    @Autowired
    private GenreRatingBaselineMapper genreRatingBaselineMapper;

    @Transactional
    public void detectAndProcessAdvancedAnomalies(Long movieId) {
        log.info("开始高级异常检测 - 电影: {}", movieId);

        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            log.warn("电影不存在: {}", movieId);
            return;
        }

        detectSlidingWindowRapidRatings(movieId);

        detectAgainstGenreBaseline(movieId, movie.getGenre());

        recalculateTrustRating(movieId);

        log.info("完成高级异常检测 - 电影: {}", movieId);
    }

    private void detectSlidingWindowRapidRatings(Long movieId) {
        LocalDateTime startTime = LocalDateTime.now().minusHours(24);

        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .ge("create_time", startTime)
                .ne("is_anomalous", 1)
                .orderByAsc("create_time");

        List<Rating> ratings = ratingMapper.selectList(queryWrapper);

        if (ratings.size() < 3) {
            return;
        }

        Map<Long, List<Rating>> userRatingsMap = new HashMap<>();
        for (Rating rating : ratings) {
            userRatingsMap.computeIfAbsent(rating.getUserId(), k -> new ArrayList<>()).add(rating);
        }

        for (Map.Entry<Long, List<Rating>> entry : userRatingsMap.entrySet()) {
            Long userId = entry.getKey();
            List<Rating> userRatings = entry.getValue();

            if (userRatings.size() < 3) {
                continue;
            }

            UserRatingPattern pattern = getUserRatingPattern(userId);

            for (int i = 0; i < userRatings.size(); i++) {
                LocalDateTime windowStart = userRatings.get(i).getCreateTime();
                LocalDateTime windowEnd = windowStart.plusMinutes(SLIDING_WINDOW_MINUTES);

                List<Rating> windowRatings = new ArrayList<>();
                for (int j = i; j < userRatings.size(); j++) {
                    if (userRatings.get(j).getCreateTime().isBefore(windowEnd) ||
                            userRatings.get(j).getCreateTime().isEqual(windowEnd)) {
                        windowRatings.add(userRatings.get(j));
                    } else {
                        break;
                    }
                }

                if (windowRatings.size() >= 3) {
                    boolean isAbnormal = analyzeWindowPattern(windowRatings, pattern);
                    if (isAbnormal) {
                        for (Rating rating : windowRatings) {
                            markAsAnomalous(rating, "SLIDING_WINDOW_RAPID",
                                    "滑动时间窗口(" + SLIDING_WINDOW_MINUTES + "分钟)内快速连续评分");
                        }
                    }
                }
            }
        }
    }

    private boolean analyzeWindowPattern(List<Rating> windowRatings, UserRatingPattern pattern) {
        if (windowRatings.size() < 3) {
            return false;
        }

        long distinctScores = windowRatings.stream()
                .map(Rating::getScore)
                .distinct()
                .count();

        boolean allSameScore = distinctScores == 1;
        if (!allSameScore) {
            return false;
        }

        int score = windowRatings.get(0).getScore();
        boolean isExtreme = (score == 1 || score == 10);

        if (!isExtreme) {
            return false;
        }

        LocalDateTime firstTime = windowRatings.get(0).getCreateTime();
        LocalDateTime lastTime = windowRatings.get(windowRatings.size() - 1).getCreateTime();
        long minutesBetween = Duration.between(firstTime, lastTime).toMinutes();

        if (minutesBetween < 5) {
            log.info("检测到极短时间内连续评分: {}分钟内 {}条评分", minutesBetween, windowRatings.size());
            return true;
        }

        if (pattern != null && pattern.getTotalRatings() >= MIN_RATINGS_FOR_PATTERN) {
            BigDecimal avgDaily = pattern.getAvgDailyRatings();
            if (avgDaily != null && avgDaily.doubleValue() > 0) {
                double currentFrequency = (double) windowRatings.size() / (SLIDING_WINDOW_MINUTES / 60.0);
                double baselineDaily = avgDaily.doubleValue();

                if (currentFrequency > baselineDaily * ABNORMAL_RATIO_MULTIPLIER) {
                    log.info("评分频率异常: 当前{}条/小时, 基准{}条/天, 倍数{}",
                            currentFrequency, baselineDaily, ABNORMAL_RATIO_MULTIPLIER);
                    return true;
                }
            }
        } else {
            if (windowRatings.size() >= 5) {
                log.info("新用户异常检测: 小时内{}条极端评分", windowRatings.size());
                return true;
            }
        }

        return false;
    }

    private void detectAgainstGenreBaseline(Long movieId, String genre) {
        if (genre == null || genre.isEmpty()) {
            log.info("电影类型为空，跳过基线检测");
            return;
        }

        GenreRatingBaseline baseline = genreRatingBaselineMapper.findByGenre(genre);
        if (baseline == null) {
            log.info("类型 {} 无基线数据，跳过检测", genre);
            return;
        }

        QueryWrapper<Rating> totalQuery = new QueryWrapper<>();
        totalQuery.eq("movie_id", movieId)
                .ne("is_anomalous", 1);
        int totalCount = ratingMapper.selectCount(totalQuery).intValue();

        if (totalCount < 20) {
            log.info("评分数量不足，跳过基线检测: {}", totalCount);
            return;
        }

        QueryWrapper<Rating> oneQuery = new QueryWrapper<>();
        oneQuery.eq("movie_id", movieId)
                .eq("score", 1)
                .ne("is_anomalous", 1);
        int oneCount = ratingMapper.selectCount(oneQuery).intValue();

        QueryWrapper<Rating> tenQuery = new QueryWrapper<>();
        tenQuery.eq("movie_id", movieId)
                .eq("score", 10)
                .ne("is_anomalous", 1);
        int tenCount = ratingMapper.selectCount(tenQuery).intValue();

        double oneRatio = (double) oneCount / totalCount;
        double tenRatio = (double) tenCount / totalCount;

        double avgOneRatio = baseline.getAvgExtremeOneRatio() != null
                ? baseline.getAvgExtremeOneRatio().doubleValue() : 0.05;
        double avgTenRatio = baseline.getAvgExtremeTenRatio() != null
                ? baseline.getAvgExtremeTenRatio().doubleValue() : 0.10;
        double stdOne = baseline.getExtremeOneRatioStd() != null
                ? baseline.getExtremeOneRatioStd().doubleValue() : 0.03;
        double stdTen = baseline.getExtremeTenRatioStd() != null
                ? baseline.getExtremeTenRatioStd().doubleValue() : 0.05;

        double multiplier = baseline.getAnomalyThresholdMultiplier() != null
                ? baseline.getAnomalyThresholdMultiplier().doubleValue() : 2.0;

        double oneThreshold = avgOneRatio + multiplier * stdOne;
        double tenThreshold = avgTenRatio + multiplier * stdTen;

        log.info("基线检测 - 电影: {}, 类型: {}", movieId, genre);
        log.info("1分比例: 当前={}, 阈值={}", oneRatio, oneThreshold);
        log.info("10分比例: 当前={}, 阈值={}", tenRatio, tenThreshold);

        if (oneRatio > oneThreshold) {
            log.warn("1分比例偏离基线: {} > {}", oneRatio, oneThreshold);
            processExtremeRatingsDeviation(movieId, 1, oneRatio - avgOneRatio);
        }

        if (tenRatio > tenThreshold) {
            log.warn("10分比例偏离基线: {} > {}", tenRatio, tenThreshold);
            processExtremeRatingsDeviation(movieId, 10, tenRatio - avgTenRatio);
        }
    }

    private void processExtremeRatingsDeviation(Long movieId, int score, double deviation) {
        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .eq("score", score)
                .ne("is_anomalous", 1)
                .orderByAsc("create_time");

        List<Rating> ratings = ratingMapper.selectList(queryWrapper);

        int totalToMark = (int) (ratings.size() * Math.min(deviation * 2, 0.5));

        for (int i = 0; i < totalToMark && i < ratings.size(); i++) {
            Rating rating = ratings.get(i);
            markAsAnomalous(rating, "BASELINE_DEVIATION",
                    (score == 1 ? "1分" : "10分") + "比例显著偏离同类影片基线");
        }
    }

    private UserRatingPattern getUserRatingPattern(Long userId) {
        QueryWrapper<UserRatingPattern> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        return userRatingPatternMapper.selectOne(queryWrapper);
    }

    private void markAsAnomalous(Rating rating, String type, String reason) {
        if (rating.getIsAnomalous() != null && rating.getIsAnomalous() == 1) {
            return;
        }

        rating.setIsAnomalous(1);
        rating.setWeight(BigDecimal.ZERO);
        rating.setFilterReason(reason);
        ratingMapper.updateById(rating);

        com.movie.entity.AnomalyRecord record = new com.movie.entity.AnomalyRecord();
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

    @Transactional
    public void refreshGenreBaselines() {
        log.info("开始刷新类型评分基线");

        List<Map<String, Object>> baselines = genreRatingBaselineMapper.calculateGenreBaselines();

        for (Map<String, Object> baselineData : baselines) {
            String genre = (String) baselineData.get("genre");
            if (genre == null) continue;

            Long movieCount = ((Number) baselineData.get("movie_count")).longValue();
            BigDecimal avgOneRatio = toBigDecimal(baselineData.get("avg_one_ratio"));
            BigDecimal avgTenRatio = toBigDecimal(baselineData.get("avg_ten_ratio"));
            BigDecimal stdOneRatio = toBigDecimal(baselineData.get("std_one_ratio"));
            BigDecimal stdTenRatio = toBigDecimal(baselineData.get("std_ten_ratio"));

            GenreRatingBaseline existing = genreRatingBaselineMapper.findByGenre(genre);

            if (existing != null) {
                existing.setSampleCount(movieCount.intValue());
                existing.setAvgExtremeOneRatio(avgOneRatio);
                existing.setAvgExtremeTenRatio(avgTenRatio);
                existing.setExtremeOneRatioStd(stdOneRatio);
                existing.setExtremeTenRatioStd(stdTenRatio);
                existing.setLastUpdateTime(LocalDateTime.now());
                genreRatingBaselineMapper.updateById(existing);
            } else {
                GenreRatingBaseline newBaseline = new GenreRatingBaseline();
                newBaseline.setGenre(genre);
                newBaseline.setSampleCount(movieCount.intValue());
                newBaseline.setAvgExtremeOneRatio(avgOneRatio);
                newBaseline.setAvgExtremeTenRatio(avgTenRatio);
                newBaseline.setExtremeOneRatioStd(stdOneRatio);
                newBaseline.setExtremeTenRatioStd(stdTenRatio);
                newBaseline.setAnomalyThresholdMultiplier(BigDecimal.valueOf(2.0));
                newBaseline.setLastUpdateTime(LocalDateTime.now());
                genreRatingBaselineMapper.insert(newBaseline);
            }
        }

        log.info("完成刷新类型评分基线，共处理 {} 个类型", baselines.size());
    }

    @Transactional
    public void calibrateUserRatingPattern(Long userId) {
        log.info("开始校准用户评分模式: {}", userId);

        QueryWrapper<Rating> ratingQuery = new QueryWrapper<>();
        ratingQuery.eq("user_id", userId);
        List<Rating> allRatings = ratingMapper.selectList(ratingQuery);

        if (allRatings.isEmpty()) {
            log.info("用户 {} 无评分记录，跳过校准", userId);
            return;
        }

        Set<Long> movieIds = new HashSet<>();
        int extremeCount = 0;
        LocalDateTime firstTime = LocalDateTime.now();
        LocalDateTime lastTime = LocalDateTime.now().minusYears(1);

        for (Rating rating : allRatings) {
            movieIds.add(rating.getMovieId());
            if (rating.getScore() == 1 || rating.getScore() == 10) {
                extremeCount++;
            }
            if (rating.getCreateTime().isBefore(firstTime)) {
                firstTime = rating.getCreateTime();
            }
            if (rating.getCreateTime().isAfter(lastTime)) {
                lastTime = rating.getCreateTime();
            }
        }

        long daysBetween = Duration.between(firstTime, lastTime).toDays();
        if (daysBetween < 1) {
            daysBetween = 1;
        }

        double avgDailyRatings = (double) allRatings.size() / daysBetween;
        double avgPerMovie = (double) allRatings.size() / movieIds.size();
        double extremeRatio = (double) extremeCount / allRatings.size();

        UserRatingPattern pattern = getUserRatingPattern(userId);

        if (pattern != null) {
            pattern.setAvgDailyRatings(BigDecimal.valueOf(avgDailyRatings).setScale(2, RoundingMode.HALF_UP));
            pattern.setAvgRatingsPerMovie(BigDecimal.valueOf(avgPerMovie).setScale(2, RoundingMode.HALF_UP));
            pattern.setExtremeRatingRatio(BigDecimal.valueOf(extremeRatio).setScale(3, RoundingMode.HALF_UP));
            pattern.setTotalRatings(allRatings.size());
            pattern.setLastCalibrateTime(LocalDateTime.now());
            userRatingPatternMapper.updateById(pattern);
        } else {
            pattern = new UserRatingPattern();
            pattern.setUserId(userId);
            pattern.setAvgDailyRatings(BigDecimal.valueOf(avgDailyRatings).setScale(2, RoundingMode.HALF_UP));
            pattern.setAvgRatingsPerMovie(BigDecimal.valueOf(avgPerMovie).setScale(2, RoundingMode.HALF_UP));
            pattern.setExtremeRatingRatio(BigDecimal.valueOf(extremeRatio).setScale(3, RoundingMode.HALF_UP));
            pattern.setTotalRatings(allRatings.size());
            pattern.setLastCalibrateTime(LocalDateTime.now());
            userRatingPatternMapper.insert(pattern);
        }

        log.info("完成用户 {} 评分模式校准", userId);
        log.info("日均评分: {}, 每电影平均: {}, 极端比例: {}, 总评分: {}",
                avgDailyRatings, avgPerMovie, extremeRatio, allRatings.size());
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        return BigDecimal.ZERO;
    }
}
