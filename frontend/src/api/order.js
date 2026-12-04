
import request from './request'

// 从购物车创建订单，支持积分抵扣和线下见面信息
export function createOrder(data) {
  return request({
    url: '/order/create',
    method: 'post',
    data
  })
}

// 查询当前买家的订单
export function getMyOrders() {
  return request({
    url: '/order/my',
    method: 'get'
  })
}

// 查询当前卖家的订单
export function getSellerOrders() {
  return request({
    url: '/order/seller',
    method: 'get'
  })
}

// 查询订单详情
export function getOrderDetail(id) {
  return request({
    url: `/order/${id}`,
    method: 'get'
  })
}

// 买家取消订单
export function cancelOrder(id) {
  return request({
    url: `/order/cancel/${id}`,
    method: 'put'
  })
}

// 卖家确认接单
export function acceptOrder(id) {
  return request({
    url: `/order/accept/${id}`,
    method: 'put'
  })
}

// 卖家拒绝订单
export function rejectOrder(id) {
  return request({
    url: `/order/reject/${id}`,
    method: 'put'
  })
}

// 买家确认收货
export function confirmReceipt(id) {
  return request({
    url: `/order/confirm-receipt/${id}`,
    method: 'put'
  })
}

// 立即购买：直接购买当前商品，不经过购物车
export function buyNow(data) {
  return request({
    url: '/order/buy-now',
    method: 'post',
    data
  })
}