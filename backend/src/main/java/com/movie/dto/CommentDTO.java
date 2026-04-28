package com.movie.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class CommentDTO {

    private Long id;

    @NotNull(message = "电影ID不能为空")
    private Long movieId;

    @NotBlank(message = "短评内容不能为空")
    @Size(max = 500, message = "短评内容不能超过500字")
    private String content;
}
