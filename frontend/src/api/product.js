
import request from './request'

// 获取在售商品
export function getOnSaleProducts() {
  return request({
    url: '/product/on-sale',
    method: 'get'
  })
}

// 获取已售罄商品
export function getSoldProducts() {
  return request({
    url: '/product/sold',
    method: 'get'
  })
}

// 获取已下架商品
export function getOffSaleProducts() {
  return request({
    url: '/product/off-sale',
    method: 'get'
  })
}

// 商家查询自己的全部商品（包含待审核、审核拒绝等状态）
export function getMyMerchantProducts() {
  return request({
    url: '/product/merchant/my-products',
    method: 'get'
  })
}

// 商品搜索和排序
export function searchProducts(params) {
  return request({
    url: '/product/search',
    method: 'get',
    params
  })
}

// 根据商品 ID 获取商品详情
export function getProductDetail(productId) {
  return request({
    url: `/product/detail/${productId}`,
    method: 'get'
  })
}

// 根据商品 ID 获取商品评价
export function getProductReviews(productId) {
  return request({
    url: `/product/reviews/${productId}`,
    method: 'get'
  })
}

// 商家下架自己的商品
export function takeOffProduct(productId) {
  return request({
    url: `/product/off-sale/${productId}`,
    method: 'put'
  })
}

// 商家重新上架自己的商品
export function putOnProduct(productId) {
  return request({
    url: `/product/on-sale/${productId}`,
    method: 'put'
  })
}
