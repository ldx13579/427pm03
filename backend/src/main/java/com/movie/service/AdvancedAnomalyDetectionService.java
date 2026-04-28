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

    private static final int BASELINE_MINUTES = 60;
    private static final int MIN_RATINGS_FOR_PATTERN = 10;
    private static final double ABNORMAL_RATIO_MULTIPLIER = 2.5;
    private static final int EXTREME_SCORE_ONE = 1;
    private static final int EXTREME_SCORE_TEN = 10;

    private static final double ACTIVITY_WEIGHT = 0.25;
    private static final double VARIANCE_WEIGHT = 0.35;
    private static final double EXTREME_RATIO_WEIGHT = 0.25;
    private static final double CONCENTRATION_WEIGHT = 0.15;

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

        detectFullHistoryRapidRatings(movieId);

        detectAgainstGenreBaselineWithBehaviorScore(movieId, movie.getGenre());

        recalculateTrustRating(movieId);

        log.info("完成高级异常检测 - 电影: {}", movieId);
    }

    private void detectFullHistoryRapidRatings(Long movieId) {
        log.info("开始全量评分回溯检测 - 电影: {}", movieId);

        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .ne("is_anomalous", 1)
                .orderByAsc("create_time");

        List<Rating> allRatings = ratingMapper.selectList(queryWrapper);

        if (allRatings.size() < 3) {
            log.info("评分数量不足，跳过检测: {}", allRatings.size());
            return;
        }

        Map<Long, List<Rating>> userRatingsMap = new HashMap<>();
        for (Rating rating : allRatings) {
            userRatingsMap.computeIfAbsent(rating.getUserId(), k -> new ArrayList<>()).add(rating);
        }

        for (Map.Entry<Long, List<Rating>> entry : userRatingsMap.entrySet()) {
            Long userId = entry.getKey();
            List<Rating> userRatings = entry.getValue();

            if (userRatings.size() < 3) {
                continue;
            }

            UserRatingPattern pattern = getUserRatingPattern(userId);

            Map<Integer, List<Rating>> scoreGroups = groupByScore(userRatings);

            for (Map.Entry<Integer, List<Rating>> scoreEntry : scoreGroups.entrySet()) {
                int score = scoreEntry.getKey();
                if (score != EXTREME_SCORE_ONE && score != EXTREME_SCORE_TEN) {
                    continue;
                }

                List<Rating> sameScoreRatings = scoreEntry.getValue();
                if (sameScoreRatings.size() < 3) {
                    continue;
                }

                Collections.sort(sameScoreRatings, Comparator.comparing(Rating::getCreateTime));

                for (int i = 0; i < sameScoreRatings.size(); i++) {
                    List<Rating> windowRatings = findWindowRatings(sameScoreRatings, i, BASELINE_MINUTES);

                    if (windowRatings.size() >= 3) {
                        boolean isAbnormal = analyzeFullHistoryPattern(windowRatings, pattern, sameScoreRatings.size(), userRatings.size());
                        if (isAbnormal) {
                            for (Rating rating : windowRatings) {
                                markAsAnomalous(rating, "FULL_HISTORY_RAPID",
                                        "全量回溯检测到" + BASELINE_MINUTES + "分钟内" +
                                        (score == EXTREME_SCORE_ONE ? "1分" : "10分") +
                                        "集中评分行为，用户历史模式异常");
                            }
                        }
                    }
                }
            }
        }
    }

    private Map<Integer, List<Rating>> groupByScore(List<Rating> ratings) {
        Map<Integer, List<Rating>> groups = new HashMap<>();
        for (Rating rating : ratings) {
            groups.computeIfAbsent(rating.getScore(), k -> new ArrayList<>()).add(rating);
        }
        return groups;
    }

    private List<Rating> findWindowRatings(List<Rating> sortedRatings, int startIndex, int windowMinutes) {
        List<Rating> window = new ArrayList<>();
        LocalDateTime windowStart = sortedRatings.get(startIndex).getCreateTime();
        LocalDateTime windowEnd = windowStart.plusMinutes(windowMinutes);

        for (int i = startIndex; i < sortedRatings.size(); i++) {
            Rating rating = sortedRatings.get(i);
            if (rating.getCreateTime().isBefore(windowEnd) || rating.getCreateTime().isEqual(windowEnd)) {
                window.add(rating);
            } else {
                break;
            }
        }
        return window;
    }

    private boolean analyzeFullHistoryPattern(List<Rating> windowRatings,
                                                UserRatingPattern pattern,
                                                int sameScoreCount,
                                                int totalUserRatings) {
        if (windowRatings.size() < 3) {
            return false;
        }

        LocalDateTime firstTime = windowRatings.get(0).getCreateTime();
        LocalDateTime lastTime = windowRatings.get(windowRatings.size() - 1).getCreateTime();
        long minutesBetween = Duration.between(firstTime, lastTime).toMinutes();

        if (minutesBetween < 5) {
            log.info("极短时间内连续评分检测: {}分钟内 {}条评分", minutesBetween, windowRatings.size());
            return true;
        }

        if (pattern != null && pattern.getTotalRatings() >= MIN_RATINGS_FOR_PATTERN) {
            BigDecimal avgDaily = pattern.getAvgDailyRatings();
            BigDecimal extremeRatio = pattern.getExtremeRatingRatio();

            if (avgDaily != null && avgDaily.doubleValue() > 0) {
                double currentFrequency = (double) windowRatings.size() / Math.max(1, minutesBetween / 60.0);
                double baselineDaily = avgDaily.doubleValue();

                if (currentFrequency > baselineDaily * ABNORMAL_RATIO_MULTIPLIER) {
                    log.info("评分频率异常: 当前{:.2f}条/小时, 基准{:.2f}条/天, 超过{}倍",
                            currentFrequency, baselineDaily, ABNORMAL_RATIO_MULTIPLIER);
                    return true;
                }
            }

            if (extremeRatio != null) {
                double currentExtremeRatio = (double) sameScoreCount / totalUserRatings;
                double baselineExtremeRatio = extremeRatio.doubleValue();

                if (currentExtremeRatio > baselineExtremeRatio * 1.5 && currentExtremeRatio > 0.5) {
                    log.info("极端评分比例异常: 当前{:.2%}, 基准{:.2%}",
                            currentExtremeRatio, baselineExtremeRatio);
                    return true;
                }
            }
        } else {
            if (windowRatings.size() >= 5) {
                log.info("新用户异常检测: {}分钟内{}条极端评分", minutesBetween, windowRatings.size());
                return true;
            }
        }

        return false;
    }

    private void detectAgainstGenreBaselineWithBehaviorScore(Long movieId, String genre) {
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

        List<Rating> oneRatings = getExtremeRatings(movieId, EXTREME_SCORE_ONE);
        List<Rating> tenRatings = getExtremeRatings(movieId, EXTREME_SCORE_TEN);

        int oneCount = oneRatings.size();
        int tenCount = tenRatings.size();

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
            log.warn("1分比例偏离基线: {} > {}, 开始行为模式评分筛选", oneRatio, oneThreshold);
            processExtremeRatingsWithBehaviorScore(oneRatings, 1, oneRatio - avgOneRatio, movieId);
        }

        if (tenRatio > tenThreshold) {
            log.warn("10分比例偏离基线: {} > {}, 开始行为模式评分筛选", tenRatio, tenThreshold);
            processExtremeRatingsWithBehaviorScore(tenRatings, 10, tenRatio - avgTenRatio, movieId);
        }
    }

    private List<Rating> getExtremeRatings(Long movieId, int score) {
        QueryWrapper<Rating> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .eq("score", score)
                .ne("is_anomalous", 1);
        return ratingMapper.selectList(queryWrapper);
    }

    private void processExtremeRatingsWithBehaviorScore(List<Rating> ratings, int score,
                                                          double deviation, Long movieId) {
        if (ratings.isEmpty()) {
            return;
        }

        List<RatingWithBehaviorScore> scoredRatings = new ArrayList<>();

        for (Rating rating : ratings) {
            UserRatingPattern pattern = getUserRatingPattern(rating.getUserId());
            double behaviorScore = calculateBehaviorScore(rating, pattern, ratings, movieId);

            scoredRatings.add(new RatingWithBehaviorScore(rating, behaviorScore));
        }

        scoredRatings.sort((a, b) -> Double.compare(b.score, a.score));

        int totalToMark = calculateMarkCount(deviation, ratings.size());

        log.info("行为模式评分筛选完成: 总评分{}条, 待标记{}条", ratings.size(), totalToMark);
        log.info("行为评分Top5: {}", scoredRatings.stream()
                .limit(5)
                .map(sr -> String.format("user%d(%.3f)", sr.rating.getUserId(), sr.score))
                .toList());

        for (int i = 0; i < totalToMark && i < scoredRatings.size(); i++) {
            RatingWithBehaviorScore scored = scoredRatings.get(i);
            if (scored.score > 0.5) {
                markAsAnomalous(scored.rating, "BEHAVIOR_SCORE_ANOMALY",
                        "行为模式评分异常(得分:" + String.format("%.3f", scored.score) + "), " +
                        (score == 1 ? "1分" : "10分") + "比例偏离同类影片基线");
            }
        }
    }

    private double calculateBehaviorScore(Rating rating, UserRatingPattern pattern,
                                           List<Rating> allExtremeRatings, Long movieId) {
        double totalScore = 0.0;

        double activityScore = calculateActivityScore(rating, pattern);
        totalScore += activityScore * ACTIVITY_WEIGHT;

        double varianceScore = calculateVarianceScore(rating, pattern);
        totalScore += varianceScore * VARIANCE_WEIGHT;

        double extremeRatioScore = calculateExtremeRatioScore(rating, pattern);
        totalScore += extremeRatioScore * EXTREME_RATIO_WEIGHT;

        double concentrationScore = calculateConcentrationScore(rating, allExtremeRatings, movieId);
        totalScore += concentrationScore * CONCENTRATION_WEIGHT;

        return Math.min(1.0, Math.max(0.0, totalScore));
    }

    private double calculateActivityScore(Rating rating, UserRatingPattern pattern) {
        if (pattern == null || pattern.getTotalRatings() < MIN_RATINGS_FOR_PATTERN) {
            LocalDateTime createTime = rating.getCreateTime();
            QueryWrapper<Rating> recentQuery = new QueryWrapper<>();
            recentQuery.eq("user_id", rating.getUserId())
                    .ge("create_time", createTime.minusDays(7));
            int recentCount = ratingMapper.selectCount(recentQuery).intValue();

            return recentCount > 10 ? 0.8 : 0.5;
        }

        double avgDaily = pattern.getAvgDailyRatings() != null
                ? pattern.getAvgDailyRatings().doubleValue() : 0;

        QueryWrapper<Rating> recentQuery = new QueryWrapper<>();
        recentQuery.eq("user_id", rating.getUserId())
                .ge("create_time", LocalDateTime.now().minusDays(7));
        int recentCount = ratingMapper.selectCount(recentQuery).intValue();
        double recentDaily = recentCount / 7.0;

        if (avgDaily > 0) {
            double ratio = recentDaily / avgDaily;
            if (ratio > 3.0) return 1.0;
            if (ratio > 2.0) return 0.8;
            if (ratio > 1.5) return 0.6;
        }

        return 0.3;
    }

    private double calculateVarianceScore(Rating rating, UserRatingPattern pattern) {
        if (pattern == null || pattern.getTotalRatings() < MIN_RATINGS_FOR_PATTERN) {
            return 0.5;
        }

        QueryWrapper<Rating> userQuery = new QueryWrapper<>();
        userQuery.eq("user_id", rating.getUserId());
        List<Rating> userRatings = ratingMapper.selectList(userQuery);

        if (userRatings.size() < 5) {
            return 0.5;
        }

        double mean = userRatings.stream()
                .mapToInt(Rating::getScore)
                .average()
                .orElse(5.0);

        double variance = userRatings.stream()
                .mapToDouble(r -> Math.pow(r.getScore() - mean, 2))
                .average()
                .orElse(0);

        double stdDev = Math.sqrt(variance);

        if (stdDev < 1.0) return 1.0;
        if (stdDev < 2.0) return 0.8;
        if (stdDev < 3.0) return 0.5;
        if (stdDev < 4.0) return 0.3;
        return 0.1;
    }

    private double calculateExtremeRatioScore(Rating rating, UserRatingPattern pattern) {
        if (pattern == null || pattern.getTotalRatings() < MIN_RATINGS_FOR_PATTERN) {
            return 0.5;
        }

        double extremeRatio = pattern.getExtremeRatingRatio() != null
                ? pattern.getExtremeRatingRatio().doubleValue() : 0;

        if (extremeRatio > 0.8) return 1.0;
        if (extremeRatio > 0.6) return 0.8;
        if (extremeRatio > 0.4) return 0.6;
        if (extremeRatio > 0.25) return 0.4;
        return 0.2;
    }

    private double calculateConcentrationScore(Rating rating, List<Rating> allExtremeRatings, Long movieId) {
        LocalDateTime ratingTime = rating.getCreateTime();
        LocalDateTime windowStart = ratingTime.minusMinutes(30);
        LocalDateTime windowEnd = ratingTime.plusMinutes(30);

        long nearbyCount = allExtremeRatings.stream()
                .filter(r -> {
                    LocalDateTime t = r.getCreateTime();
                    return (t.isAfter(windowStart) || t.isEqual(windowStart)) &&
                           (t.isBefore(windowEnd) || t.isEqual(windowEnd));
                })
                .count();

        if (nearbyCount >= 10) return 1.0;
        if (nearbyCount >= 7) return 0.9;
        if (nearbyCount >= 5) return 0.8;
        if (nearbyCount >= 3) return 0.6;
        if (nearbyCount >= 2) return 0.4;
        return 0.2;
    }

    private int calculateMarkCount(double deviation, int totalCount) {
        double markRatio = Math.min(deviation * 1.5, 0.6);
        return (int) Math.ceil(totalCount * markRatio);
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

    private static class RatingWithBehaviorScore {
        Rating rating;
        double score;

        RatingWithBehaviorScore(Rating rating, double score) {
            this.rating = rating;
            this.score = score;
        }
    }
}
