const TOKEN_KEY = 'lab_token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

/**
 * 统一请求封装：自动携带 JWT、统一解包 { code, message, data }、401 自动回登录页
 */
export async function request(url, options = {}) {
  const { method = 'GET', body, params } = options
  const headers = { 'Content-Type': 'application/json' }
  const token = getToken()
  if (token) {
    headers.Authorization = 'Bearer ' + token
  }
  let fullUrl = '/api' + url
  if (params) {
    const query = new URLSearchParams()
    Object.entries(params).forEach(([k, v]) => {
      if (v !== null && v !== undefined && v !== '') {
        query.append(k, v)
      }
    })
    const qs = query.toString()
    if (qs) {
      fullUrl += '?' + qs
    }
  }
  const response = await fetch(fullUrl, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  let payload
  try {
    payload = await response.json()
  } catch (e) {
    payload = { code: response.status, message: '响应解析失败', data: null }
  }
  if (response.status === 401) {
    clearToken()
    if (!location.hash.startsWith('#/login')) {
      location.hash = '#/login'
    }
    throw new Error(payload.message || '未登录或登录已失效')
  }
  if (!response.ok || payload.code !== 200) {
    const error = new Error(payload.message || '请求失败')
    error.code = response.status
    throw error
  }
  return payload.data
}
