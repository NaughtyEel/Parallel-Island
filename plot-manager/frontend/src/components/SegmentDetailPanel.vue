<template>
  <aside class="detail-panel segment-detail-panel" v-if="segment">
    <div class="panel-head">
      <div class="head-left">
        <el-icon v-if="saving" class="is-loading"><Loading /></el-icon>
        <span v-else class="head-label">片段详情</span>
      </div>
      <div class="head-actions">
        <el-button size="small" type="primary" plain @click="emit('open-editor', segment.id)">大窗编辑</el-button>
        <el-button size="small" type="danger" :disabled="isGuest" @click="confirmDelete">删除</el-button>
      </div>
    </div>

    <el-form label-width="70px" size="small">
      <el-form-item label="排序">
        <div class="order-control">
          <el-button size="small" :icon="Top" circle @click="moveOrder(-1)" :disabled="isGuest || segment.orderNum <= 1" title="上移" />
          <span class="order-num">{{ segment.orderNum }}</span>
          <el-button size="small" :icon="Bottom" circle @click="moveOrder(1)" :disabled="isGuest || segment.orderNum >= totalOrder" title="下移" />
        </div>
      </el-form-item>
      <el-form-item label="标题">
        <el-input v-model="segment.title" :disabled="isGuest" @change="save" class="title-input-center" />
      </el-form-item>
      <el-form-item label="地点">
        <el-select v-model="segment.locationId" placeholder="选择地点" :disabled="isGuest" @change="save" clearable>
          <el-option v-for="g in geoList" :key="g.id" :label="g.name" :value="g.id">
            <span class="opt-color" :style="{ background: g.color }"></span>{{ g.name }}
          </el-option>
        </el-select>
      </el-form-item>
      <el-form-item label="具体描述">
        <el-input v-model="segment.description" type="textarea" :rows="4" :disabled="isGuest" @change="save" />
      </el-form-item>
      <el-form-item label="背景故事">
        <el-input v-model="segment.backgroundStory" type="textarea" :rows="4" :disabled="isGuest" @change="save" />
      </el-form-item>
    </el-form>

    <!-- 世界观关联 -->
    <div class="assoc-block">
      <div class="assoc-head">
        <span>世界观关联</span>
        <el-popover placement="top" :width="260" trigger="click">
          <template #reference>
            <el-button size="small" :icon="Plus">拖拽添加</el-button>
          </template>
          <div class="pick-list">
            <div
              v-for="w in allWorldViews"
              :key="w.id"
              class="pick-item"
              :draggable="!isGuest"
              @dragstart="onDragStartWV($event, w.id)"
            >
              <span class="opt-color" :style="{ background: w.color }"></span>{{ w.name }}
            </div>
            <div v-if="allWorldViews.length === 0" class="empty-tip">暂无世界观条目</div>
          </div>
        </el-popover>
      </div>
      <div
        class="drop-zone"
        @dragover.prevent
        @drop="onDropWV"
      >
        <div v-for="w in segment.worldViews" :key="w.id" class="wv-row">
          <span class="opt-color" :style="{ background: w.color }"></span>
          <span class="wv-name">
            <span class="marquee-text">{{ w.name }}</span>
          </span>
          <el-button size="small" text type="danger" :disabled="isGuest" @click="removeWV(w.id)">✕</el-button>
        </div>
        <div v-if="!segment.worldViews?.length" class="empty-tip">从上方弹出列表拖拽到此处</div>
      </div>
    </div>

    <!-- 人物关联 -->
    <div class="assoc-block">
      <div class="assoc-head">
        <span>人物关联</span>
        <el-popover placement="top" :width="260" trigger="click">
          <template #reference>
            <el-button size="small" :icon="Plus">拖拽添加</el-button>
          </template>
          <div class="pick-list">
            <div
              v-for="c in allCharacters"
              :key="c.id"
              class="pick-item"
              :draggable="!isGuest"
              @dragstart="onDragStartChar($event, c.id)"
            >
              <span class="opt-color" :style="{ background: c.color }"></span>{{ c.name }}
            </div>
            <div v-if="allCharacters.length === 0" class="empty-tip">暂无人物</div>
          </div>
        </el-popover>
      </div>
      <div class="char-squares drop-zone" @dragover.prevent @drop="onDropChar">
        <div
          v-for="c in segment.characters"
          :key="c.id"
          class="char-square"
          :style="{ background: c.color }"
          @click="removeChar(c.id)"
          :title="'点击移除 ' + c.name"
        >{{ c.name }}</div>
        <div v-if="!segment.characters?.length" class="empty-tip">从上方弹出列表拖拽到此处</div>
      </div>
    </div>

    <!-- 片段建议（投稿）：默认缩略，点开看全部 -->
    <div class="assoc-block sug-block">
      <div class="assoc-head sug-head" @click="sugOpen = !sugOpen">
        <span>
          片段建议
          <span v-if="suggestions.length" class="sug-count">（{{ suggestions.length }}）</span>
          <span v-if="pendingCount" class="sug-pending">待看 {{ pendingCount }}</span>
        </span>
        <span class="sug-toggle">{{ sugOpen ? '收起' : '展开' }}</span>
      </div>

      <div v-if="!sugOpen && suggestions.length" class="sug-preview" @click="sugOpen = true">
        <span class="sug-author">{{ suggestions[0].author }}：</span>{{ suggestions[0].content }}
      </div>
      <div v-if="!sugOpen && pendingCount" class="sug-sub">
        还有 {{ pendingCount }} 条待看，点上方展开
      </div>

      <div v-if="sugOpen" class="sug-list">
        <div v-for="s in suggestions" :key="s.id" class="sug-item" :class="{ resolved: s.resolved }">
          <div class="sug-meta">
            <span class="sug-author">{{ s.author }}</span>
            <span class="sug-time">{{ formatTime(s.createdAt) }}</span>
            <span v-if="statusOf(s) === 1" class="sug-tag accepted">已采纳</span>
            <span v-else-if="statusOf(s) === 2" class="sug-tag rejected">已驳回</span>
            <span v-else class="sug-tag pending">待看</span>
          </div>
          <div class="sug-content">{{ s.content }}</div>
          <div class="sug-ops">
            <el-button v-if="statusOf(s) !== 1" size="small" text type="success" :disabled="isGuest" @click="setStatus(s, 1)">采纳</el-button>
            <el-button v-if="statusOf(s) !== 2" size="small" text type="warning" :disabled="isGuest" @click="setStatus(s, 2)">驳回</el-button>
            <el-button v-if="statusOf(s) !== 0" size="small" text :disabled="isGuest" @click="setStatus(s, 0)">标回待看</el-button>
            <el-button size="small" text type="danger" :disabled="isGuest" @click="removeSuggestion(s)">删除</el-button>
          </div>
        </div>
        <div v-if="!suggestions.length" class="empty-tip">还没有建议</div>
      </div>

      <div class="sug-form">
        <el-input v-model="sugAuthor" size="small" placeholder="你的昵称（可留空）" class="sug-author-input" />
        <el-input
          v-model="sugContent"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="对这一段的建议：补写、改设定、换节奏都行"
        />
        <div class="sug-form-ops">
          <span class="sug-hint">游客也能提交，登录后可处理</span>
          <el-button size="small" type="primary" :loading="sugSubmitting" @click="submitSuggestion">提交建议</el-button>
        </div>
      </div>
    </div>
  </aside>

  <aside class="detail-panel empty" v-else>
    <el-empty description="点击时序图中的片段节点查看/编辑详情" :image-size="80" />
  </aside>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { Plus, Top, Bottom, Loading } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'
