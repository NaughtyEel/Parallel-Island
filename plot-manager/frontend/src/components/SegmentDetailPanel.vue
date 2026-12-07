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
  </aside>

  <aside class="detail-panel empty" v-else>
    <el-empty description="点击时序图中的片段节点查看/编辑详情" :image-size="80" />
  </aside>
</template>

<script setup>
import { ref, watch, onMounted, nextTick } from 'vue'
import { Plus, Top, Bottom, Loading } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'
import { isGuest } from '../store/auth'

const props = defineProps({
  segmentId: { type: Number, default: null },
  geoList: { type: Array, default: () => [] },
  totalOrder: { type: Number, default: 0 }
})
const emit = defineEmits(['changed', 'deleted', 'moveOrder', 'open-editor'])

const segment = ref(null)
const allWorldViews = ref([])
const allCharacters = ref([])
const saving = ref(false)

async function load() {
  if (!props.segmentId) { segment.value = null; return }
  segment.value = await http.get(`/novel/segment/${props.segmentId}`)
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

watch(() => props.segmentId, load)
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
