import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, openLogin } from '../store/auth'

// 支持部署到子路径（如 /plot/），本地开发时 BASE_URL 仍是 '/'
const apiBase = `${import.meta.env.BASE_URL}api`.replace(/\/{2,}/g, '/')

const http = axios.create({
  baseURL: apiBase,
  timeout: 15000
})

// 写操作带上令牌；游客没有令牌，后端会拒绝
http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers['X-Auth-Token'] = token
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) return body.data
      if (body.code === 401) {
        if (!res?.config?.suppressAuthPrompt) {
          ElMessage.warning(body.message || '游客只能查看，请先登录')
          openLogin()
        }
        return Promise.reject(new Error(body.message || 'Unauthorized'))
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || 'Error'))
    }
    return body
  },
  (err) => {
    const status = err?.response?.status
    const msg = err?.response?.data?.message
    if (status === 401) {
      if (!err?.config?.suppressAuthPrompt) {
        ElMessage.warning(msg || '游客只能查看，请先登录后再修改')
        openLogin()
      }
      return Promise.reject(err)
    }
    ElMessage.error(msg || err.message || '网络错误')
    return Promise.reject(err)
  }
)

export default http
