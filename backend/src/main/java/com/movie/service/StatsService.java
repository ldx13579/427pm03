package com.movie.service;

import com.movie.entity.Movie;
import com.movie.repository.MovieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class StatsService {

    @Autowired
    private MovieRepository movieRepository;

    public Map<String, Object> getMovieStats(Long movieId) {
        Map<String, Object> stats = new HashMap<>();
        
        Optional<Movie> movieOpt = movieRepository.findById(movieId);
        if (movieOpt.isPresent()) {
            Movie movie = movieOpt.get();
            stats.put("averageRating", movie.getAverageRating());
            stats.put("ratingCount", movie.getRatingCount());
            stats.put("viewCount", movie.getViewCount());
            
            Map<Integer, Long> ratingDistribution = new LinkedHashMap<>();
            for (int i = 1; i <= 10; i++) {
                ratingDistribution.put(i, movieRepository.countReviewsByRating(movieId, i));
            }
            stats.put("ratingDistribution", ratingDistribution);
        }
        
        return stats;
    }

    public Map<String, Object> getOverallStats() {
        Map<String, Object> stats = new HashMap<>();
        
        List<Movie> topRated = movieRepository.findTop10ByIsActiveTrueOrderByAverageRatingDesc();
        List<Movie> mostViewed = movieRepository.findTop10ByIsActiveTrueOrderByViewCountDesc();
        
        stats.put("topRatedMovies", topRated);
        stats.put("mostViewedMovies", mostViewed);
        
        return stats;
    }
}
