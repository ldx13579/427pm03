import request from './request'

export function getOverview() {
  return request.get('/admin/statistics/overview')
}

export function getRatingDistribution() {
  return request.get('/admin/statistics/rating-distribution')
}

export function getTopMovies(limit = 10) {
  return request.get('/admin/statistics/top-movies', { params: { limit } })
}

export function getGenreStats() {
  return request.get('/admin/statistics/genre-stats')
}

export function getRegionStats() {
  return request.get('/admin/statistics/region-stats')
}
