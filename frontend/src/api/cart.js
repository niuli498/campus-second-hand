
import request from './request'

// 查询当前用户购物车
export function getCart() {
  return request({
    url: '/cart',
    method: 'get'
  })
}

// 添加商品到购物车
export function addToCart(productId, quantity) {
  return request({
    url: '/cart/add',
    method: 'post',
    data: {
      productId,
      quantity
    }
  })
}

// 修改购物车商品数量
export function updateCartQuantity(id, quantity) {
  return request({
    url: `/cart/update/${id}`,
    method: 'put',
    data: {
      quantity
    }
  })
}

// 删除购物车商品
export function deleteCartItem(id) {
  return request({
    url: `/cart/delete/${id}`,
    method: 'delete'
  })
}

// 清空购物车
export function clearCart() {
  return request({
    url: '/cart/clear',
    method: 'delete'
  })
}
