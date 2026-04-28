package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.AnomalyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface AnomalyRecordMapper extends BaseMapper<AnomalyRecord> {

    @Select("SELECT user_id, COUNT(*) as cnt, score, MIN(create_time) as earliest_time " +
            "FROM rating WHERE movie_id = #{movieId} AND deleted = 0 " +
            "AND create_time >= #{startTime} " +
            "GROUP BY user_id, score " +
            "HAVING COUNT(*) >= 1")
    List<Map<String, Object>> findRapidRatings(@Param("movieId") Long movieId, @Param("startTime") LocalDateTime startTime);

    @Select("SELECT score, COUNT(*) as cnt " +
            "FROM rating WHERE movie_id = #{movieId} AND deleted = 0 " +
            "AND (score = 1 OR score = 10) " +
            "GROUP BY score")
    List<Map<String, Object>> countExtremeRatings(@Param("movieId") Long movieId);
}
