import request from '@/utils/request'

export function listStudent(query) {
  return request({ url: '/projects/student/list', method: 'get', params: query })
}

export function getStudent(studentId) {
  return request({ url: '/projects/student/' + studentId, method: 'get' })
}

export function addStudent(data) {
  return request({ url: '/projects/student', method: 'post', data: data })
}

export function updateStudent(data) {
  return request({ url: '/projects/student', method: 'put', data: data })
}

export function delStudent(studentId) {
  return request({ url: '/projects/student/' + studentId, method: 'delete' })
}

export function getGroupsByClassId(classId) {
  return request({ url: '/projects/student/groups', method: 'get', params: { classId } })
}

export function updateGroupName(data) {
  return request({ url: '/projects/student/group/update', method: 'post', data: data })
}

export function removeGroup(data) {
  return request({ url: '/projects/student/group/remove', method: 'post', data: data })
}

export function syncExternalStudentSeats(params, externalAuthorization) {
  const headers = {}
  if (externalAuthorization) {
    headers['External-Authorization'] = externalAuthorization
  }
  return request({
    url: '/external/studentSeat/sync',
    method: 'post',
    params: params,
    headers: headers
  })
}

export function syncExternalStudentSeatsByClass(classId) {
  return request({
    url: '/external/studentSeat/syncByClass',
    method: 'post',
    params: { classId }
  })
}

export function syncExternalStudentCardsByClass(classId) {
  return request({
    url: '/external/studentCard/syncByClass',
    method: 'post',
    params: { classId }
  })
}

export function syncExternalClassrooms() {
  return request({
    url: '/external/classroom/sync',
    method: 'post'
  })
}

export function syncExternalCourseSchedule(params) {
  return request({
    url: '/external/courseSchedule/sync',
    method: 'post',
    params: params
  })
}
