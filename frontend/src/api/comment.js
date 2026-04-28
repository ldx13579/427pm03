import request from './request'

export function addComment(data) {
  return request.post('/comments/add', data)
}

export function updateComment(data) {
  return request.put('/comments/update', data)
}

export function deleteComment(id) {
  return request.delete(`/comments/${id}`)
}

export function getCommentsByMovie(movieId, params) {
  return request.get(`/comments/movie/${movieId}`, { params })
}

export function getMyComments(params) {
  return request.get('/comments/my', { params })
}

export function likeComment(id) {
  return request.post(`/comments/${id}/like`)
}

export function toggleLike(id) {
  return request.post(`/comments/${id}/toggle-like`)
}
