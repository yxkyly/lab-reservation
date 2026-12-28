import { reactive } from 'vue'
import { request, setToken, clearToken, getToken } from '../api/http'

export const auth = reactive({
  token: getToken(),
  user: null,
  loaded: false
})

export async function login(username, password) {
  const data = await request('/auth/login', {
    method: 'POST',
    body: { username, password }
  })
  setToken(data.token)
  auth.token = data.token
  auth.user = data.user
  auth.loaded = true
  return data
}

export async function register(username, password, nickname) {
  return request('/auth/register', {
    method: 'POST',
    body: { username, password, nickname }
  })
}

export async function fetchMe() {
  if (!auth.token) {
    auth.user = null
    auth.loaded = true
    return
  }
  const data = await request('/auth/me')
  auth.user = data
  auth.loaded = true
}

export async function logout() {
  try {
    await request('/auth/logout', { method: 'POST' })
  } catch (e) {
    // 即使服务端已失效，本地也清理
  }
  clearToken()
  auth.token = null
  auth.user = null
  auth.loaded = false
}

export function hasPerm(code) {
  return !!(auth.user && auth.user.permissions && auth.user.permissions.includes(code))
}

export function hasAnyPerm(...codes) {
  return codes.some((code) => hasPerm(code))
}
