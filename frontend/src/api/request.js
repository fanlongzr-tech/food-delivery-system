import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

function normalizeError(error) {
  const body = error.response?.data
  return {
    code: body?.code,
    message: body?.message || error.message,
    details: body?.data?.details,
    status: error.response?.status
  }
}

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body?.code === 0) {
      return body.data
    }
    if (!response.config.skipErrorToast) {
      ElMessage.error(body?.message || 'Request failed')
    }
    return Promise.reject({
      code: body?.code,
      message: body?.message,
      details: body?.data?.details
    })
  },
  (error) => {
    const normalized = normalizeError(error)
    if (normalized.status === 401) {
      useAuthStore().logout()
      const isAdminArea = window.location.pathname.startsWith('/admin')
      window.location.href = isAdminArea ? '/admin/login' : '/login'
    }
    if (!error.config?.skipErrorToast) {
      ElMessage.error(normalized.message || 'Network error')
    }
    return Promise.reject(normalized)
  }
)

export default request
