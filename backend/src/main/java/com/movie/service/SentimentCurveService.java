package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.Rating;
import com.movie.entity.SentimentCurveCache;
import com.movie.mapper.RatingMapper;
import com.movie.mapper.SentimentCurveCacheMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class SentimentCurveService {

    private static final double SIGNIFICANT_DIFFERENCE_THRESHOLD = 1.5;
    private static final int MAX_CURVE_POINTS = 50;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private SentimentCurveCacheMapper sentimentCurveCacheMapper;

    public Map<String, Object> getUserAllMoviesEmotionCurve(Long userId) {
        List<Map<String, Object>> rawData = sentimentCurveCacheMapper.getUserAllRatingSentimentData(userId);
        return buildEmotionCurve(rawData, true, null);
    }

    public Map<String, Object> getMovieAverageEmotionCurve(Long movieId) {
        List<Map<String, Object>> rawData = sentimentCurveCacheMapper.getMovieRatingSentimentData(movieId);
        return buildMovieAverageCurve(rawData, movieId);
    }

    public Map<String, Object> getCombinedEmotionCurve(Long movieId, Long userId) {
        List<Map<String, Object>> avgRawData = sentimentCurveCacheMapper.getMovieRatingSentimentData(movieId);
        Map<String, Object> avgCurve = buildMovieAverageCurve(avgRawData, movieId);

        Map<String, Object> result = new HashMap<>();
        result.put("averageCurve", avgCurve);

        if (userId != null) {
            List<Map<String, Object>> userRawData = sentimentCurveCacheMapper.getUserMovieRatingSentimentData(userId, movieId);
            if (userRawData != null && !userRawData.isEmpty()) {
                Map<String, Object> userCurve = buildUserSingleMovieCurve(userRawData, movieId);
                result.put("userCurve", userCurve);

                List<Map<String, Object>> userPoints = (List<Map<String, Object>>) userCurve.get("points");
                List<Map<String, Object>> avgPoints = (List<Map<String, Object>>) avgCurve.get("points");

                List<Map<String, Object>> specialMoments = findSignificantDifferencesByIndex(
                        userPoints,
                        avgPoints
                );
                result.put("specialMoments", specialMoments);
            }
        }

        return result;
    }

    private Map<String, Object> buildMovieAverageCurve(List<Map<String, Object>> rawData, Long movieId) {
        Map<String, Object> result = new HashMap<>();

        if (rawData == null || rawData.isEmpty()) {
            result.put("points", Collections.emptyList());
            result.put("summary", emptySummary("平均"));
            result.put("movieId", movieId);
            return result;
        }

        List<Map<String, Object>> processedPoints = processForAverageCurve(rawData);
        List<Map<String, Object>> normalizedPoints = normalizeToTimeAxis(processedPoints);

        List<Double> sentiments = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();

        for (Map<String, Object> point : normalizedPoints) {
            Double s = (Double) point.get("avgSentiment");
            if (s != null) sentiments.add(s);
            Integer sc = (Integer) point.get("avgScore");
            if (sc != null) scores.add(sc);
        }

        result.put("points", normalizedPoints);
        result.put("summary", calculateSummary(sentiments, scores, "平均"));
        result.put("movieId", movieId);
        result.put("totalRatings", rawData.size());

        return result;
    }

    private Map<String, Object> buildUserSingleMovieCurve(List<Map<String, Object>> rawData, Long movieId) {
        Map<String, Object> result = new HashMap<>();

        if (rawData == null || rawData.isEmpty()) {
            result.put("points", Collections.emptyList());
            result.put("summary", emptySummary("个人"));
            result.put("movieId", movieId);
            return result;
        }

        List<Map<String, Object>> points = new ArrayList<>();
        List<Double> sentiments = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();

        for (int i = 0; i < rawData.size(); i++) {
            Map<String, Object> item = rawData.get(i);
            Map<String, Object> point = buildSinglePoint(item, i + 1, rawData.size());

            points.add(point);
            sentiments.add((Double) point.get("sentiment"));
            scores.add((Integer) point.get("score"));
        }

        result.put("points", points);
        result.put("summary", calculateSummary(sentiments, scores, "个人"));
        result.put("movieId", movieId);
        result.put("userMovieTitle", rawData.size() > 0 ? rawData.get(0).get("movie_title") : null);

        return result;
    }

    private Map<String, Object> buildEmotionCurve(List<Map<String, Object>> rawData, boolean isUser, Long movieId) {
        Map<String, Object> result = new HashMap<>();

        if (rawData == null || rawData.isEmpty()) {
            result.put("points", Collections.emptyList());
            result.put("summary", emptySummary(isUser ? "个人" : "平均"));
            return result;
        }

        List<Map<String, Object>> points = new ArrayList<>();
        List<Double> sentiments = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();

        int interval = Math.max(1, rawData.size() / MAX_CURVE_POINTS);

        for (int i = 0; i < rawData.size(); i++) {
            if (i % interval == 0 || i == rawData.size() - 1) {
                Map<String, Object> item = rawData.get(i);
                Map<String, Object> point = buildSinglePoint(item, i + 1, rawData.size());

                points.add(point);
                sentiments.add((Double) point.get("sentiment"));
                scores.add((Integer) point.get("score"));
            }
        }

        result.put("points", points);
        result.put("summary", calculateSummary(sentiments, scores, isUser ? "个人" : "平均"));

        return result;
    }

    private List<Map<String, Object>> processForAverageCurve(List<Map<String, Object>> rawData) {
        if (rawData.size() <= MAX_CURVE_POINTS) {
            return rawData;
        }

        int interval = rawData.size() / MAX_CURVE_POINTS;
        List<Map<String, Object>> processed = new ArrayList<>();

        for (int i = 0; i < rawData.size(); i += interval) {
            int endIndex = Math.min(i + interval, rawData.size());
            List<Map<String, Object>> window = rawData.subList(i, endIndex);

            Map<String, Object> aggregated = aggregateWindow(window, i + 1, rawData.size());
            processed.add(aggregated);
        }

        return processed;
    }

    private Map<String, Object> aggregateWindow(List<Map<String, Object>> window, int position, int total) {
        Map<String, Object> result = new HashMap<>();

        double totalScore = 0;
        double totalSentiment = 0;
        int validScoreCount = 0;
        int validSentimentCount = 0;

        for (Map<String, Object> item : window) {
            Object scoreObj = item.get("score");
            if (scoreObj != null) {
                totalScore += ((Number) scoreObj).doubleValue();
                validScoreCount++;
            }

            Object sentimentObj = item.get("sentiment_score");
            if (sentimentObj != null && sentimentObj instanceof Number) {
                totalSentiment += ((Number) sentimentObj).doubleValue();
                validSentimentCount++;
            }
        }

        int avgScore = validScoreCount > 0 ? (int) Math.round(totalScore / validScoreCount) : 5;
        double avgSentiment = validSentimentCount > 0 ? totalSentiment / validSentimentCount : 0.5;
        double combinedEmotion = (avgScore / 10.0 + avgSentiment) / 2.0;

        result.put("avgScore", avgScore);
        result.put("avgSentiment", avgSentiment);
        result.put("combinedEmotion", combinedEmotion);
        result.put("count", window.size());
        result.put("position", position);
        result.put("progress", calculateProgress(position, total));

        return result;
    }

    private Map<String, Object> buildSinglePoint(Map<String, Object> item, int index, int total) {
        Map<String, Object> point = new HashMap<>();

        Integer score = item.get("score") != null
                ? ((Number) item.get("score")).intValue()
                : 5;

        Object sentimentObj = item.get("sentiment_score");
        Double sentiment = 0.5;
        if (sentimentObj != null) {
            if (sentimentObj instanceof Double) {
                sentiment = (Double) sentimentObj;
            } else if (sentimentObj instanceof Number) {
                sentiment = ((Number) sentimentObj).doubleValue();
            }
        }

        double combinedEmotion = (score / 10.0 + sentiment) / 2.0;

        point.put("index", index);
        point.put("score", score);
        point.put("sentiment", sentiment);
        point.put("combinedEmotion", combinedEmotion);
        point.put("ratingTime", item.get("rating_time"));
        point.put("commentTime", item.get("comment_time"));
        point.put("movieTitle", item.get("movie_title"));
        point.put("movieId", item.get("movie_id"));
        point.put("progress", calculateProgress(index, total));

        return point;
    }

    private List<Map<String, Object>> normalizeToTimeAxis(List<Map<String, Object>> data) {
        if (data.isEmpty()) {
            return Collections.emptyList();
        }

        int total = data.size();
        List<Map<String, Object>> normalized = new ArrayList<>();

        for (int i = 0; i < data.size(); i++) {
            Map<String, Object> original = data.get(i);
            Map<String, Object> point = new HashMap<>(original);

            point.put("index", i + 1);
            point.put("progress", calculateProgress(i + 1, total));
            point.put("timeAxisLabel", formatTimeAxisLabel(i + 1, total));

            normalized.add(point);
        }

        return normalized;
    }

    private List<Map<String, Object>> findSignificantDifferencesByIndex(
            List<Map<String, Object>> userPoints,
            List<Map<String, Object>> avgPoints) {

        List<Map<String, Object>> specialMoments = new ArrayList<>();

        if (userPoints == null || userPoints.isEmpty() || avgPoints == null || avgPoints.isEmpty()) {
            return specialMoments;
        }

        if (userPoints.size() == 1) {
            Map<String, Object> userPoint = userPoints.get(0);
            int totalAvgPoints = avgPoints.size();

            Map<String, Object> closestAvgPoint = null;
            double minProgressDiff = Double.MAX_VALUE;

            for (Map<String, Object> avgPoint : avgPoints) {
                Object userProgressObj = userPoint.get("progress");
                Object avgProgressObj = avgPoint.get("progress");

                if (userProgressObj != null && avgProgressObj != null) {
                    double userProgress = ((Number) userProgressObj).doubleValue();
                    double avgProgress = ((Number) avgProgressObj).doubleValue();
                    double diff = Math.abs(userProgress - avgProgress);

                    if (diff < minProgressDiff) {
                        minProgressDiff = diff;
                        closestAvgPoint = avgPoint;
                    }
                }
            }

            if (closestAvgPoint != null) {
                Map<String, Object> moment = compareAndCreateMoment(userPoint, closestAvgPoint, 0);
                if (moment != null) {
                    specialMoments.add(moment);
                }
            }
        } else {
            for (int i = 0; i < userPoints.size(); i++) {
                Map<String, Object> userPoint = userPoints.get(i);

                Map<String, Object> alignedAvgPoint = findAlignedPointByProgress(userPoint, avgPoints);
                if (alignedAvgPoint == null) continue;

                Map<String, Object> moment = compareAndCreateMoment(userPoint, alignedAvgPoint, i);
                if (moment != null) {
                    specialMoments.add(moment);
                }
            }
        }

        specialMoments.sort((a, b) ->
                Double.compare(Math.abs(((Number) b.get("emotionDifference")).doubleValue()),
                        Math.abs(((Number) a.get("emotionDifference")).doubleValue())));

        return specialMoments;
    }

    private Map<String, Object> findAlignedPointByProgress(
            Map<String, Object> userPoint,
            List<Map<String, Object>> avgPoints) {

        if (avgPoints.isEmpty()) return null;

        Object userProgressObj = userPoint.get("progress");
        if (userProgressObj == null) {
            return avgPoints.get(0);
        }

        double userProgress = ((Number) userProgressObj).doubleValue();

        Map<String, Object> closestPoint = null;
        double minProgressDiff = Double.MAX_VALUE;

        for (Map<String, Object> avgPoint : avgPoints) {
            Object avgProgressObj = avgPoint.get("progress");
            if (avgProgressObj == null) continue;

            double avgProgress = ((Number) avgProgressObj).doubleValue();
            double progressDiff = Math.abs(userProgress - avgProgress);

            if (progressDiff < minProgressDiff) {
                minProgressDiff = progressDiff;
                closestPoint = avgPoint;
            }
        }

        return closestPoint != null ? closestPoint : avgPoints.get(0);
    }

    private Map<String, Object> compareAndCreateMoment(
            Map<String, Object> userPoint,
            Map<String, Object> avgPoint,
            int userIndex) {

        Object userEmotionObj = userPoint.get("combinedEmotion");
        Object avgEmotionObj = avgPoint.get("combinedEmotion");
        Object userScoreObj = userPoint.get("score");
        Object avgScoreObj = avgPoint.get("avgScore");

        if (userEmotionObj == null || avgEmotionObj == null) {
            return null;
        }

        double userEmotion = ((Number) userEmotionObj).doubleValue();
        double avgEmotion = ((Number) avgEmotionObj).doubleValue();

        int userScore = userScoreObj != null ? ((Number) userScoreObj).intValue() : 5;
        int avgScore = avgScoreObj != null ? ((Number) avgScoreObj).intValue() : 5;

        double emotionDiff = userEmotion - avgEmotion;
        int scoreDiff = userScore - avgScore;

        if (Math.abs(scoreDiff) >= SIGNIFICANT_DIFFERENCE_THRESHOLD ||
                Math.abs(emotionDiff) >= 0.3) {

            Map<String, Object> moment = new HashMap<>();
            moment.put("userIndex", userIndex + 1);
            moment.put("movieTitle", userPoint.get("movieTitle"));
            moment.put("userScore", userScore);
            moment.put("avgScore", avgScore);
            moment.put("userSentiment", userPoint.get("sentiment"));
            moment.put("avgSentiment", avgPoint.get("avgSentiment"));
            moment.put("scoreDifference", scoreDiff);
            moment.put("emotionDifference", emotionDiff);
            moment.put("userProgress", userPoint.get("progress"));
            moment.put("avgProgress", avgPoint.get("progress"));

            String type;
            String description;
            String highlight;

            if (scoreDiff > 0) {
                type = "HIGHER";
                description = String.format("你给出了%d分，比平均高出%d分，看来这部电影特别对你胃口！",
                        userScore, scoreDiff);
            } else {
                type = "LOWER";
                description = String.format("你给出了%d分，比平均低出%d分，这部电影可能让你有些失望。",
                        userScore, Math.abs(scoreDiff));
            }

            Object progressObj = userPoint.get("progress");
            if (progressObj != null) {
                double progress = ((Number) progressObj).doubleValue();
                int progressPercent = (int) Math.round(progress * 100);
                if (progressPercent <= 25) {
                    highlight = "观影初期";
                } else if (progressPercent <= 50) {
                    highlight = "观影中期";
                } else if (progressPercent <= 75) {
                    highlight = "观影后期";
                } else {
                    highlight = "观影结束";
                }
                moment.put("highlight", String.format("你最特别的%s", highlight));
            } else {
                moment.put("highlight", String.format("你最特别的第%d个评价", userIndex + 1));
            }

            moment.put("type", type);
            moment.put("description", description);

            return moment;
        }

        return null;
    }

    private double calculateProgress(int current, int total) {
        if (total <= 1) {
            return 0.5;
        }
        return (double) (current - 1) / (double) (total - 1);
    }

    private String formatTimeAxisLabel(int index, int total) {
        double progress = calculateProgress(index, total);
        int percent = (int) Math.round(progress * 100);

        if (percent == 0) return "开场";
        if (percent == 100) return "结尾";
        if (percent < 25) return "前1/4";
        if (percent < 50) return "前半段";
        if (percent < 75) return "后半段";
        return "后1/4";
    }

    private Map<String, Object> calculateSummary(List<Double> sentiments, List<Integer> scores, String type) {
        Map<String, Object> summary = new HashMap<>();

        if (sentiments.isEmpty()) {
            return emptySummary(type);
        }

        double avgSentiment = sentiments.stream().mapToDouble(Double::doubleValue).average().orElse(0.5);
        double avgScore = scores.stream().mapToInt(Integer::intValue).average().orElse(5.0);

        double maxSentiment = sentiments.stream().mapToDouble(Double::doubleValue).max().orElse(0.5);
        double minSentiment = sentiments.stream().mapToDouble(Double::doubleValue).min().orElse(0.5);

        int positiveCount = 0;
        int negativeCount = 0;
        int neutralCount = 0;

        for (double s : sentiments) {
            if (s >= 0.55) positiveCount++;
            else if (s >= 0.45) neutralCount++;
            else negativeCount++;
        }

        summary.put("avgSentiment", roundToTwo(avgSentiment));
        summary.put("avgScore", roundToOne(avgScore));
        summary.put("maxSentiment", roundToTwo(maxSentiment));
        summary.put("minSentiment", roundToTwo(minSentiment));
        summary.put("sentimentRange", roundToTwo(maxSentiment - minSentiment));
        summary.put("positiveCount", positiveCount);
        summary.put("negativeCount", negativeCount);
        summary.put("neutralCount", neutralCount);
        summary.put("totalPoints", sentiments.size());
        summary.put("type", type);

        String overallMood;
        if (avgSentiment >= 0.65) overallMood = "非常积极";
        else if (avgSentiment >= 0.55) overallMood = "积极";
        else if (avgSentiment >= 0.45) overallMood = "中性";
        else if (avgSentiment >= 0.35) overallMood = "消极";
        else overallMood = "非常消极";

        summary.put("overallMood", overallMood);

        return summary;
    }

    private Map<String, Object> emptySummary(String type) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("avgSentiment", 0.5);
        summary.put("avgScore", 5.0);
        summary.put("maxSentiment", 0.5);
        summary.put("minSentiment", 0.5);
        summary.put("sentimentRange", 0.0);
        summary.put("positiveCount", 0);
        summary.put("negativeCount", 0);
        summary.put("neutralCount", 0);
        summary.put("totalPoints", 0);
        summary.put("overallMood", "暂无数据");
        summary.put("type", type);
        return summary;
    }

    private double roundToTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private int roundToOne(double value) {
        return (int) Math.round(value);
    }
}