import { isGuest } from '../store/auth'

const props = defineProps({
  segmentId: { type: Number, default: null },
  expandSuggestions: { type: Boolean, default: false },
  geoList: { type: Array, default: () => [] },
  totalOrder: { type: Number, default: 0 }
})
const emit = defineEmits(['changed', 'deleted', 'moveOrder', 'open-editor'])

const segment = ref(null)

// ---- 片段建议 ----
const suggestions = ref([])
const sugOpen = ref(false)
const sugContent = ref('')
const sugAuthor = ref(localStorage.getItem('plot.sugAuthor') || '')
const sugSubmitting = ref(false)

function formatTime(ts) {
  if (!ts) return ''
  const d = new Date(Number(ts))
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getMonth() + 1}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

async function loadSuggestions() {
  if (!props.segmentId) { suggestions.value = []; return }
  try {
    suggestions.value = await http.get(`/segment/${props.segmentId}/suggestions`) || []
  } catch (e) {
    suggestions.value = []
  }
}

async function submitSuggestion() {
  if (!sugContent.value.trim()) {
    ElMessage.warning('先写点内容再提交')
    return
  }
  if (!props.segmentId) return
  sugSubmitting.value = true
  try {
    localStorage.setItem('plot.sugAuthor', sugAuthor.value.trim())
    await http.post(`/segment/${props.segmentId}/suggestion`, {
      content: sugContent.value.trim(),
      author: sugAuthor.value.trim()
    })
    sugContent.value = ''
    await loadSuggestions()
    sugOpen.value = true
    ElMessage.success('已提交，感谢补充')
  } catch (e) {
    ElMessage.error('提交失败：' + (e?.message || e))
  } finally {
    sugSubmitting.value = false
  }
}

