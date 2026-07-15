import request from '@/utils/request'

// 查询终端设备列表
export function listTerminal(query) {
  return request({
    url: '/system/terminal/list',
    method: 'get',
    params: query
  })
}

// 查询终端设备详细
export function getTerminal(terminalId) {
  return request({
    url: '/system/terminal/' + terminalId,
    method: 'get'
  })
}

// 新增终端设备
export function addTerminal(data) {
  return request({
    url: '/system/terminal',
    method: 'post',
    data: data
  })
}

// 修改终端设备
export function updateTerminal(data) {
  return request({
    url: '/system/terminal',
    method: 'put',
    data: data
  })
}

// 同步终端课程/公告
export function syncTerminal(terminalId) {
  return request({
    url: '/system/terminal/' + terminalId + '/sync',
    method: 'post'
  })
}

// 同步所有在线终端课程/公告
export function syncOnlineTerminal() {
  return request({
    url: '/system/terminal/syncOnline',
    method: 'post'
  })
}

// 删除终端设备
export function delTerminal(terminalId) {
  return request({
    url: '/system/terminal/' + terminalId,
    method: 'delete'
  })
}
