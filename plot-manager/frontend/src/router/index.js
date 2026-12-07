import { createRouter, createWebHashHistory } from 'vue-router'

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

export default router
