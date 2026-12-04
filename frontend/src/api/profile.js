
import request from './request'

// 获取当前登录用户的个人资料
export function getMyProfile() {
  return request({
    url: '/user/profile',
    method: 'get'
  })
}

// 修改当前登录用户的个人资料
export function updateMyProfile(data) {
  return request({
    url: '/user/profile',
    method: 'put',
    data
  })
}

// 修改当前登录用户的密码
export function changeMyPassword(data) {
  return request({
    url: '/user/password',
    method: 'put',
    data
  })
}
