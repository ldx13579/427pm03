package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.movie.entity.CelebrityInfluence;
import com.movie.mapper.CelebrityInfluenceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Slf4j
@Service
public class CelebrityInfluenceService {

    private static final double RATING_WEIGHT = 0.5;
    private static final double MOVIE_COUNT_WEIGHT = 0.2;
    private static final double RATING_STABILITY_WEIGHT = 0.2;
    private static final double BOX_OFFICE_WEIGHT = 0.1;

    @Autowired
    private CelebrityInfluenceMapper celebrityInfluenceMapper;

    @Transactional
    public void refreshAllInfluence() {
        log.info("开始刷新所有名人影响力数据...");

        List<Map<String, Object>> directors = celebrityInfluenceMapper.calculateDirectorInfluence();
        List<Map<String, Object>> actors = celebrityInfluenceMapper.calculateActorInfluence();

        List<Map<String, Object>> allCelebrities = new ArrayList<>();
        allCelebrities.addAll(directors);
        allCelebrities.addAll(actors);

        List<CelebrityInfluence> allInfluences = new ArrayList<>();

        for (Map<String, Object> celeb : allCelebrities) {
            CelebrityInfluence influence = mapToInfluence(celeb);
            if (influence != null) {
                allInfluences.add(influence);
            }
        }

        allInfluences.sort(Comparator.comparing(CelebrityInfluence::getInfluenceScore).reversed());

        for (int i = 0; i < allInfluences.size(); i++) {
            allInfluences.get(i).setRank(i + 1);
        }

        for (CelebrityInfluence influence : allInfluences) {
            CelebrityInfluence existing = celebrityInfluenceMapper.findByNameAndType(
                    influence.getName(), influence.getType());

            if (existing != null) {
                influence.setId(existing.getId());
                celebrityInfluenceMapper.updateById(influence);
            } else {
                celebrityInfluenceMapper.insert(influence);
            }
        }

        log.info("完成刷新名人影响力数据，共处理 {} 条记录", allInfluences.size());
    }

    private CelebrityInfluence mapToInfluence(Map<String, Object> data) {
        if (data == null) {
            return null;
        }

        CelebrityInfluence influence = new CelebrityInfluence();

        String name = (String) data.get("name");
        String type = (String) data.get("type");

        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        influence.setName(name.trim());
        influence.setType(type != null ? type : "UNKNOWN");

        Integer movieCount = data.get("movie_count") != null
                ? ((Number) data.get("movie_count")).intValue()
                : 0;
        influence.setMovieCount(movieCount);

        Object avgRatingObj = data.get("avg_rating");
        BigDecimal avgRating = avgRatingObj != null
                ? (avgRatingObj instanceof BigDecimal ? (BigDecimal) avgRatingObj
                : BigDecimal.valueOf(((Number) avgRatingObj).doubleValue()))
                : BigDecimal.ZERO;
        influence.setAvgRating(avgRating.setScale(1, RoundingMode.HALF_UP));

        Object stdDevObj = data.get("rating_stddev");
        BigDecimal ratingStdDev = stdDevObj != null
                ? (stdDevObj instanceof BigDecimal ? (BigDecimal) stdDevObj
                : BigDecimal.valueOf(((Number) stdDevObj).doubleValue()))
                : BigDecimal.ZERO;
        influence.setRatingStdDev(ratingStdDev.setScale(2, RoundingMode.HALF_UP));

        Object totalBoxOfficeObj = data.get("total_box_office");
        BigDecimal totalBoxOffice = totalBoxOfficeObj != null
                ? (totalBoxOfficeObj instanceof BigDecimal ? (BigDecimal) totalBoxOfficeObj
                : BigDecimal.valueOf(((Number) totalBoxOfficeObj).doubleValue()))
                : BigDecimal.ZERO;
        influence.setTotalBoxOffice(totalBoxOffice.setScale(2, RoundingMode.HALF_UP));

        Object avgBoxOfficeObj = data.get("avg_box_office");
        BigDecimal avgBoxOffice = avgBoxOfficeObj != null
                ? (avgBoxOfficeObj instanceof BigDecimal ? (BigDecimal) avgBoxOfficeObj
                : BigDecimal.valueOf(((Number) avgBoxOfficeObj).doubleValue()))
                : BigDecimal.ZERO;
        influence.setAvgBoxOffice(avgBoxOffice.setScale(2, RoundingMode.HALF_UP));

        BigDecimal influenceScore = calculateInfluenceScore(influence);
        influence.setInfluenceScore(influenceScore);

        return influence;
    }

