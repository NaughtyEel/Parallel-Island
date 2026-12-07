import { createRouter, createWebHashHistory } from 'vue-router'
import { isGuest } from '../store/auth'

const routes = [
  { path: '/', redirect: '/world/timeline' },
  { path: '/world/timeline', component: () => import('../views/WorldViewPage.vue'), props: { type: 'TIMELINE', title: '时间线管理' } },
  { path: '/world/geography', component: () => import('../views/WorldViewPage.vue'), props: { type: 'GEOGRAPHY', title: '地理信息管理' } },
  { path: '/world/humanity', component: () => import('../views/WorldViewPage.vue'), props: { type: 'HUMANITY', title: '人文以及世界观背景设定' } },
  { path: '/world/astronomy', component: () => import('../views/WorldViewPage.vue'), props: { type: 'ASTRONOMY', title: '天文与环境管理' } },
  { path: '/characters', component: () => import('../views/CharactersPage.vue') },
  { path: '/novel/structure', component: () => import('../views/NovelStructurePage.vue') }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 游客只能看「小说结构管理」；世界观、人物构建需要登录
router.beforeEach((to) => {
  if (!isGuest.value) return true
  const blocked = to.path.startsWith('/world') || to.path === '/characters'
  return blocked ? '/novel/structure' : true
})

export default router
