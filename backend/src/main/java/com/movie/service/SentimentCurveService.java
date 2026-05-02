package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.Rating;
import com.movie.entity.SentimentCurveCache;
import com.movie.mapper.RatingMapper;
import com.movie.mapper.SentimentCurveCacheMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Slf4j
@Service
public class SentimentCurveService {

    private static final int SENTIMENT_MINUTE_INTERVAL = 5;
    private static final double SIGNIFICANT_DIFFERENCE_THRESHOLD = 1.5;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private SentimentCurveCacheMapper sentimentCurveCacheMapper;

    @Autowired
    private CommentService commentService;

    public Map<String, Object> getUserEmotionCurve(Long userId) {
        List<Map<String, Object>> rawData = sentimentCurveCacheMapper.getUserRatingSentimentData(userId);
        return buildEmotionCurve(rawData, true);
    }

    public Map<String, Object> getMovieAverageEmotionCurve(Long movieId) {
        List<Map<String, Object>> rawData = sentimentCurveCacheMapper.getMovieRatingSentimentData(movieId);
        return buildEmotionCurve(rawData, false);
    }

    public Map<String, Object> getCombinedEmotionCurve(Long movieId, Long userId) {
        Map<String, Object> userCurve = null;
        if (userId != null) {
            List<Map<String, Object>> userRawData = filterByMovie(
                    sentimentCurveCacheMapper.getUserRatingSentimentData(userId),
                    movieId
            );
            if (userRawData != null && !userRawData.isEmpty()) {
                userCurve = buildEmotionCurve(userRawData, true);
            }
        }

        Map<String, Object> avgCurve = getMovieAverageEmotionCurve(movieId);

        Map<String, Object> result = new HashMap<>();
        result.put("averageCurve", avgCurve);

        if (userCurve != null) {
            result.put("userCurve", userCurve);

            List<Map<String, Object>> specialMoments = findSignificantDifferences(
                    (List<Map<String, Object>>) userCurve.get("points"),
                    (List<Map<String, Object>>) avgCurve.get("points")
            );
            result.put("specialMoments", specialMoments);
        }

        return result;
    }

