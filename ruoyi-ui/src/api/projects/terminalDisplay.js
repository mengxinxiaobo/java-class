import request from '@/utils/request'

export function listTerminalDisplay(query) {
  return request({ url: '/projects/terminalDisplay/list', method: 'get', params: query })
}

export function getTerminalDisplay(terminalId) {
  return request({ url: '/projects/terminalDisplay/' + terminalId, method: 'get' })
}

export function switchTerminalDisplay(data) {
  return request({ url: '/projects/terminalDisplay/mode', method: 'post', data })
}