function statusOf(s) {
  return typeof s.status === 'number' ? s.status : (s.resolved ? 1 : 0)
}

const pendingCount = computed(() => suggestions.value.filter(s => statusOf(s) === 0).length)

async function setStatus(s, status) {
  try {
    await http.put(`/suggestion/${s.id}`, { status })
    await loadSuggestions()
    ElMessage.success(status === 1 ? '已采纳' : status === 2 ? '已驳回' : '已标回待看')
  } catch (e) {
    ElMessage.error('操作失败：' + (e?.message || e))
  }
}

async function removeSuggestion(s) {
  try {
    await http.delete(`/suggestion/${s.id}`)
    await loadSuggestions()
    ElMessage.success('已删除')
  } catch (e) {
    ElMessage.error('删除失败：' + (e?.message || e))
  }
}
const allWorldViews = ref([])
const allCharacters = ref([])
const saving = ref(false)

async function load() {
  if (!props.segmentId) { segment.value = null; return }
  segment.value = await http.get(`/novel/segment/${props.segmentId}`)
  await loadSuggestions()
  await nextTick()
  initMarquee()
}

// 双向跑马灯：文字超出时，先右滚显示末尾，暂停后左滚显示开头，循环
function initMarquee() {
  setTimeout(() => {
    const texts = document.querySelectorAll('.segment-detail-panel .marquee-text')
    if (!texts.length) return
    texts.forEach(text => {
      text.classList.remove('animate')
      text.style.transform = ''
      // 强制重排后计算宽度
      void text.offsetWidth
      const container = text.parentElement
      const containerWidth = container.clientWidth
      const textWidth = text.scrollWidth
      if (textWidth > containerWidth + 1) {
        const distance = textWidth - containerWidth
        text.style.setProperty('--marquee-distance', `-${distance}px`)
        void text.offsetWidth
        text.classList.add('animate')
      }
    })
  }, 50)
}

async function save() {
  if (!segment.value) return
  saving.value = true
  try {
    await http.put(`/novel/segment/${segment.value.id}`, { ...segment.value })
    emit('changed')
  } finally {
    saving.value = false
  }
}

function moveOrder(direction) {
  if (!segment.value) return
  emit('moveOrder', { segmentId: segment.value.id, direction })
}

async function confirmDelete() {
  await ElMessageBox.confirm('确认删除该片段？', '提示', { type: 'warning' })
  await http.delete(`/novel/segment/${segment.value.id}`)
  ElMessage.success('已删除')
  emit('changed')
  emit('deleted')
}

