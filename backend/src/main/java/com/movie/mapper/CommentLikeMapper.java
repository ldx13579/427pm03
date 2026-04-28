package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.CommentLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CommentLikeMapper extends BaseMapper<CommentLike> {

    @Select("SELECT COUNT(*) FROM comment_like WHERE comment_id = #{commentId} AND deleted = 0")
    int countByCommentId(Long commentId);

    @Select("SELECT COUNT(*) FROM comment_like WHERE user_id = #{userId} AND comment_id = #{commentId} AND deleted = 0")
    int countByUserAndComment(Long userId, Long commentId);
}
