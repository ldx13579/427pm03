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

    private static final List<String> HIGH_QUALITY_TAGS = Arrays.asList("口碑佳作", "品质保证", "实力派", "老戏骨", "演技派");
    private static final List<String> BOX_OFFICE_TAGS = Arrays.asList("票房保证", "商业爆款", "流量担当", "号召力强");
    private static final List<String> STABLE_TAGS = Arrays.asList("稳定输出", "发挥稳定", "常青树", "品质稳定");
    private static final List<String> RISING_TAGS = Arrays.asList("潜力新星", "后起之秀", "未来可期");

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
            enrichWithInterpretationAndTags(influence);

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

    private void enrichWithInterpretationAndTags(CelebrityInfluence influence) {
        List<String> tags = new ArrayList<>();
        StringBuilder interpretation = new StringBuilder();

        double score = influence.getInfluenceScore() != null
                ? influence.getInfluenceScore().doubleValue()
                : 0.0;
        int movieCount = influence.getMovieCount() != null ? influence.getMovieCount() : 0;
        double avgRating = influence.getAvgRating() != null
                ? influence.getAvgRating().doubleValue()
                : 0.0;
        double stdDev = influence.getRatingStdDev() != null
                ? influence.getRatingStdDev().doubleValue()
                : 0.0;
        double avgBoxOffice = influence.getAvgBoxOffice() != null
                ? influence.getAvgBoxOffice().doubleValue()
                : 0.0;
        String type = influence.getType();

        interpretation.append(type != null && type.equals("DIRECTOR") ? "这位导演" : "这位演员");

        if (avgRating >= 8.0) {
            tags.add(HIGH_QUALITY_TAGS.get(0));
            interpretation.append("口碑极佳，");
        } else if (avgRating >= 7.0) {
            tags.add(HIGH_QUALITY_TAGS.get(1));
            interpretation.append("口碑良好，");
        } else if (avgRating >= 6.0) {
            interpretation.append("口碑尚可，");
        } else {
            interpretation.append("口碑有待提升，");
        }

        if (stdDev <= 0.5 && movieCount >= 3) {
            tags.add(STABLE_TAGS.get(0));
            interpretation.append("发挥极其稳定，");
        } else if (stdDev <= 1.0 && movieCount >= 3) {
            tags.add(STABLE_TAGS.get(1));
            interpretation.append("发挥稳定，");
        }

        if (avgBoxOffice >= 10000) {
            tags.add(BOX_OFFICE_TAGS.get(0));
            interpretation.append("票房号召力强，");
        } else if (avgBoxOffice >= 5000) {
            tags.add(BOX_OFFICE_TAGS.get(1));
            interpretation.append("具备票房影响力，");
        }

        if (movieCount >= 10) {
            tags.add(STABLE_TAGS.get(2));
            interpretation.append("作品数量丰富，");
        } else if (movieCount >= 3 && avgRating >= 7.0) {
            tags.add(RISING_TAGS.get(0));
            interpretation.append("作品不多但质量较高，");
        }

        interpretation.append("综合影响力");
        if (score >= 0.8) {
            interpretation.append("极高，处于行业顶尖水平。");
            influence.setLevel("S");
        } else if (score >= 0.6) {
            interpretation.append("较高，属于行业中坚力量。");
            influence.setLevel("A");
        } else if (score >= 0.4) {
            interpretation.append("一般，有一定发展空间。");
            influence.setLevel("B");
        } else if (score >= 0.2) {
            interpretation.append("较低，需要更多作品证明自己。");
            influence.setLevel("C");
        } else {
            interpretation.append("较低，数据较少。");
            influence.setLevel("D");
        }

        influence.setInterpretation(interpretation.toString());
        influence.setTags(String.join(",", tags));
        influence.setTrendDirection("STABLE");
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
        if (b >= 100000) return 1.0;
        return b / 100000.0;
    }

    public List<CelebrityInfluence> getTopCelebrities(String type, int limit) {
        QueryWrapper<CelebrityInfluence> queryWrapper = new QueryWrapper<>();
        if (type != null && !type.isEmpty()) {
            queryWrapper.eq("type", type);
        }
        queryWrapper.orderByDesc("influence_score")
                .last("LIMIT " + limit);
        List<CelebrityInfluence> celebrities = celebrityInfluenceMapper.selectList(queryWrapper);
        return celebrities;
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

    public CelebrityInfluence getCelebrityDetail(String name, String type) {
        return celebrityInfluenceMapper.findByNameAndType(name, type);
    }
}
