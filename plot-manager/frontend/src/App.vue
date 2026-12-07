<template>
  <MainLayout />
</template>

<script setup>
import { onMounted } from 'vue'
import MainLayout from './layout/MainLayout.vue'
import http from './api'
import { setSession, clearSession, savedCredentials, getToken, forgetCredentials } from './store/auth'

/**
 * 启动时恢复身份：
 * 1. 带旧令牌问 /auth/me；
 * 2. 没有身份但浏览器存过账号密码，就静默自动登录；
 * 3. 都失败则保持游客（只读），不打扰用户。
 */
onMounted(async () => {
  try {
    const me = await http.get('/auth/me')
    if (me && !me.guest) {
      setSession(getToken(), { id: me.id, username: me.username })
      return
    }
  } catch (e) {
    clearSession()
  }

  const { username, password } = savedCredentials()
  if (!username || !password) return

  try {
    const data = await http.post(
      '/auth/login',
      { username, password },
      { suppressAuthPrompt: true }
    )
    setSession(data.token, data.user)
  } catch (e) {
    // 密码变了或账号不存在：清掉记住的凭据，安静地当游客
    forgetCredentials()
    clearSession()
  }
})
</script>
