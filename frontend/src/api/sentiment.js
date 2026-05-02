import request from './request'

export function getMovieSentimentCurve(movieId) {
  return request.get(`/sentiment/movie/${movieId}/curve`)
}

export function getMovieSentimentStats(movieId) {
  return request.get(`/sentiment/movie/${movieId}/stats`)
}

export function getUserSentimentCurve() {
  return request.get('/sentiment/user/curve')
}

export function getMovieAverageEmotionCurve(movieId) {
  return request.get(`/sentiment-curve/movie/${movieId}/average`)
}

export function getUserEmotionCurve() {
  return request.get('/sentiment-curve/user')
}

export function getCombinedEmotionCurve(movieId) {
  return request.get(`/sentiment-curve/movie/${movieId}/combined`)
}
