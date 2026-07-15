import request from '@/utils/request'

export function listAppVersion(query) {
  return request({ url: '/projects/appUpdate/version/list', method: 'get', params: query })
}

export function getAppVersion(versionId) {
  return request({ url: '/projects/appUpdate/version/' + versionId, method: 'get' })
}

export function addAppVersion(data) {
  return request({ url: '/projects/appUpdate/version', method: 'post', data })
}

export function updateAppVersion(data) {
  return request({ url: '/projects/appUpdate/version', method: 'put', data })
}

export function deleteAppVersion(versionId) {
  return request({ url: '/projects/appUpdate/version/' + versionId, method: 'delete' })
}

export function pushAppVersion(versionId, terminalId) {
  return request({
    url: '/projects/appUpdate/version/' + versionId + '/push',
    method: 'post',
    params: { terminalId }
  })
}

export function pushAppVersions(versionId, terminalIds) {
  return request({
    url: '/projects/appUpdate/version/' + versionId + '/pushBatch',
    method: 'post',
    data: terminalIds
  })
}

export function listAppUpdateTask(query) {
  return request({ url: '/projects/appUpdate/task/list', method: 'get', params: query })
}
