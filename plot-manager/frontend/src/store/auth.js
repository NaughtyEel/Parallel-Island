import { ref, computed } from 'vue'

const TOKEN_KEY = 'plot.token'
const USER_KEY = 'plot.savedUser'

/** 当前登录用户；null 表示游客（只读） */
export const currentUser = ref(null)
export const isGuest = computed(() => !currentUser.value)
export const loginDialogVisible = ref(false)

// 令牌持久化：刷新后仍是登录状态；没登录过就是游客
let memoryToken = localStorage.getItem(TOKEN_KEY) || ''

export function getToken() {
  return memoryToken
}

function broadcast() {
  window.dispatchEvent(new CustomEvent('plot:auth-changed'))
}

export function setSession(token, user) {
  memoryToken = token || ''
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
  currentUser.value = user || null
  broadcast()
}

export function clearSession() {
  setSession('', null)
}

/** 只记住账号名用于预填登录框；密码不再落盘 */
export function savedUsername() {
  return localStorage.getItem(USER_KEY) || ''
}

export function rememberUsername(username) {
  localStorage.setItem(USER_KEY, username)
}

export function forgetUsername() {
  localStorage.removeItem(USER_KEY)
}

export function openLogin() {
  loginDialogVisible.value = true
}
