
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/product/Home.vue')
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/user/Login.vue')
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/user/Register.vue')
  },
  {
    path: '/user-center',
    name: 'UserCenter',
    component: () => import('../views/user/Center.vue')
  },
  {
    path: '/product/:id',
    name: 'ProductDetail',
    component: () => import('../views/product/Detail.vue')
  },
  {
    path: '/cart',
    name: 'Cart',
    component: () => import('../views/order/Cart.vue')
  },
  {
    path: '/orders',
    name: 'Orders',
    component: () => import('../views/order/Orders.vue')
  },
  {
    path: '/merchant',
    name: 'Merchant',
    component: () => import('../views/merchant/Center.vue')
  },
  {
    path: '/merchant/products',
    name: 'MerchantProducts',
    component: () => import('../views/merchant/Products.vue')
  },
  {
    path: '/merchant/publish',
    name: 'MerchantPublish',
    component: () => import('../views/merchant/Publish.vue')
  },
  {
    path: '/merchant/funds',
    name: 'MerchantFunds',
    component: () => import('../views/merchant/Funds.vue')
  },
  {
    path: '/merchant/wallet',
    name: 'MerchantWallet',
    component: () => import('../views/merchant/Wallet.vue')
  },
  {
    path: '/admin',
    name: 'Admin',
    component: () => import('../views/admin/Index.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const role = localStorage.getItem('role')

  // 管理员权限
  if (to.path.startsWith('/admin')) {
    if (!token) {
      next('/login')
      return
    }

    if (role !== 'ADMIN') {
      next('/')
      return
    }
  }

  // 商家权限
  if (to.path.startsWith('/merchant')) {
    if (!token) {
      next('/login')
      return
    }

    if (role !== 'MERCHANT') {
      next('/')
      return
    }
  }

  next()
})

export default router
