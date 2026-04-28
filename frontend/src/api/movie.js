import request from './request'

export function getMovieList(params) {
  return request.get('/movies/list', { params })
}

export function getMovieDetail(id) {
  return request.get(`/movies/detail/${id}`)
}

export function getTopMovies(limit = 10) {
  return request.get('/movies/top', { params: { limit } })
}

export function getRatingDistribution(id) {
  return request.get(`/movies/${id}/rating-distribution`)
}

export function getAdminMovieList(params) {
  return request.get('/admin/movies/list', { params })
}

export function getAdminMovieDetail(id) {
  return request.get(`/admin/movies/${id}`)
}

export function addMovie(data) {
  return request.post('/admin/movies/add', data)
}

export function updateMovie(data) {
  return request.put('/admin/movies/update', data)
}

export function deleteMovie(id) {
  return request.delete(`/admin/movies/${id}`)
}

export function updateMovieStatus(id, status) {
  return request.put(`/admin/movies/${id}/status`, null, { params: { status } })
}
