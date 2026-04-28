package com.movie.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class RatingDTO {

    private Long id;

    @NotNull(message = "电影ID不能为空")
    private Long movieId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分不能小于1")
    @Max(value = 10, message = "评分不能大于10")
    private Integer score;
}
