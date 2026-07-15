import request from '@/utils/request'

export function listClass(query) {
  return request({ url: '/projects/class/list', method: 'get', params: query })
}

export function getClass(classId) {
  return request({ url: '/projects/class/' + classId, method: 'get' })
}

export function addClass(data) {
  return request({ url: '/projects/class', method: 'post', data: data })
}

export function updateClass(data) {
  return request({ url: '/projects/class', method: 'put', data: data })
}

export function delClass(classId) {
  return request({ url: '/projects/class/' + classId, method: 'delete' })
}
