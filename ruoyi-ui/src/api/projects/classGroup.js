import request from '@/utils/request'

export function listClassGroup(query) {
  return request({ url: '/projects/class/group/list', method: 'get', params: query })
}

export function getClassGroup(groupId) {
  return request({ url: '/projects/class/group/' + groupId, method: 'get' })
}

export function addClassGroup(data) {
  return request({ url: '/projects/class/group', method: 'post', data: data })
}

export function updateClassGroup(data) {
  return request({ url: '/projects/class/group', method: 'put', data: data })
}

export function delClassGroup(groupId) {
  return request({ url: '/projects/class/group/' + groupId, method: 'delete' })
}
