<template>
  <div class="account">
    <div class="account-row" @click="onClick">
      <el-icon class="account-icon"><User /></el-icon>
      <div class="account-text">
        <div class="account-name">{{ isGuest ? '游客' : currentUser?.username }}</div>
        <div class="account-role">{{ isGuest ? '只读 · 点击登录' : '可编辑 · 点击切换' }}</div>
      </div>
      <span class="account-dot" :class="{ online: !isGuest }"></span>
    </div>

    <el-dialog v-model="loginDialogVisible" title="登录" width="420px" @closed="onClosed">
      <el-form :model="form" label-width="80px" size="default" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="用户名" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="密码"
            autocomplete="current-password"
            @keyup.enter="doLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="form.remember">记住密码（下次自动登录）</el-checkbox>
        </el-form-item>
      </el-form>
      <div class="login-tip">
        不登录也能浏览全部内容，只是不能修改。记住密码会把账号密码明文存在浏览器本地。
      </div>
      <template #footer>
        <el-button v-if="!isGuest" @click="doLogout">退出登录</el-button>
        <el-button @click="loginDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="doLogin">登录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'
import {
  currentUser, isGuest, loginDialogVisible,
  setSession, clearSession, openLogin,
  savedCredentials, rememberCredentials, forgetCredentials
} from '../store/auth'

const loading = ref(false)
const form = reactive({ username: '', password: '', remember: true })

function onClick() {
  if (isGuest.value) {
    loadSaved()
  } else {
    form.username = currentUser.value?.username || ''
    form.password = ''
  }
  openLogin()
}

function loadSaved() {
  const { username, password } = savedCredentials()
  form.username = username
  form.password = password
  // 没有存过凭据时保持默认勾选，别把用户的“记住密码”关掉
  if (username && password) form.remember = true
}

function onClosed() {
  if (isGuest.value) {
    form.password = ''
  }
}

async function doLogin() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await http.post('/auth/login', {
      username: form.username.trim(),
      password: form.password
    })
    setSession(data.token, data.user)
    if (form.remember) {
      rememberCredentials(form.username.trim(), form.password)
    } else {
      forgetCredentials()
    }
    ElMessage.success('已登录：' + data.user.username)
    loginDialogVisible.value = false
    form.password = ''
  } catch (e) {
    // 错误提示已由拦截器给出
  } finally {
    loading.value = false
  }
}

async function doLogout() {
  try {
    await http.post('/auth/logout')
  } catch (e) {
    // 令牌已失效也无所谓
  }
  clearSession()
  loginDialogVisible.value = false
  ElMessage.success('已退出，现在是游客（只读）')
}

watch(loginDialogVisible, (v) => {
  if (v && isGuest.value) loadSaved()
})
</script>

<style scoped>
.account {
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  padding: 10px;
}
.account-row {
  display: flex; align-items: center; gap: 10px;
  padding: 8px 10px; border-radius: 8px; cursor: pointer;
  transition: background 0.2s;
}
.account-row:hover { background: rgba(120, 140, 200, 0.18); }
.account-icon { font-size: 18px; color: #a8b5c8; }
.account-text { flex: 1; min-width: 0; }
.account-name { font-size: 13px; color: #e8eef5; font-weight: 600; }
.account-role { font-size: 11px; color: #7d8a9c; margin-top: 2px; }
.account-dot {
  width: 8px; height: 8px; border-radius: 50%;
  background: #6b7280; flex-shrink: 0;
}
.account-dot.online { background: #34d399; box-shadow: 0 0 6px rgba(52, 211, 153, 0.7); }
.login-tip { font-size: 12px; color: #9ca3af; line-height: 1.6; }
</style>
