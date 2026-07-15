import request from '@/utils/request'

export function listDisplayMedia(query) {
  return request({ url: '/projects/displayMedia/list', method: 'get', params: query })
}

export function getDisplayMedia(mediaId) {
  return request({ url: '/projects/displayMedia/' + mediaId, method: 'get' })
}

export function addDisplayMedia(data) {
  return request({ url: '/projects/displayMedia', method: 'post', data })
}

export function updateDisplayMedia(data) {
  return request({ url: '/projects/displayMedia', method: 'put', data })
}

export function delDisplayMedia(mediaId) {
  return request({ url: '/projects/displayMedia/' + mediaId, method: 'delete' })
}

export function uploadDisplayMedia(data) {
  return request({
    url: '/projects/displayMedia/upload',
    method: 'post',
    data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
