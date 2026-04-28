package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("movie")
public class Movie implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String poster;

    private String description;

    private String director;

    private String actors;

    private String genre;

    private String region;

    private Integer duration;

    private LocalDate releaseDate;

    private BigDecimal avgRating;

    private Integer ratingCount;

    private Integer viewCount;

    private Integer status;

    private BigDecimal boxOffice;

    private BigDecimal trustRating;

    private Integer trustRatingCount;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
