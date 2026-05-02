import request from './request'

export function markAsSpoiler(commentId) {
  return request.post(`/spoilers/mark/${commentId}`)
}

export function unmarkAsSpoiler(commentId) {
  return request.post(`/spoilers/unmark/${commentId}`)
}

export function reportComment(commentId, reason, description) {
  return request.post(`/spoilers/report/${commentId}`, {
    reason,
    description
  })
}
