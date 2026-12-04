
import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  // 通过 Vite 代理访问 Spring Boot
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截器：自动添加 JWT，并处理请求格式
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')

    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    // FormData 上传图片时，不手动指定 Content-Type
    // 让浏览器自动生成 multipart/form-data 和 boundary
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type']
      delete config.headers['content-type']
    }

    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一处理错误
request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userId')
      localStorage.removeItem('username')
      localStorage.removeItem('role')

      ElMessage.error(message || '登录已失效，请重新登录')

      if (router.currentRoute.value.path !== '/login') {
        router.push('/login')
      }
    } else {
      ElMessage.error(message || '请求失败，请稍后重试')
    }

    return Promise.reject(error)
  }
)

export default request