    private BigDecimal calculateInfluenceScore(CelebrityInfluence influence) {
        if (influence.getMovieCount() == null || influence.getMovieCount() < 2) {
            return BigDecimal.ZERO;
        }

        double ratingScore = normalizeRating(influence.getAvgRating());
        double movieCountScore = normalizeMovieCount(influence.getMovieCount());
        double stabilityScore = normalizeStability(influence.getRatingStdDev());
        double boxOfficeScore = normalizeBoxOffice(influence.getAvgBoxOffice());

        double score = ratingScore * RATING_WEIGHT
                + movieCountScore * MOVIE_COUNT_WEIGHT
                + stabilityScore * RATING_STABILITY_WEIGHT
                + boxOfficeScore * BOX_OFFICE_WEIGHT;

        return BigDecimal.valueOf(score).setScale(4, RoundingMode.HALF_UP);
    }

    private double normalizeRating(BigDecimal rating) {
        if (rating == null) return 0.0;
        double r = rating.doubleValue();
        if (r <= 0) return 0.0;
        if (r >= 10) return 1.0;
        return r / 10.0;
    }

    private double normalizeMovieCount(Integer count) {
        if (count == null || count < 2) return 0.0;
        if (count >= 20) return 1.0;
        return (double) count / 20.0;
    }

    private double normalizeStability(BigDecimal stdDev) {
        if (stdDev == null) return 0.5;
        double s = stdDev.doubleValue();
        if (s <= 0.5) return 1.0;
        if (s >= 3.0) return 0.0;
        return 1.0 - (s - 0.5) / 2.5;
    }

    private double normalizeBoxOffice(BigDecimal boxOffice) {
        if (boxOffice == null) return 0.0;
        double b = boxOffice.doubleValue();
        if (b <= 0) return 0.0;
        if (b >= 1000000000) return 1.0;
        return b / 1000000000.0;
    }

    public List<CelebrityInfluence> getTopCelebrities(String type, int limit) {
        QueryWrapper<CelebrityInfluence> queryWrapper = new QueryWrapper<>();
        if (type != null && !type.isEmpty()) {
            queryWrapper.eq("type", type);
        }
        queryWrapper.orderByDesc("influence_score")
                .last("LIMIT " + limit);
        return celebrityInfluenceMapper.selectList(queryWrapper);
    }

    public List<CelebrityInfluence> getMovieCelebrities(String director, String actors) {
        List<CelebrityInfluence> result = new ArrayList<>();

        if (director != null && !director.trim().isEmpty()) {
            String[] directors = director.split(",");
            for (String d : directors) {
                CelebrityInfluence celeb = celebrityInfluenceMapper.findByNameAndType(d.trim(), "DIRECTOR");
                if (celeb != null) {
                    result.add(celeb);
                }
            }
        }

        if (actors != null && !actors.trim().isEmpty()) {
            String[] actorList = actors.split(",");
            for (String a : actorList) {
                CelebrityInfluence celeb = celebrityInfluenceMapper.findByNameAndType(a.trim(), "ACTOR");
                if (celeb != null) {
                    result.add(celeb);
                }
            }
        }

        result.sort(Comparator.comparing(CelebrityInfluence::getInfluenceScore).reversed());
        return result;
    }
}
