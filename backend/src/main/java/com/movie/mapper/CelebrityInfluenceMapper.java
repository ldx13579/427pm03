package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.CelebrityInfluence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CelebrityInfluenceMapper extends BaseMapper<CelebrityInfluence> {

    @Select("SELECT " +
            "    TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(m.director, ',', n.n), ',', -1)) as name, " +
            "    'DIRECTOR' as type, " +
            "    COUNT(*) as movie_count, " +
            "    AVG(m.avg_rating) as avg_rating, " +
            "    STDDEV(m.avg_rating) as rating_stddev, " +
            "    SUM(m.box_office) as total_box_office, " +
            "    AVG(m.box_office) as avg_box_office " +
            "FROM movie m " +
            "CROSS JOIN (SELECT 1 as n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5) n " +
            "WHERE m.deleted = 0 AND m.status = 1 " +
            "  AND m.director IS NOT NULL AND TRIM(m.director) != '' " +
            "  AND TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(m.director, ',', n.n), ',', -1)) != '' " +
            "GROUP BY name " +
            "HAVING movie_count >= 2 " +
            "ORDER BY avg_rating DESC")
    List<Map<String, Object>> calculateDirectorInfluence();

    @Select("SELECT " +
            "    TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(m.actors, ',', n.n), ',', -1)) as name, " +
            "    'ACTOR' as type, " +
            "    COUNT(*) as movie_count, " +
            "    AVG(m.avg_rating) as avg_rating, " +
            "    STDDEV(m.avg_rating) as rating_stddev, " +
            "    SUM(m.box_office) as total_box_office, " +
            "    AVG(m.box_office) as avg_box_office " +
            "FROM movie m " +
            "CROSS JOIN (SELECT 1 as n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 " +
            "             UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10) n " +
            "WHERE m.deleted = 0 AND m.status = 1 " +
            "  AND m.actors IS NOT NULL AND TRIM(m.actors) != '' " +
            "  AND TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(m.actors, ',', n.n), ',', -1)) != '' " +
            "GROUP BY name " +
            "HAVING movie_count >= 2 " +
            "ORDER BY avg_rating DESC")
    List<Map<String, Object>> calculateActorInfluence();

    @Select("SELECT * FROM celebrity_influence WHERE name = #{name} AND type = #{type} AND deleted = 0")
    CelebrityInfluence findByNameAndType(@Param("name") String name, @Param("type") String type);
}
