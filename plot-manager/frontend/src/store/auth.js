import { ref, computed } from 'vue'

const TOKEN_KEY = 'plot.token'
const USER_KEY = 'plot.savedUser'
const PASS_KEY = 'plot.savedPass'

/** 当前登录用户；null 表示游客（只读） */
export const currentUser = ref(null)
export const isGuest = computed(() => !currentUser.value)
export const loginDialogVisible = ref(false)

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

/** 浏览器里记住的账号密码（用于自动登录，注意这是明文存储） */
export function savedCredentials() {
  return {
    username: localStorage.getItem(USER_KEY) || '',
    password: localStorage.getItem(PASS_KEY) || ''
  }
}

export function rememberCredentials(username, password) {
  localStorage.setItem(USER_KEY, username)
  localStorage.setItem(PASS_KEY, password)
}

export function forgetCredentials() {
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(PASS_KEY)
}

export function openLogin() {
  loginDialogVisible.value = true
}
