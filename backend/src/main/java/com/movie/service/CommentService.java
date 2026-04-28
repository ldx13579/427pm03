package com.movie.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.dto.CommentDTO;
import com.movie.entity.Comment;
import com.movie.entity.Movie;
import com.movie.entity.Report;
import com.movie.mapper.CommentMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.ReportMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
public class CommentService {

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private ReportMapper reportMapper;

    @Autowired
    private SentimentService sentimentService;

    @Transactional
    public Comment addComment(Long userId, CommentDTO commentDTO) {
        Movie movie = movieMapper.selectById(commentDTO.getMovieId());
        if (movie == null) {
            throw new RuntimeException("电影不存在，无法发表短评");
        }

        Comment comment = new Comment();
        BeanUtils.copyProperties(commentDTO, comment);
        comment.setUserId(userId);
        comment.setLikes(0);
        comment.setIsSpoiler(0);
        comment.setReportCount(0);
        comment.setReportStatus(0);

        double sentimentScore = sentimentService.analyzeSentiment(comment.getContent());
        comment.setSentimentScore(sentimentScore);

        commentMapper.insert(comment);
        return comment;
    }

    @Transactional
    public Comment updateComment(Long userId, CommentDTO commentDTO) {
        Comment existComment = commentMapper.selectById(commentDTO.getId());
        if (existComment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!existComment.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改他人短评");
        }

        existComment.setContent(commentDTO.getContent());

        double sentimentScore = sentimentService.analyzeSentiment(commentDTO.getContent());
        existComment.setSentimentScore(sentimentScore);

        commentMapper.updateById(existComment);
        return existComment;
    }

    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除他人短评");
        }

        commentMapper.deleteById(commentId);
    }

    public Page<Comment> getCommentsByMovie(Long movieId, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .orderByDesc("likes", "create_time");
        return commentMapper.selectPage(page, queryWrapper);
    }

    public Page<Comment> getMyComments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return commentMapper.selectPage(page, queryWrapper);
    }

    @Transactional
    public void likeComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        comment.setLikes(comment.getLikes() == null ? 1 : comment.getLikes() + 1);
        commentMapper.updateById(comment);
    }

    @Transactional
    public Comment markAsSpoiler(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权标记他人短评");
        }

        comment.setIsSpoiler(1);
        commentMapper.updateById(comment);
        return comment;
    }

    @Transactional
    public Comment unmarkAsSpoiler(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改他人短评");
        }

        comment.setIsSpoiler(0);
        commentMapper.updateById(comment);
        return comment;
    }

    @Transactional
    public void reportComment(Long userId, Long commentId, String reason, String description) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("短评不存在");
        }
        if (comment.getUserId().equals(userId)) {
            throw new RuntimeException("不能举报自己的短评");
        }

        Report report = new Report();
        report.setUserId(userId);
        report.setCommentId(commentId);
        report.setReason(reason);
        report.setDescription(description);
        report.setStatus(0);
        reportMapper.insert(report);

        comment.setReportCount((comment.getReportCount() == null ? 0 : comment.getReportCount()) + 1);
        commentMapper.updateById(comment);

        log.info("用户 {} 举报短评 {}，原因：{}", userId, commentId, reason);
    }

    public List<Map<String, Object>> getSentimentCurveByMovie(Long movieId) {
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .isNotNull("sentiment_score")
                .orderByAsc("create_time");

        List<Comment> comments = commentMapper.selectList(queryWrapper);

        List<Map<String, Object>> curve = new ArrayList<>();
        int interval = Math.max(1, comments.size() / 20);

        for (int i = 0; i < comments.size(); i++) {
            if (i % interval == 0 || i == comments.size() - 1) {
                Comment comment = comments.get(i);
                Map<String, Object> point = new HashMap<>();
                point.put("index", i + 1);
                point.put("sentiment", comment.getSentimentScore());
                point.put("time", comment.getCreateTime());
                point.put("commentId", comment.getId());
                curve.add(point);
            }
        }

        return curve;
    }

    public List<Map<String, Object>> getUserSentimentCurve(Long userId) {
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .isNotNull("sentiment_score")
                .orderByAsc("create_time");

        List<Comment> comments = commentMapper.selectList(queryWrapper);

        List<Map<String, Object>> curve = new ArrayList<>();

        for (int i = 0; i < comments.size(); i++) {
            Comment comment = comments.get(i);
            Map<String, Object> point = new HashMap<>();
            point.put("index", i + 1);
            point.put("sentiment", comment.getSentimentScore());
            point.put("time", comment.getCreateTime());
            point.put("movieId", comment.getMovieId());
            point.put("commentId", comment.getId());
            curve.add(point);
        }

        return curve;
    }

    public Map<String, Object> getSentimentStatsByMovie(Long movieId) {
        QueryWrapper<Comment> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("movie_id", movieId)
                .isNotNull("sentiment_score");

        List<Comment> comments = commentMapper.selectList(queryWrapper);

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", comments.size());

        if (comments.isEmpty()) {
            stats.put("avgSentiment", 0.5);
            stats.put("positiveCount", 0);
            stats.put("neutralCount", 0);
            stats.put("negativeCount", 0);
            return stats;
        }

        double sum = 0;
        int positiveCount = 0;
        int neutralCount = 0;
        int negativeCount = 0;

        for (Comment comment : comments) {
            Double score = comment.getSentimentScore();
            if (score != null) {
                sum += score;
                if (score >= 0.55) {
                    positiveCount++;
                } else if (score >= 0.45) {
                    neutralCount++;
                } else {
                    negativeCount++;
                }
            }
        }

        stats.put("avgSentiment", sum / comments.size());
        stats.put("positiveCount", positiveCount);
        stats.put("neutralCount", neutralCount);
        stats.put("negativeCount", negativeCount);

        return stats;
    }
}
