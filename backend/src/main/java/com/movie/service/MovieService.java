package com.movie.service;

import com.movie.dto.MovieRequest;
import com.movie.entity.Movie;
import com.movie.exception.BusinessException;
import com.movie.repository.MovieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MovieService {

    @Autowired
    private MovieRepository movieRepository;

    public Page<Movie> getAllActiveMovies(Pageable pageable) {
        return movieRepository.findByIsActiveTrue(pageable);
    }

    public Page<Movie> getMoviesByGenreAndRegion(String genre, String region, Pageable pageable) {
        return movieRepository.findByGenreAndRegion(genre, region, pageable);
    }

    public Optional<Movie> getMovieById(Long id) {
        return movieRepository.findById(id);
    }

    @Transactional
    public Movie createMovie(MovieRequest request) {
        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setPoster(request.getPoster());
        movie.setDirector(request.getDirector());
        movie.setActors(request.getActors());
        movie.setGenre(request.getGenre());
        movie.setRegion(request.getRegion());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setDuration(request.getDuration());
        return movieRepository.save(movie);
    }

    @Transactional
    public Movie updateMovie(Long id, MovieRequest request) {
        if (!movieRepository.existsById(id)) {
            throw BusinessException.notFound("电影不存在");
        }
        
        return movieRepository.findById(id)
                .map(movie -> {
                    if (request.getTitle() != null) {
                        movie.setTitle(request.getTitle());
                    }
                    if (request.getDescription() != null) {
                        movie.setDescription(request.getDescription());
                    }
                    if (request.getPoster() != null) {
                        movie.setPoster(request.getPoster());
                    }
                    if (request.getDirector() != null) {
                        movie.setDirector(request.getDirector());
                    }
                    if (request.getActors() != null) {
                        movie.setActors(request.getActors());
                    }
                    if (request.getGenre() != null) {
                        movie.setGenre(request.getGenre());
                    }
                    if (request.getRegion() != null) {
                        movie.setRegion(request.getRegion());
                    }
                    if (request.getReleaseDate() != null) {
                        movie.setReleaseDate(request.getReleaseDate());
                    }
                    if (request.getDuration() != null) {
                        movie.setDuration(request.getDuration());
                    }
                    return movieRepository.save(movie);
                })
                .orElseThrow(() -> BusinessException.notFound("电影不存在"));
    }

    @Transactional
    public void deleteMovie(Long id) {
        if (!movieRepository.existsById(id)) {
            throw BusinessException.notFound("电影不存在");
        }
        movieRepository.deleteById(id);
    }

    @Transactional
    public Movie toggleMovieStatus(Long id) {
        if (!movieRepository.existsById(id)) {
            throw BusinessException.notFound("电影不存在");
        }
        
        return movieRepository.findById(id)
                .map(movie -> {
                    movie.setActive(!movie.isActive());
                    return movieRepository.save(movie);
                })
                .orElseThrow(() -> BusinessException.notFound("电影不存在"));
    }

    @Transactional
    public void incrementViewCount(Long id) {
        if (!movieRepository.existsById(id)) {
            throw BusinessException.notFound("电影不存在");
        }
        
        movieRepository.findById(id).ifPresent(movie -> {
            movie.setViewCount(movie.getViewCount() + 1);
            movieRepository.save(movie);
        });
    }

    public List<Movie> getTopRatedMovies() {
        return movieRepository.findTop10ByIsActiveTrueOrderByAverageRatingDesc();
    }

    public List<Movie> getMostViewedMovies() {
        return movieRepository.findTop10ByIsActiveTrueOrderByViewCountDesc();
    }
}
