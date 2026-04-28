import request from './request'

export function getTrustRatingInfo(movieId) {
  return request.get(`/trust-rating/movie/${movieId}`)
}

export function detectAnomalies(movieId) {
  return request.post(`/trust-rating/detect/${movieId}`)
}
