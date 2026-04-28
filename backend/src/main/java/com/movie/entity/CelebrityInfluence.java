package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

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

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
