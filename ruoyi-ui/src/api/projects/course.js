import request from '@/utils/request'

export function listCourse(query) {
  return request({
    url: '/projects/courseManage/list',
    method: 'get',
    params: query
  })
}

export function getCourse(courseId) {
  return request({
    url: '/projects/courseManage/' + courseId,
    method: 'get'
  })
}

export function courseOptions(query) {
  return request({
    url: '/projects/courseManage/options',
    method: 'get',
    params: query
  })
}

export function addCourse(data) {
  return request({
    url: '/projects/courseManage',
    method: 'post',
    data: data
  })
}

export function updateCourse(data) {
  return request({
    url: '/projects/courseManage',
    method: 'put',
    data: data
  })
}

export function delCourse(courseId) {
  return request({
    url: '/projects/courseManage/' + courseId,
    method: 'delete'
  })
}

export function bindCourseStudents(data) {
  return request({
    url: '/projects/courseManage/bindStudents',
    method: 'post',
    data: data
  })
}

export function pushCourseNow() {
  return request({
    url: '/projects/courseManage/pushNow',
    method: 'post'
  })
}
