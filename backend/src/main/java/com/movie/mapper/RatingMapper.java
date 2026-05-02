package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Rating;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RatingMapper extends BaseMapper<Rating> {

    @Select("SELECT score, COUNT(*) as count FROM rating WHERE deleted = 0 GROUP BY score ORDER BY score")
    List<Map<String, Object>> selectOverallRatingDistribution();

    @Select("SELECT COUNT(*) FROM rating WHERE user_id = #{userId} AND deleted = 0")
    Integer countByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) as count, AVG(score) as avgScore FROM rating WHERE movie_id = #{movieId} AND deleted = 0")
    Map<String, Object> selectRatingStatsByMovieId(@Param("movieId") Long movieId);
}