// 世界观关联
function onDragStartWV(ev, id) {
  ev.dataTransfer.setData('text/wv-id', String(id))
}
async function onDropWV(ev) {
  ev.preventDefault()
  if (isGuest.value) return
  if (!segment.value?.id) return
  const id = parseInt(ev.dataTransfer.getData('text/wv-id'), 10)
  if (!id) return
  try {
    await http.post(`/segment/${segment.value.id}/world-view`, { worldViewId: id })
    ElMessage.success('已关联')
    await load()
    emit('changed')
  } catch (e) {
    ElMessage.error('关联失败：' + (e?.message || e))
  }
}
async function removeWV(id) {
  await http.delete(`/segment/${segment.value.id}/world-view/${id}`)
  await load()
  emit('changed')
}

// 人物关联
function onDragStartChar(ev, id) {
  ev.dataTransfer.setData('text/char-id', String(id))
}
async function onDropChar(ev) {
  ev.preventDefault()
  if (isGuest.value) return
  if (!segment.value?.id) return
  const id = parseInt(ev.dataTransfer.getData('text/char-id'), 10)
  if (!id) return
  try {
    await http.post(`/segment/${segment.value.id}/character`, { characterId: id })
    ElMessage.success('已关联')
    await load()
    emit('changed')
  } catch (e) {
    ElMessage.error('关联失败：' + (e?.message || e))
  }
}
async function removeChar(id) {
  if (isGuest.value) return
  await http.delete(`/segment/${segment.value.id}/character/${id}`)
  await load()
  emit('changed')
}

watch(() => props.segmentId, () => {
  load()
  sugOpen.value = !!props.expandSuggestions
})
onMounted(async () => {
  // 游客没有这两个接口的权限，跳过即可；片段自带的关联信息仍在详情里
  if (!isGuest.value) {
    try {
      allWorldViews.value = await http.get('/world-view') || []
      allCharacters.value = await http.get('/character') || []
    } catch (e) {
      allWorldViews.value = []
      allCharacters.value = []
    }
  }
  load()
})
</script>

