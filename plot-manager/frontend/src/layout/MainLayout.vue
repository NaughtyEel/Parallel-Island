<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="logo-wrap">
        <div class="logo-circle">
          <img :src="`${baseUrl}logo.gif`" alt="logo" class="logo-img" />
        </div>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        :default-openeds="['world']"
        class="side-menu"
      >
        <el-sub-menu v-if="!isGuest" index="world">
          <template #title>
            <el-icon><MapLocation /></el-icon>
            <span>背景-世界观</span>
          </template>
          <el-menu-item index="/world/timeline">时间线管理</el-menu-item>
          <el-menu-item index="/world/geography">地理信息管理</el-menu-item>
          <el-menu-item index="/world/humanity" class="long-label">人文以及世界观背景设定</el-menu-item>
          <el-menu-item index="/world/astronomy">天文与环境管理</el-menu-item>
        </el-sub-menu>

        <el-menu-item v-if="!isGuest" index="/characters">
          <el-icon><User /></el-icon>
          <span>人物构建</span>
        </el-menu-item>

        <el-menu-item index="/novel/structure">
          <el-icon><Document /></el-icon>
          <span>小说结构管理</span>
        </el-menu-item>
      </el-menu>

      <AccountPanel />
    </aside>

    <section class="center">
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { isGuest } from '../store/auth'
import { MapLocation, User, Document } from '@element-plus/icons-vue'
import AccountPanel from '../components/AccountPanel.vue'

const route = useRoute()
const baseUrl = import.meta.env.BASE_URL
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: linear-gradient(135deg, #e8eef5 0%, #d4dde8 50%, #c8d4e0 100%);
}
.sidebar {
  width: 220px;
  flex-shrink: 0;
  background: linear-gradient(180deg, #3a4556 0%, #2a3444 30%, #1e2633 70%, #161d28 100%);
  display: flex;
  flex-direction: column;
  box-shadow: 4px 0 24px rgba(0,0,0,0.2), inset -1px 0 0 rgba(255,255,255,0.05);
  border-right: 1px solid rgba(255,255,255,0.08);
  position: relative;
}
.sidebar::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(150,180,220,0.4), transparent);
}
.logo-wrap {
  height: 76px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(180deg, rgba(255,255,255,0.08) 0%, rgba(255,255,255,0.02) 100%);
  border-bottom: 1px solid rgba(255,255,255,0.08);
  position: relative;
}
.logo-wrap::after {
  content: '';
  position: absolute;
  bottom: 0; left: 20%; right: 20%;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(150,180,220,0.3), transparent);
}
.logo-circle {
  width: 54px;
  height: 54px;
  border-radius: 50%;
  overflow: hidden;
  border: 2px solid rgba(200,220,255,0.35);
  box-shadow: 0 0 20px rgba(100,150,255,0.35), inset 0 0 12px rgba(255,255,255,0.15), 0 4px 12px rgba(0,0,0,0.3);
  background: #fff;
  transition: all 0.3s;
}
.logo-circle:hover {
  box-shadow: 0 0 30px rgba(100,150,255,0.5), inset 0 0 15px rgba(255,255,255,0.2), 0 6px 16px rgba(0,0,0,0.4);
  transform: scale(1.05);
}
.logo-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.side-menu {
  flex: 1;
  border-right: none;
  background: transparent;
}
.side-menu :deep(.el-sub-menu__title),
.side-menu :deep(.el-menu-item) {
  color: #a8b5c8;
  transition: all 0.25s ease;
  margin: 2px 8px;
  border-radius: 6px;
}
.side-menu :deep(.el-sub-menu__title:hover),
.side-menu :deep(.el-menu-item:hover) {
  background: linear-gradient(90deg, rgba(120,140,200,0.3) 0%, rgba(120,140,200,0.05) 100%);
  color: #fff;
  box-shadow: inset 0 1px 0 rgba(255,255,255,0.1);
}
.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #6b7ad0 0%, #5a6abf 50%, #4a5aa8 100%);
  color: #fff;
  box-shadow: 0 2px 10px rgba(91,106,191,0.5), inset 0 1px 0 rgba(255,255,255,0.2);
}
.side-menu :deep(.el-sub-menu .el-menu-item) {
  padding-left: 52px !important;
}
/* 长标题（如“人文以及世界观背景设定”）缩进与字号收一点，避免撑破胶囊底 */
.side-menu :deep(.el-menu-item.long-label) {
  padding-left: 34px !important;
  font-size: 12.5px;
  letter-spacing: 0;
  white-space: nowrap;
}
.center {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f5f8fc 0%, #e8eef5 30%, #dde5ee 60%, #d4dde8 100%);
  position: relative;
}
.center::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 3px;
  background: linear-gradient(90deg, transparent, rgba(180,200,230,0.5), transparent);
  pointer-events: none;
  z-index: 100;
}
</style>
