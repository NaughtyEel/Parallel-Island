<template>
  <MainLayout />
</template>

<script setup>
import { onMounted } from 'vue'
import MainLayout from './layout/MainLayout.vue'
import http from './api'
import { setSession, clearSession, getToken } from './store/auth'

/**
 * 启动时用已保存的令牌恢复登录态。
 * 没登录过（无令牌）就是游客；令牌失效则静默回落到游客。
 * 不使用「存密码自动登录」——那会让人误以为被强制登录。
 */
onMounted(async () => {
  if (!getToken()) return
  try {
    const me = await http.get('/auth/me', { suppressAuthPrompt: true })
    if (me && !me.guest) {
      setSession(getToken(), { id: me.id, username: me.username })
      return
    }
  } catch (e) {
    // 令牌无效，按游客处理
  }
  clearSession()
})
</script>
