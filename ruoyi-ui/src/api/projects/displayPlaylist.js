import request from '@/utils/request'

export function listDisplayPlaylist(query) {
  return request({ url: '/projects/displayPlaylist/list', method: 'get', params: query })
}

export function getDisplayPlaylist(playlistId) {
  return request({ url: '/projects/displayPlaylist/' + playlistId, method: 'get' })
}

export function addDisplayPlaylist(data) {
  return request({ url: '/projects/displayPlaylist', method: 'post', data })
}

export function updateDisplayPlaylist(data) {
  return request({ url: '/projects/displayPlaylist', method: 'put', data })
}

export function delDisplayPlaylist(playlistId) {
  return request({ url: '/projects/displayPlaylist/' + playlistId, method: 'delete' })
}
