import request from '@/utils/request'

// 查询教室管理列表
export function listRoom(query) {
  return request({
    url: '/projects/room/list',
    method: 'get',
    params: query
  })
}

// 查询教室管理详细
export function getRoom(roomId) {
  return request({
    url: '/projects/room/' + roomId,
    method: 'get'
  })
}

// 新增教室管理
export function addRoom(data) {
  return request({
    url: '/projects/room',
    method: 'post',
    data: data
  })
}

// 修改教室管理
export function updateRoom(data) {
  return request({
    url: '/projects/room',
    method: 'put',
    data: data
  })
}

// 删除教室管理
export function delRoom(roomId) {
  return request({
    url: '/projects/room/' + roomId,
    method: 'delete'
  })
}
