package com.movie.repository;

import com.movie.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findByIsActiveTrue(Pageable pageable);
    
    @Query("SELECT m FROM Movie m WHERE m.isActive = true AND " +
           "(:genre IS NULL OR m.genre LIKE %:genre%) AND " +
           "(:region IS NULL OR m.region LIKE %:region%)")
    Page<Movie> findByGenreAndRegion(
            @Param("genre") String genre,
            @Param("region") String region,
            Pageable pageable
    );
    
    List<Movie> findTop10ByIsActiveTrueOrderByAverageRatingDesc();
    
    List<Movie> findTop10ByIsActiveTrueOrderByViewCountDesc();
    
    @Query("SELECT COUNT(r) FROM Review r WHERE r.movie.id = :movieId AND r.rating = :rating")
    Long countReviewsByRating(@Param("movieId") Long movieId, @Param("rating") Integer rating);
}
