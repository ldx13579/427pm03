package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("genre_rating_baseline")
public class GenreRatingBaseline implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String genre;

    private String region;

    private Integer sampleCount;

    private BigDecimal avgExtremeOneRatio;

    private BigDecimal avgExtremeTenRatio;

    private BigDecimal extremeOneRatioStd;

    private BigDecimal extremeTenRatioStd;

    private BigDecimal anomalyThresholdMultiplier;

    private LocalDateTime lastUpdateTime;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