    private List<Map<String, Object>> filterByMovie(List<Map<String, Object>> data, Long movieId) {
        if (data == null || data.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> item : data) {
            Object mid = item.get("movie_id");
            if (mid != null && Long.parseLong(mid.toString()) == movieId) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private Map<String, Object> buildEmotionCurve(List<Map<String, Object>> rawData, boolean isUser) {
        Map<String, Object> result = new HashMap<>();

        if (rawData == null || rawData.isEmpty()) {
            result.put("points", Collections.emptyList());
            result.put("summary", emptySummary());
            return result;
        }

        List<Map<String, Object>> points = new ArrayList<>();
        List<Double> sentiments = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();

        for (int i = 0; i < rawData.size(); i++) {
            Map<String, Object> item = rawData.get(i);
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

            point.put("index", i + 1);
            point.put("score", score);
            point.put("sentiment", sentiment);
            point.put("combinedEmotion", combinedEmotion);
            point.put("ratingTime", item.get("rating_time"));
            point.put("commentTime", item.get("comment_time"));
            point.put("movieTitle", item.get("movie_title"));

            points.add(point);
            sentiments.add(sentiment);
            scores.add(score);
        }

        result.put("points", points);
        result.put("summary", calculateSummary(sentiments, scores, isUser));

        return result;
    }

    private Map<String, Object> calculateSummary(List<Double> sentiments, List<Integer> scores, boolean isUser) {
        Map<String, Object> summary = new HashMap<>();

        if (sentiments.isEmpty()) {
            return emptySummary();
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

        String overallMood;
        if (avgSentiment >= 0.65) overallMood = "非常积极";
        else if (avgSentiment >= 0.55) overallMood = "积极";
        else if (avgSentiment >= 0.45) overallMood = "中性";
        else if (avgSentiment >= 0.35) overallMood = "消极";
        else overallMood = "非常消极";

        summary.put("overallMood", overallMood);
        summary.put("isUser", isUser);

        return summary;
    }

    private List<Map<String, Object>> findSignificantDifferences(
            List<Map<String, Object>> userPoints,
            List<Map<String, Object>> avgPoints) {

        List<Map<String, Object>> specialMoments = new ArrayList<>();

        if (userPoints == null || avgPoints == null) {
            return specialMoments;
        }

        for (int i = 0; i < userPoints.size(); i++) {
            Map<String, Object> userPoint = userPoints.get(i);

            Map<String, Object> closestAvg = findClosestPoint(userPoint, avgPoints);
            if (closestAvg == null) continue;

            double userEmotion = ((Number) userPoint.get("combinedEmotion")).doubleValue();
            double avgEmotion = ((Number) closestAvg.get("combinedEmotion")).doubleValue();
            double userScore = ((Number) userPoint.get("score")).doubleValue();
            double avgScore = ((Number) closestAvg.get("score")).doubleValue();

            double emotionDiff = userEmotion - avgEmotion;
            double scoreDiff = userScore - avgScore;

            if (Math.abs(scoreDiff) >= SIGNIFICANT_DIFFERENCE_THRESHOLD ||
                    Math.abs(emotionDiff) >= 0.3) {

                Map<String, Object> moment = new HashMap<>();
                moment.put("index", userPoint.get("index"));
                moment.put("movieTitle", userPoint.get("movieTitle"));
                moment.put("userScore", userScore);
                moment.put("avgScore", avgScore);
                moment.put("userSentiment", userPoint.get("sentiment"));
                moment.put("avgSentiment", closestAvg.get("sentiment"));
                moment.put("scoreDifference", roundToOne(scoreDiff));
                moment.put("emotionDifference", roundToTwo(emotionDiff));

                String type;
                String description;

                if (scoreDiff > 0) {
                    type = "HIGHER";
                    description = String.format("你给出了%.0f分，比平均高出%.1f分，看来这部电影特别对你胃口！",
                            userScore, scoreDiff);
                } else {
                    type = "LOWER";
                    description = String.format("你给出了%.0f分，比平均低出%.1f分，这部电影可能让你有些失望。",
                            userScore, Math.abs(scoreDiff));
                }

                moment.put("type", type);
                moment.put("description", description);
                moment.put("highlight", String.format("你最特别的第%d分钟", (Integer) userPoint.get("index")));

                specialMoments.add(moment);
            }
        }

        specialMoments.sort((a, b) ->
                Double.compare(Math.abs((Double) b.get("emotionDifference")),
                        Math.abs((Double) a.get("emotionDifference"))));

        return specialMoments;
    }

    private Map<String, Object> findClosestPoint(Map<String, Object> target, List<Map<String, Object>> points) {
        if (points.isEmpty()) return null;

        Object targetTime = target.get("ratingTime");
        if (targetTime == null) {
            return points.get(Math.min(points.size() - 1,
                    ((Integer) target.get("index")) - 1));
        }

        long targetEpoch = toEpochMilli(targetTime);
        Map<String, Object> closest = null;
        long minDiff = Long.MAX_VALUE;

        for (Map<String, Object> point : points) {
            Object pointTime = point.get("ratingTime");
            if (pointTime == null) continue;

            long pointEpoch = toEpochMilli(pointTime);
            long diff = Math.abs(targetEpoch - pointEpoch);

            if (diff < minDiff) {
                minDiff = diff;
                closest = point;
            }
        }

        return closest != null ? closest : points.get(0);
    }

    private long toEpochMilli(Object time) {
        if (time instanceof LocalDateTime) {
            return ((LocalDateTime) time).toInstant(ZoneOffset.of("+8")).toEpochMilli();
        }
        return 0;
    }

    private Map<String, Object> emptySummary() {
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
        return summary;
    }

    private double roundToTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double roundToOne(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
