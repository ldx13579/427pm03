package com.movie.service;

import com.movie.entity.Favorite;
import com.movie.entity.Movie;
import com.movie.entity.User;
import com.movie.exception.BusinessException;
import com.movie.repository.FavoriteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteRepository favoriteRepository;

    public List<Favorite> getFavoritesByUserId(Long userId) {
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public Favorite addFavorite(User user, Movie movie) {
        if (favoriteRepository.existsByUserAndMovie(user, movie)) {
            throw BusinessException.badRequest("电影已在收藏夹中");
        }

        Favorite favorite = new Favorite();
        favorite.setUser(user);
        favorite.setMovie(movie);
        return favoriteRepository.save(favorite);
    }

    @Transactional
    public void removeFavorite(User user, Movie movie) {
        if (!favoriteRepository.existsByUserAndMovie(user, movie)) {
            throw BusinessException.notFound("电影不在收藏夹中");
        }
        favoriteRepository.deleteByUserAndMovie(user, movie);
    }

    public boolean isFavorite(User user, Movie movie) {
        return favoriteRepository.existsByUserAndMovie(user, movie);
    }
}
