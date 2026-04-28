import request from './request'

export function submitRating(data) {
  return request.post('/ratings/submit', data)
}

export function deleteRating(id) {
  return request.delete(`/ratings/${id}`)
}

export function getMyRatings(params) {
  return request.get('/ratings/my', { params })
}

export function getMyRatingByMovie(movieId) {
  return request.get(`/ratings/movie/${movieId}`)
}
