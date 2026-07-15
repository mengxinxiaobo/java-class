import request from '@/utils/request'

// 查询 PX 教室基础表，用于终端绑定教室
export function listPxClassroom() {
  return request({
    url: '/external/signage/classrooms',
    method: 'get'
  })
}
