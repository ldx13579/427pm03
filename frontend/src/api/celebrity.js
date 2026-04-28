import request from './request'

export function getTopDirectors(limit = 10) {
  return request.get('/celebrity/top/directors', { params: { limit } })
}

export function getTopActors(limit = 10) {
  return request.get('/celebrity/top/actors', { params: { limit } })
}

export function getMovieCelebrities(director, actors) {
  return request.get('/celebrity/movie', { params: { director, actors } })
}

export function refreshInfluence() {
  return request.post('/celebrity/refresh')
}
