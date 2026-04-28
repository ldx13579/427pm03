package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.dto.UserUpdateDTO;
import com.movie.entity.Comment;
import com.movie.entity.Favorite;
import com.movie.entity.Movie;
import com.movie.entity.Rating;
import com.movie.entity.User;
import com.movie.mapper.CommentMapper;
import com.movie.mapper.FavoriteMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.RatingMapper;
import com.movie.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Transactional
    public User updateUserInfo(Long userId, UserUpdateDTO userUpdateDTO) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if (userUpdateDTO.getNickname() != null) {
            user.setNickname(userUpdateDTO.getNickname());
        }
        if (userUpdateDTO.getEmail() != null) {
            user.setEmail(userUpdateDTO.getEmail());
        }
        if (userUpdateDTO.getAvatar() != null) {
            user.setAvatar(userUpdateDTO.getAvatar());
        }

        userMapper.updateById(user);
        user.setPassword(null);
        return user;
    }

    @Transactional
    public void toggleFavorite(Long userId, Long movieId) {
        QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("movie_id", movieId);
        Favorite favorite = favoriteMapper.selectOne(queryWrapper);

        if (favorite != null) {
            favoriteMapper.deleteById(favorite.getId());
        } else {
            Movie movie = movieMapper.selectById(movieId);
            if (movie == null) {
                throw new RuntimeException("电影不存在");
            }

            Favorite newFavorite = new Favorite();
            newFavorite.setUserId(userId);
            newFavorite.setMovieId(movieId);
            favoriteMapper.insert(newFavorite);
        }
    }

    public Page<Map<String, Object>> getMyFavorites(Long userId, Integer pageNum, Integer pageSize) {
        Page<Favorite> favoritePage = new Page<>(pageNum, pageSize);
        QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        Page<Favorite> favorites = favoriteMapper.selectPage(favoritePage, queryWrapper);

        Page<Map<String, Object>> result = new Page<>(pageNum, pageSize, favorites.getTotal());
        List<Map<String, Object>> records = favorites.getRecords().stream()
                .map(favorite -> {
                    Map<String, Object> map = new HashMap<>();
                    Movie movie = movieMapper.selectById(favorite.getMovieId());
                    if (movie != null) {
                        map.put("favoriteId", favorite.getId());
                        map.put("movieId", movie.getId());
                        map.put("title", movie.getTitle());
                        map.put("poster", movie.getPoster());
                        map.put("avgRating", movie.getAvgRating());
                        map.put("ratingCount", movie.getRatingCount());
                        map.put("genre", movie.getGenre());
                        map.put("favoriteTime", favorite.getCreateTime());
                    }
                    return map;
                })
                .filter(m -> !m.isEmpty())
                .toList();
        result.setRecords(records);
        return result;
    }

    public boolean isFavorite(Long userId, Long movieId) {
        QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("movie_id", movieId);
        return favoriteMapper.selectOne(queryWrapper) != null;
    }

    public Map<String, Object> getUserStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        QueryWrapper<Rating> ratingQuery = new QueryWrapper<>();
        ratingQuery.eq("user_id", userId);
        stats.put("ratingCount", ratingMapper.selectCount(ratingQuery));

        QueryWrapper<Comment> commentQuery = new QueryWrapper<>();
        commentQuery.eq("user_id", userId);
        stats.put("commentCount", commentMapper.selectCount(commentQuery));

        QueryWrapper<Favorite> favoriteQuery = new QueryWrapper<>();
        favoriteQuery.eq("user_id", userId);
        stats.put("favoriteCount", favoriteMapper.selectCount(favoriteQuery));

        return stats;
    }
}
