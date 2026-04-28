package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.GenreRatingBaseline;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface GenreRatingBaselineMapper extends BaseMapper<GenreRatingBaseline> {

    @Select("SELECT " +
            "  m.genre, " +
            "  COUNT(DISTINCT m.id) as movie_count, " +
            "  AVG(r_one.one_count * 1.0 / r.total.total_count) as avg_one_ratio, " +
            "  AVG(r_ten.ten_count * 1.0 / r.total.total_count) as avg_ten_ratio, " +
            "  STDDEV(r_one.one_count * 1.0 / r.total.total_count) as std_one_ratio, " +
            "  STDDEV(r_ten.ten_count * 1.0 / r.total.total_count) as std_ten_ratio " +
            "FROM movie m " +
            "LEFT JOIN ( " +
            "  SELECT movie_id, COUNT(*) as one_count FROM rating " +
            "  WHERE score = 1 AND deleted = 0 AND is_anomalous = 0 GROUP BY movie_id " +
            ") r_one ON m.id = r_one.movie_id " +
            "LEFT JOIN ( " +
            "  SELECT movie_id, COUNT(*) as ten_count FROM rating " +
            "  WHERE score = 10 AND deleted = 0 AND is_anomalous = 0 GROUP BY movie_id " +
            ") r_ten ON m.id = r_ten.movie_id " +
            "LEFT JOIN ( " +
            "  SELECT movie_id, COUNT(*) as total_count FROM rating " +
            "  WHERE deleted = 0 AND is_anomalous = 0 GROUP BY movie_id " +
            ") r_total ON m.id = r_total.movie_id " +
            "WHERE m.deleted = 0 AND m.genre IS NOT NULL AND r_total.total_count >= 20 " +
            "GROUP BY m.genre " +
            "HAVING movie_count >= 3")
    List<Map<String, Object>> calculateGenreBaselines();

    @Select("SELECT * FROM genre_rating_baseline WHERE genre = #{genre} AND deleted = 0 LIMIT 1")
    GenreRatingBaseline findByGenre(@Param("genre") String genre);
}
