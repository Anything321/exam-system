import axios, { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

import router from '@/router'

interface Result<T> {
  code: number
  message?: string
  data: T
}

const TOKEN_KEY = 'exam-system-token'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
})

request.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response: AxiosResponse<Result<unknown>>) => {
    const body = response.data

    if (body.code === 200) {
      return body.data as never
    }

    const message = body.message || '请求失败'
    ElMessage.error(message)

    if (body.code === 401) {
      localStorage.removeItem(TOKEN_KEY)
      router.replace('/login')
    }

    return Promise.reject(new Error(message))
  },
  (error: AxiosError<Result<unknown>>) => {
    const status = error.response?.status
    const responseMessage = error.response?.data?.message
    const message =
      responseMessage ||
      (error.message === 'Network Error'
        ? '后端服务连接失败，请检查后端是否启动，或接口地址是否正确。'
        : error.message || '请求失败')

    ElMessage.error(message)

    if (status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      router.replace('/login')
    }

    return Promise.reject(error)
  },
)

export { TOKEN_KEY }
export default request
