import axios from 'axios'
import { ElMessage } from 'element-plus'

// One Axios instance for every backend call.
// baseURL '/api' -> the Vite dev server proxies it to Spring Boot on 8080.
const request = axios.create({ baseURL: '/api', timeout: 10000 })

// Attach the JWT to every request.
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    // Blob responses (file downloads) are not envelopes - hand them over as-is.
    if (response.data instanceof Blob) {
      return response.data
    }
    const res = response.data
    if (res.code !== 0) {
      // Business error (e.g. wrong password, duplicate name): toast once,
      // then reject so the page knows the call failed.
      ElMessage.error(res.message || 'Request failed')
      return Promise.reject(new Error(res.message || 'Request failed'))
    }
    return res
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || 'Request failed'
    if (status === 401) {
      // Token missing or expired: forget the session and go back to login.
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default request