<style scoped>
.detail-panel {
  width: 280px; flex-shrink: 0;
  background: linear-gradient(180deg, rgba(255,255,255,0.95) 0%, rgba(240,245,252,0.95) 100%);
  border-left: 1px solid rgba(180,195,215,0.5);
  padding: 16px; overflow-y: auto; display: flex; flex-direction: column; gap: 12px;
  border-radius: 12px 0 0 12px;
  box-shadow: -4px 0 20px rgba(100,120,150,0.1);
}
.detail-panel.empty { align-items: center; justify-content: center; }
.panel-head { display: flex; justify-content: space-between; align-items: center; padding-bottom: 10px; border-bottom: 1px solid rgba(180,195,215,0.3); }
.head-left { display: flex; align-items: center; gap: 6px; }
.head-label { font-size: 14px; font-weight: 600; color: #5a6a7e; }
.head-actions { display: flex; gap: 6px; }
.is-loading { color: #5b8def; font-size: 16px; animation: rotating 1s linear infinite; }
@keyframes rotating { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.assoc-block { border-top: 1px dashed rgba(180,195,215,0.5); padding-top: 10px; }
.assoc-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; font-size: 13px; font-weight: 600; color: #5a6a7e; }
.drop-zone { min-height: 40px; border: 1px dashed #b8c8dc; border-radius: 8px; padding: 8px; background: rgba(255,255,255,0.6); transition: all 0.2s; }
.drop-zone:hover { border-color: #5b8def; background: rgba(91,141,239,0.05); }
.wv-row { display: flex; align-items: center; gap: 8px; padding: 4px 0; }
.wv-name { flex: 1; min-width: 0; color: #3d4f63; font-size: 13px; overflow: hidden; position: relative; }
.marquee-text { display: inline-block; white-space: nowrap; }
.marquee-text.animate {
  animation: marquee-bounce 10s ease-in-out infinite;
}
@keyframes marquee-bounce {
  0% { transform: translateX(0); }
  35% { transform: translateX(var(--marquee-distance, 0)); }
  50% { transform: translateX(var(--marquee-distance, 0)); }
  85% { transform: translateX(0); }
  100% { transform: translateX(0); }
}
.opt-color { display: inline-block; width: 14px; height: 14px; border-radius: 3px; flex-shrink: 0; box-shadow: 0 1px 2px rgba(0,0,0,0.15); }
.title-input-center :deep(.el-input__inner) { text-align: center; }
.char-squares { display: flex; flex-wrap: wrap; gap: 8px; }
.char-square {
  width: 60px; height: 60px; border-radius: 8px; color: #fff; font-size: 12px;
  display: flex; align-items: center; justify-content: center; cursor: pointer;
  text-align: center; padding: 4px; word-break: break-all;
  box-shadow: 0 2px 6px rgba(0,0,0,0.15), inset 0 1px 0 rgba(255,255,255,0.3);
  transition: all 0.2s;
}
.char-square:hover { transform: translateY(-2px); box-shadow: 0 4px 10px rgba(0,0,0,0.2); }
.pick-list { max-height: 240px; overflow-y: auto; }
.pick-item { padding: 8px; cursor: grab; display: flex; align-items: center; gap: 8px; font-size: 13px; border-radius: 6px; transition: all 0.15s; }
.pick-item:hover { background: linear-gradient(90deg, rgba(91,141,239,0.1), transparent); }
.empty-tip { color: #9ca3af; font-size: 12px; padding: 6px; }
.order-control { display: flex; align-items: center; gap: 8px; }

.sug-block { display: flex; flex-direction: column; gap: 8px; }
.sug-head { cursor: pointer; user-select: none; }
.sug-count { color: #3d6fd6; font-weight: 700; }
.sug-toggle { font-size: 12px; font-weight: 400; color: #5b8def; }
.sug-preview {
  font-size: 12px; color: #5a6a7e; line-height: 1.6; cursor: pointer;
  background: rgba(91, 141, 239, 0.06); border-radius: 6px; padding: 6px 8px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.sug-list { display: flex; flex-direction: column; gap: 8px; max-height: 260px; overflow-y: auto; }
.sug-item {
  border: 1px solid #e3ebf5; border-radius: 8px; padding: 7px 9px;
  background: #fbfdff; display: flex; flex-direction: column; gap: 4px;
}
.sug-item.resolved { opacity: 0.62; background: #f6f8fb; }
.sug-meta { display: flex; align-items: center; gap: 8px; font-size: 11.5px; }
.sug-author { color: #3d6fd6; font-weight: 600; }
.sug-time { color: #9ca3af; }
.sug-tag {
  font-size: 10.5px; color: #15803d; background: rgba(21, 128, 61, 0.1);
  border-radius: 4px; padding: 0 5px;
}
.sug-tag.pending { color: #b45309; background: rgba(180, 83, 9, 0.1); }
.sug-tag.accepted { color: #15803d; background: rgba(21, 128, 61, 0.1); }
.sug-tag.rejected { color: #b91c1c; background: rgba(185, 28, 28, 0.1); }
.sug-pending { font-size: 11px; color: #b45309; margin-left: 6px; font-weight: 400; }
.sug-sub { font-size: 11.5px; color: #9ca3af; }
.sug-content { font-size: 12.5px; color: #3d4f63; line-height: 1.65; white-space: pre-wrap; word-break: break-word; }
.sug-ops { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 2px; }
.sug-ops :deep(.el-button) { margin-left: 0; padding: 4px 6px; }
.sug-form { display: flex; flex-direction: column; gap: 6px; border-top: 1px dashed rgba(180,195,215,0.5); padding-top: 8px; }
.sug-author-input { max-width: 180px; }
.sug-form-ops { display: flex; align-items: center; justify-content: space-between; }
.sug-hint { font-size: 11.5px; color: #9ca3af; }
.order-num { font-size: 16px; font-weight: 700; color: #3d6fd6; min-width: 30px; text-align: center; }
:deep(.el-textarea__inner), :deep(.el-input__inner) {
  background: rgba(255,255,255,0.8);
  border: 1px solid #c5d0de;
  border-radius: 6px;
}
:deep(.el-input__wrapper) {
  box-shadow: none !important;
  border: none !important;
  padding: 0 !important;
  background: transparent !important;
}
:deep(.el-textarea__inner:focus), :deep(.el-input__inner:focus) {
  border-color: #5b8def;
  box-shadow: 0 0 0 2px rgba(91,141,239,0.15);
}
</style>
