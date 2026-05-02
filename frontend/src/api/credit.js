import request from './request'

export function getMyCreditInfo() {
  return request.get('/credit/my')
}

export function canPostComment() {
  return request.get('/credit/check-post')
}
