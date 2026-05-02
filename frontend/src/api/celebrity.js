import request from './request'

export function getTopDirectors(limit = 10) {
  return request.get('/celebrity/top', { params: { type: 'DIRECTOR', limit } })
}

export function getTopActors(limit = 10) {
  return request.get('/celebrity/top', { params: { type: 'ACTOR', limit } })
}

export function getTopCelebrities(type, limit = 10) {
  return request.get('/celebrity/top', { params: { type, limit } })
}

export function getMovieCelebrities(director, actors) {
  return request.get('/celebrity/movie', { params: { director, actors } })
}

export function getCelebrityDetail(name, type) {
  return request.get('/celebrity/detail', { params: { name, type } })
}

export function refreshInfluence() {
  return request.post('/celebrity/refresh-all')
}
