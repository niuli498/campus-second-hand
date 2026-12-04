
import request from './request'

// 查询当前登录用户的钱包信息
export function getWallet() {
  return request({
    url: '/wallet',
    method: 'get'
  })
}

// 查询当前登录用户的钱包流水
export function getWalletTransactions(params = {}) {
  return request({
    url: '/wallet/transactions',
    method: 'get',
    params
  })
}
