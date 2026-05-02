package com.movie.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class MovieDTO {

    private Long id;

    @NotBlank(message = "电影标题不能为空")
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
}
