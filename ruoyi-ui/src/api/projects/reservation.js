import request from '@/utils/request'

// 查询预约信息列表
export function listReservation(query) {
  return request({
    url: '/projects/reservation/list',
    method: 'get',
    params: query
  })
}

// 查询预约信息详细
export function getReservation(reservationId) {
  return request({
    url: '/projects/reservation/' + reservationId,
    method: 'get'
  })
}

// 新增预约信息
export function addReservation(data) {
  return request({
    url: '/projects/reservation',
    method: 'post',
    data: data
  })
}

// 修改预约信息
export function updateReservation(data) {
  return request({
    url: '/projects/reservation',
    method: 'put',
    data: data
  })
}

// 删除预约信息
export function delReservation(reservationId) {
  return request({
    url: '/projects/reservation/' + reservationId,
    method: 'delete'
  })
}

// 推送预约信息
export function pushReservationNow(reservationId) {
  return request({
    url: '/projects/reservation/pushNow/' + reservationId,
    method: 'post'
  })
}
