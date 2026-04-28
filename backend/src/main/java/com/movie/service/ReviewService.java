package com.movie.service;

import com.movie.dto.ReviewRequest;
import com.movie.entity.Movie;
import com.movie.entity.Review;
import com.movie.entity.User;
import com.movie.exception.BusinessException;
import com.movie.repository.MovieRepository;
import com.movie.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private MovieRepository movieRepository;

    public List<Review> getReviewsByUserId(Long userId) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Review> getReviewsByMovieId(Long movieId) {
        return reviewRepository.findByMovieIdOrderByCreatedAtDesc(movieId);
    }

    public Optional<Review> getReviewById(Long id) {
        return reviewRepository.findById(id);
    }

    @Transactional
    public Review createReview(User user, Movie movie, ReviewRequest request) {
        if (reviewRepository.existsByUserAndMovie(user, movie)) {
            throw new RuntimeException("You have already reviewed this movie");
        }

        Review review = new Review();
        review.setUser(user);
        review.setMovie(movie);
        review.setRating(request.getRating());
        review.setComment(request.getComment());

        Review savedReview = reviewRepository.save(review);
        updateMovieRating(movie);

        return savedReview;
    }

    @Transactional
    public Review updateReview(Long id, ReviewRequest request) {
        if (!reviewRepository.existsById(id)) {
            throw BusinessException.notFound("评论不存在");
        }
        
        return reviewRepository.findById(id)
                .map(review -> {
                    if (request.getRating() != null) {
                        review.setRating(request.getRating());
                    }
                    if (request.getComment() != null) {
                        review.setComment(request.getComment());
                    }
                    Review updatedReview = reviewRepository.save(review);
                    updateMovieRating(review.getMovie());
                    return updatedReview;
                })
                .orElseThrow(() -> BusinessException.notFound("评论不存在"));
    }

    @Transactional
    public void deleteReview(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw BusinessException.notFound("评论不存在");
        }
        
        reviewRepository.findById(id).ifPresent(review -> {
            Movie movie = review.getMovie();
            reviewRepository.delete(review);
            updateMovieRating(movie);
        });
    }

    private void updateMovieRating(Movie movie) {
        List<Review> reviews = reviewRepository.findByMovieIdOrderByCreatedAtDesc(movie.getId());
        
        if (reviews.isEmpty()) {
            movie.setAverageRating(0.0);
            movie.setRatingCount(0);
        } else {
            double total = reviews.stream()
                    .mapToInt(Review::getRating)
                    .sum();
            double average = total / reviews.size();
            
            movie.setAverageRating(Math.round(average * 10.0) / 10.0);
            movie.setRatingCount(reviews.size());
        }
        
        movieRepository.save(movie);
    }
}
