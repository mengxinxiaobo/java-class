import request from '@/utils/request'

// 向选中的在线终端下发主屏背光控制指令
export function sendTerminalScreenCommand(data) {
  return request({
    url: '/system/terminal/screen/command',
    method: 'post',
    data
  })
}
