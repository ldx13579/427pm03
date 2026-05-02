package com.movie.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String email;

    private String avatar;

    private Integer creditScore;

    private LocalDateTime lastCreditChangeTime;

    private String creditChangeReason;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public String getCreditLevel() {
        if (creditScore == null) return "正常";
        if (creditScore >= 90) return "优秀";
        if (creditScore >= 70) return "良好";
        if (creditScore >= 50) return "一般";
        if (creditScore >= 30) return "较差";
        return "极差";
    }
}
