package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@TableName("celebrity_influence")
public class CelebrityInfluence implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    private Integer movieCount;

    private BigDecimal avgRating;

    private BigDecimal ratingStdDev;

    private BigDecimal totalBoxOffice;

    private BigDecimal avgBoxOffice;

    private BigDecimal influenceScore;

    private Integer rank;

    private String interpretation;

    private String trendDirection;

    private BigDecimal trendValue;

    private String level;

    private String tags;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public String getLevelLabel() {
        if (influenceScore == null) return "C";
        double score = influenceScore.doubleValue();
        if (score >= 0.8) return "S";
        if (score >= 0.6) return "A";
        if (score >= 0.4) return "B";
        if (score >= 0.2) return "C";
        return "D";
    }

    public String getLevelColor() {
        if (influenceScore == null) return "#909399";
        double score = influenceScore.doubleValue();
        if (score >= 0.8) return "#f56c6c";
        if (score >= 0.6) return "#e6a23c";
        if (score >= 0.4) return "#67c23a";
        if (score >= 0.2) return "#409eff";
        return "#909399";
    }

    public List<String> getTagList() {
        if (tags == null || tags.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(
                    java.util.Arrays.asList(tags.replace("[", "").replace("]", "").split(","))
            );
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public String getStabilityDescription() {
        if (ratingStdDev == null) return "暂无数据";
        double std = ratingStdDev.doubleValue();
        if (std <= 0.5) return "口碑极其稳定，作品质量一致";
        if (std <= 1.0) return "口碑稳定，发挥稳定";
        if (std <= 1.5) return "口碑较稳定，偶有波动";
        if (std <= 2.0) return "口碑波动较大，质量参差";
        return "口碑极不稳定，差异明显";
    }

    public String getBoxOfficeDescription() {
        if (avgBoxOffice == null || totalBoxOffice == null) return "暂无票房数据";
        double avg = avgBoxOffice.doubleValue();
        if (avg >= 100000) return "票房号召力极强，百亿级影人";
        if (avg >= 50000) return "票房号召力强，十亿级影人";
        if (avg >= 10000) return "票房号召力不错，亿级影人";
        if (avg >= 1000) return "票房号召力一般，千万级";
        return "票房数据较少，待观察";
    }
}
