import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios'

const BASE_URL = import.meta.env.VITE_API_URL ?? '/api'

function createApiClient(): AxiosInstance {
  const instance = axios.create({
    baseURL: BASE_URL,
    // No hardcoded Content-Type: axios sets application/json for JSON bodies and
    // multipart/form-data (with the correct boundary) for FormData uploads.
    timeout: 10_000,
  })

  instance.interceptors.request.use((config) => {
    const token = localStorage.getItem('access_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  })

  instance.interceptors.response.use(
    (response) => response,
    (error) => {
      // A 401 from the auth endpoints themselves (bad credentials, "2FA code required",
      // refresh failure) is an expected outcome the caller handles — don't treat it as a
      // session expiry or it would hijack the login/2FA flow with a redirect.
      const url: string = error.config?.url ?? ''
      const isAuthAttempt = /\/auth\/(login|register|refresh)/.test(url)
      if (error.response?.status === 401 && !isAuthAttempt) {
        localStorage.removeItem('access_token')
        window.location.href = '/login'
      }
      return Promise.reject(error)
    }
  )

  return instance
}

export const apiClient = createApiClient()

export async function get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const response: AxiosResponse<T> = await apiClient.get(url, config)
  return response.data
}

export async function post<T, B = unknown>(url: string, body?: B, config?: AxiosRequestConfig): Promise<T> {
  const response: AxiosResponse<T> = await apiClient.post(url, body, config)
  return response.data
}

export async function put<T, B = unknown>(url: string, body?: B, config?: AxiosRequestConfig): Promise<T> {
  const response: AxiosResponse<T> = await apiClient.put(url, body, config)
  return response.data
}

export async function patch<T, B = unknown>(url: string, body?: B, config?: AxiosRequestConfig): Promise<T> {
  const response: AxiosResponse<T> = await apiClient.patch(url, body, config)
  return response.data
}

export async function del<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const response: AxiosResponse<T> = await apiClient.delete(url, config)
  return response.data
}
