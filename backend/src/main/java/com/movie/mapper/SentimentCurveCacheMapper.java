package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.SentimentCurveCache;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SentimentCurveCacheMapper extends BaseMapper<SentimentCurveCache> {

    @Select("SELECT " +
            "  r.id as rating_id, " +
            "  r.user_id, " +
            "  r.score, " +
            "  r.create_time as rating_time, " +
            "  c.id as comment_id, " +
            "  c.sentiment_score, " +
            "  c.create_time as comment_time, " +
            "  c.content " +
            "FROM rating r " +
            "LEFT JOIN `comment` c ON r.user_id = c.user_id AND r.movie_id = c.movie_id " +
            "WHERE r.movie_id = #{movieId} AND r.deleted = 0 " +
            "ORDER BY r.create_time ASC")
    List<Map<String, Object>> getMovieRatingSentimentData(@Param("movieId") Long movieId);

    @Select("SELECT " +
            "  r.id as rating_id, " +
            "  r.user_id, " +
            "  r.score, " +
            "  r.create_time as rating_time, " +
            "  c.id as comment_id, " +
            "  c.sentiment_score, " +
            "  c.create_time as comment_time, " +
            "  c.content, " +
            "  m.id as movie_id, " +
            "  m.title as movie_title " +
            "FROM rating r " +
            "LEFT JOIN `comment` c ON r.user_id = c.user_id AND r.movie_id = c.movie_id " +
            "LEFT JOIN movie m ON r.movie_id = m.id " +
            "WHERE r.user_id = #{userId} AND r.movie_id = #{movieId} AND r.deleted = 0 " +
            "ORDER BY r.create_time ASC")
    List<Map<String, Object>> getUserMovieRatingSentimentData(
            @Param("userId") Long userId,
            @Param("movieId") Long movieId);

    @Select("SELECT " +
            "  r.id as rating_id, " +
            "  r.user_id, " +
            "  r.score, " +
            "  r.create_time as rating_time, " +
            "  c.id as comment_id, " +
            "  c.sentiment_score, " +
            "  c.create_time as comment_time, " +
            "  c.content, " +
            "  m.id as movie_id, " +
            "  m.title as movie_title " +
            "FROM rating r " +
            "LEFT JOIN `comment` c ON r.user_id = c.user_id AND r.movie_id = c.movie_id " +
            "LEFT JOIN movie m ON r.movie_id = m.id " +
            "WHERE r.user_id = #{userId} AND r.deleted = 0 " +
            "ORDER BY r.create_time ASC")
    List<Map<String, Object>> getUserAllRatingSentimentData(@Param("userId") Long userId);
}
