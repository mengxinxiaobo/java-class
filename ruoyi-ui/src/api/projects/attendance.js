import request from '@/utils/request'

// 查询本地 PX 教室。
export function listAttendanceClassrooms() {
  return request({ url: '/external/attendance/classrooms', method: 'get' })
}

// 实时查询对方系统的教室排课。
export function listAttendanceCourses(params) {
  return request({ url: '/external/attendance/courses', method: 'get', params })
}

// 查询应到学员及其本地签到结果。
export function listAttendance(params) {
  return request({ url: '/external/attendance/list', method: 'get', params })
}

// 管理员手动补签或修改签到状态。
export function manualUpdateAttendance(data) {
  return request({ url: '/external/attendance/manualUpdate', method: 'post', data })
}

// 管理员批量修改同一课程中多名学员的签到状态。
export function manualBatchUpdateAttendance(data) {
  return request({ url: '/external/attendance/manualBatchUpdate', method: 'post', data })
}
