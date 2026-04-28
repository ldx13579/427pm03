package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Movie;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface MovieMapper extends BaseMapper<Movie> {

    @Select("SELECT score, COUNT(*) as count FROM rating WHERE movie_id = #{movieId} AND deleted = 0 GROUP BY score ORDER BY score")
    List<Map<String, Object>> selectRatingDistribution(@Param("movieId") Long movieId);

    @Select("SELECT m.*, " +
            "(SELECT COUNT(*) FROM rating r WHERE r.movie_id = m.id AND r.deleted = 0) as rating_count, " +
            "(SELECT AVG(r.score) FROM rating r WHERE r.movie_id = m.id AND r.deleted = 0) as avg_rating " +
            "FROM movie m WHERE m.deleted = 0 AND m.status = 1 " +
            "ORDER BY avg_rating DESC, rating_count DESC " +
            "LIMIT #{limit}")
    List<Movie> selectTopMovies(@Param("limit") Integer limit);
}
