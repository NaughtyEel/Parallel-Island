import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) return body.data
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || 'Error'))
    }
    return body
  },
  (err) => {
    ElMessage.error(err?.response?.data?.message || err.message || '网络错误')
    return Promise.reject(err)
  }
)

export default http
