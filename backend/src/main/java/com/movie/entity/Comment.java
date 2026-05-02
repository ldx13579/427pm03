package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long movieId;

    private String content;

    @TableField(exist = false)
    private Integer likes;

    private Integer isSpoiler;

    private Double sentimentScore;

    private Integer reportCount;

    private Integer reportStatus;

    private Integer isAutoFolded;

    private Integer reportThresholdReached;

    private LocalDateTime foldedTime;

    @TableField(exist = false)
    private Boolean isLiked;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public boolean shouldBeBlurred(Long viewerUserId) {
        if (isSpoiler != null && isSpoiler == 1) {
            return viewerUserId == null || !viewerUserId.equals(userId);
        }
        if (isAutoFolded != null && isAutoFolded == 1) {
            return viewerUserId == null || !viewerUserId.equals(userId);
        }
        return false;
    }

    public String getBlurredContent() {
        if (content == null || content.length() < 5) {
            return "****";
        }
        return content.substring(0, Math.min(3, content.length())) + "..." + "****";
    }
}
