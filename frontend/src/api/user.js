import request from './request'

export function getProfile() {
  return request.get('/users/profile')
}

export function updateProfile(data) {
  return request.put('/users/profile', data)
}

export function getMyFavorites(params) {
  return request.get('/users/favorites', { params })
}

export function toggleFavorite(movieId) {
  return request.post(`/users/favorites/${movieId}`)
}

export function checkFavorite(movieId) {
  return request.get(`/users/favorites/check/${movieId}`)
}

export function getUserStats() {
  return request.get('/users/stats')
}
