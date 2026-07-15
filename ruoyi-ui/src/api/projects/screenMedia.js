import request from '@/utils/request'

export function listScreenMedia(query) {
  return request({
    url: '/projects/screenMedia/list',
    method: 'get',
    params: query
  })
}

export function getScreenMedia(mediaId) {
  return request({
    url: '/projects/screenMedia/' + mediaId,
    method: 'get'
  })
}

export function addScreenMedia(data) {
  return request({
    url: '/projects/screenMedia',
    method: 'post',
    data: data
  })
}

export function updateScreenMedia(data) {
  return request({
    url: '/projects/screenMedia',
    method: 'put',
    data: data
  })
}

export function delScreenMedia(mediaId) {
  return request({
    url: '/projects/screenMedia/' + mediaId,
    method: 'delete'
  })
}

export function pushScreenMedia(params) {
  return request({
    url: '/projects/screenMedia/pushNow',
    method: 'post',
    params: params
  })
}
