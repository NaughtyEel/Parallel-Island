<template>
  <el-dialog
    v-model="visible"
    :show-close="false"
    :close-on-click-modal="false"
    draggable
    width="min(1180px, 94vw)"
    top="4vh"
    class="seg-editor-dialog"
    @closed="reset"
  >
    <template #header>
      <div class="ed-head">
        <span class="ed-head-title">片段编辑</span>
        <span class="ed-head-status" :class="{ ok: !saving && dirtyCount === 0 && lastSavedAt, edit: editing && !saving && dirtyCount === 0 }">
          <template v-if="saving">保存中…</template>
          <template v-else-if="!editing">只读</template>
          <template v-else-if="dirtyCount > 0">未保存（{{ dirtyCount }} 处改动）</template>
          <template v-else-if="lastSavedAt">已自动保存 {{ lastSavedAt }}</template>
          <template v-else>编辑中</template>
        </span>
      </div>
    </template>

    <div class="ed-body" :style="{ height: panelHeight + 'px' }" v-loading="loading">
      <div class="ed-row">
        <label class="ed-label">标题</label>
        <el-input v-model="form.title" :disabled="!editing" @input="markDirty" placeholder="片段标题" />
      </div>

      <div class="ed-row ed-row-split">
        <div class="ed-col">
          <label class="ed-label">所属大段落</label>
          <el-select v-model="form.sectionId" :disabled="!editing" style="width: 100%" @change="markDirty">
            <el-option v-for="s in sections" :key="s.id" :label="s.title" :value="s.id" />
          </el-select>
        </div>
        <div class="ed-col">
          <label class="ed-label">地点</label>
          <el-select v-model="form.locationId" :disabled="!editing" clearable style="width: 100%" @change="markDirty">
            <el-option v-for="g in geoList" :key="g.id" :label="g.name" :value="g.id">
              <span class="dot" :style="{ background: g.color }"></span>{{ g.name }}
            </el-option>
          </el-select>
        </div>
      </div>

      <div class="ed-row ed-grow">
        <label class="ed-label">具体描述</label>
        <el-input
          v-model="form.description"
          type="textarea"
          :disabled="!editing"
          :rows="descRows"
          resize="none"
          class="ed-desc"
          placeholder="这里写这一段的正文：场景、动作、对话、演出提示"
          @input="markDirty"
        />
      </div>

      <div class="ed-row">
        <label class="ed-label">背景故事</label>
        <el-input
          v-model="form.backgroundStory"
          type="textarea"
          :disabled="!editing"
          :rows="Math.max(3, Math.round(descRows / 3))"
          resize="none"
          placeholder="心理活动、伏笔、设定补充"
          @input="markDirty"
        />
      </div>

      <!-- 片段建议：点击标题栏下拉展开，完整正文 + 审核状态 -->
      <div class="ed-row ed-sug">
        <div class="ed-sug-head" @click="sugOpen = !sugOpen">
          <span class="ed-sug-title">
            片段建议
            <span v-if="suggestions.length" class="ed-sug-count">（{{ suggestions.length }}）</span>
            <span v-if="pendingCount" class="ed-sug-pending">待看 {{ pendingCount }}</span>
          </span>
          <span class="ed-sug-toggle">{{ sugOpen ? '收起 ▲' : '展开 ▼' }}</span>
        </div>

        <div v-if="sugOpen" class="ed-sug-form">
          <el-input
            v-model="sugAuthor"
            size="small"
            placeholder="你的昵称（可留空）"
            class="ed-sug-author"
          />
          <el-input
            v-model="sugContent"
            type="textarea"
            :rows="2"
            resize="none"
            placeholder="对这一段的建议：补写、改设定、换节奏都行"
          />
          <div class="ed-sug-actions">
            <span class="ed-sug-hint">提交后出现在下方列表里</span>
            <el-button size="small" type="primary" :loading="sugSubmitting" @click="submitSuggestion">
              提交建议
            </el-button>
          </div>
        </div>

        <div v-if="sugOpen" class="ed-sug-body">
          <div v-if="!suggestions.length" class="ed-sug-empty">还没有建议</div>
          <div v-for="s in suggestions" :key="s.id" class="ed-sug-item">
            <div class="ed-sug-meta">
              <span class="ed-sug-author">{{ s.author }}</span>
              <span class="ed-sug-time">{{ formatTime(s.createdAt) }}</span>
              <span v-if="statusOf(s) === 1" class="ed-sug-tag accepted">已采纳</span>
              <span v-else-if="statusOf(s) === 2" class="ed-sug-tag rejected">已驳回</span>
              <span v-else class="ed-sug-tag pending">待看</span>
              <span class="ed-sug-spacer"></span>
              <el-button v-if="statusOf(s) !== 1" size="small" text type="success" :disabled="isGuest" @click="setStatus(s, 1)">采纳</el-button>
              <el-button v-if="statusOf(s) !== 2" size="small" text type="warning" :disabled="isGuest" @click="setStatus(s, 2)">驳回</el-button>
              <el-button v-if="statusOf(s) !== 0" size="small" text :disabled="isGuest" @click="setStatus(s, 0)">标回待看</el-button>
              <el-button size="small" text type="danger" :disabled="isGuest" @click="removeSuggestion(s)">删除</el-button>
            </div>
            <div class="ed-sug-content">{{ s.content }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 上下拖拽改变高度 -->
    <div class="ed-resize" @mousedown.prevent="startResize" title="上下拖拽调整高度">
      <span class="ed-resize-bar"></span>
    </div>

    <template #footer>
      <div class="ed-footer">
        <span class="ed-hint">编辑时改动会自动保存（约 1 秒），也可以手动保存</span>
        <div class="ed-btns">
          <el-button v-if="!editing" type="primary" :disabled="loading || isGuest" @click="startEdit">编辑</el-button>
          <el-button v-else type="primary" :loading="saving" @click="saveNow(true)">保存</el-button>
          <el-button @click="close">关闭</el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api'
import { isGuest } from '../store/auth'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  segmentId: { type: Number, default: null },
  sections: { type: Array, default: () => [] },
  geoList: { type: Array, default: () => [] },
  expandSuggestions: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'changed'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const loading = ref(false)
const loadedId = ref(null)

// ---- 片段建议 ----
const suggestions = ref([])
const sugOpen = ref(false)
const sugAuthor = ref(localStorage.getItem('plot.sugAuthor') || '')
const sugContent = ref('')
const sugSubmitting = ref(false)

function statusOf(s) {
  return typeof s.status === 'number' ? s.status : (s.resolved ? 1 : 0)
}
const pendingCount = computed(() => suggestions.value.filter(s => statusOf(s) === 0).length)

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
    ElMessage.success('已提交，感谢补充')
  } catch (e) {
    ElMessage.error('提交失败：' + (e?.message || e))
  } finally {
    sugSubmitting.value = false
  }
}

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
const saving = ref(false)
const editing = ref(false)
const panelHeight = ref(Math.min(720, Math.max(420, Math.round(window.innerHeight * 0.72))))
const lastSavedAt = ref('')
const dirtyCount = ref(0)

const form = reactive({
  id: null, sectionId: null, title: '', description: '', backgroundStory: '',
  locationId: null, orderNum: 1
})

const descRows = computed(() => Math.max(8, Math.floor((panelHeight.value - 300) / 26)))

let saveTimer = null
let pendingSnapshot = null

function nowText() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

async function load() {
  if (!props.segmentId) return
  loading.value = true
  try {
    const d = await http.get(`/novel/segment/${props.segmentId}`)
    form.id = d.id
    form.sectionId = d.sectionId
    form.title = d.title || ''
    form.description = d.description || ''
    form.backgroundStory = d.backgroundStory || ''
    form.locationId = d.locationId
    form.orderNum = d.orderNum
    dirtyCount.value = 0
    lastSavedAt.value = ''
    editing.value = false
    loadedId.value = d.id
    await loadSuggestions()
  } finally {
    loading.value = false
  }
}

function markDirty() {
  if (!editing.value) return
  dirtyCount.value++
  scheduleAutoSave()
}

function snapshot() {
  return {
    sectionId: form.sectionId,
    title: form.title,
    description: form.description,
    backgroundStory: form.backgroundStory,
    locationId: form.locationId,
    orderNum: form.orderNum
  }
}

function scheduleAutoSave() {
  if (saveTimer) clearTimeout(saveTimer)
  saveTimer = setTimeout(() => saveNow(false), 900)
}

async function saveNow(manual = false) {
  if (!form.id) return
  if (isGuest.value) return
  // 闸门：弹窗还没把服务端内容取回来时，绝不能拿空表单去覆盖正文
  if (loadedId.value !== form.id) return
  if (!editing.value && manual) return
  if (saveTimer) { clearTimeout(saveTimer); saveTimer = null }
  const payload = snapshot()
  if (pendingSnapshot && JSON.stringify(pendingSnapshot) === JSON.stringify(payload)) return
  saving.value = true
  try {
    await http.put(`/novel/segment/${form.id}`, payload)
    pendingSnapshot = payload
    dirtyCount.value = 0
    lastSavedAt.value = nowText()
    emit('changed')
    if (manual) ElMessage.success('已保存')
  } catch (e) {
    ElMessage.error('保存失败：' + (e?.message || e))
  } finally {
    saving.value = false
  }
}

function startEdit() {
  if (isGuest.value) { ElMessage.warning("游客只能查看，请先登录"); return }
  if (loading.value || loadedId.value !== form.id) {
    ElMessage.warning('内容还在加载，稍等一下再编辑')
    return
  }
  editing.value = true
}

async function close() {
  if (editing.value && dirtyCount.value > 0) {
    await saveNow(false)
  }
  emit('update:modelValue', false)
}

function reset() {
  if (saveTimer) { clearTimeout(saveTimer); saveTimer = null }
  pendingSnapshot = null
  editing.value = false
  dirtyCount.value = 0
  lastSavedAt.value = ''
  form.id = null
  loadedId.value = null
}

// ---- 上下拖拽调高度 ----
let resizing = false
let startY = 0
let startH = 0
function startResize(ev) {
  resizing = true
  startY = ev.clientY
  startH = panelHeight.value
  document.addEventListener('mousemove', onResizeMove)
  document.addEventListener('mouseup', stopResize)
  document.body.style.cursor = 'ns-resize'
  document.body.style.userSelect = 'none'
}
function onResizeMove(ev) {
  if (!resizing) return
  const next = startH + (ev.clientY - startY)
  panelHeight.value = Math.max(320, Math.min(Math.round(window.innerHeight * 0.92), next))
}
function stopResize() {
  resizing = false
  document.removeEventListener('mousemove', onResizeMove)
  document.removeEventListener('mouseup', stopResize)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
}
onUnmounted(() => {
  stopResize()
  if (saveTimer) clearTimeout(saveTimer)
})

function onKeydown(e) {
  if (!props.modelValue) return
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 's') {
    e.preventDefault()
    if (editing.value) saveNow(true)
  }
}
window.addEventListener('keydown', onKeydown)
onUnmounted(() => window.removeEventListener('keydown', onKeydown))

watch(() => props.segmentId, (v) => { if (v) load() })
watch(() => props.expandSuggestions, (v) => { if (v) sugOpen.value = true })

// 展开建议后滚到可视区，省得手动往下翻
watch(sugOpen, async (open) => {
  if (!open) return
  await nextTick()
  const box = document.querySelector('.ed-sug')
  if (box) box.scrollIntoView({ block: 'nearest' })
})
watch(() => props.modelValue, (v) => { if (v) load() })
</script>

<style scoped>
.ed-head { display: flex; align-items: center; gap: 14px; }
.ed-head-title { font-size: 15px; font-weight: 700; color: #1e3a5f; }
.ed-head-status { font-size: 12px; color: #b45309; }
.ed-head-status.ok { color: #15803d; }
.ed-head-status.edit { color: #2563eb; }

.ed-body { display: flex; flex-direction: column; gap: 10px; overflow: auto; padding-right: 4px; }
/* 各区块固定高度、不允许被压缩；只有「具体描述」吃掉剩余空间 */
.ed-body > .ed-row { flex: 0 0 auto; }
.ed-body > .ed-row.ed-grow { flex: 0 0 auto; }
.ed-row { display: flex; flex-direction: column; gap: 6px; }
.ed-row-split { flex-direction: row; gap: 16px; }
.ed-row-split .ed-col { flex: 1; display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.ed-row.ed-grow { flex: 1; min-height: 0; }
.ed-label { font-size: 12px; color: #5a6a7e; font-weight: 600; }
.ed-desc :deep(.el-textarea__inner) { font-family: inherit; line-height: 1.75; min-height: 190px; }
.dot { display: inline-block; width: 10px; height: 10px; border-radius: 3px; margin-right: 6px; }

.ed-sug { flex: 0 0 auto; border-top: 1px dashed rgba(180, 195, 215, 0.55); padding-top: 8px; }
.ed-sug-head {
  display: flex; align-items: center; justify-content: space-between;
  cursor: pointer; user-select: none; padding: 2px 0;
}
.ed-sug-title { font-size: 13px; font-weight: 700; color: #3d4f63; }
.ed-sug-count { color: #3d6fd6; }
.ed-sug-pending { margin-left: 8px; font-size: 11.5px; font-weight: 400; color: #b45309; }
.ed-sug-toggle { font-size: 12px; color: #5b8def; }
.ed-sug-body { max-height: 240px; overflow-y: auto; display: flex; flex-direction: column; gap: 8px; margin-top: 6px; }
.ed-sug-empty { font-size: 12px; color: #9ca3af; padding: 6px 0; }
.ed-sug-item { border: 1px solid #e3ebf5; border-radius: 8px; padding: 7px 9px; background: #fbfdff; }
.ed-sug-meta { display: flex; align-items: center; gap: 8px; font-size: 11.5px; }
.ed-sug-author { color: #3d6fd6; font-weight: 600; }
.ed-sug-time { color: #9ca3af; }
.ed-sug-spacer { flex: 1; }
.ed-sug-tag { font-size: 10.5px; border-radius: 4px; padding: 0 5px; }
.ed-sug-tag.pending { color: #b45309; background: rgba(180, 83, 9, 0.1); }
.ed-sug-tag.accepted { color: #15803d; background: rgba(21, 128, 61, 0.1); }
.ed-sug-tag.rejected { color: #b91c1c; background: rgba(185, 28, 28, 0.1); }
.ed-sug-content { margin-top: 4px; font-size: 12.5px; color: #3d4f63; line-height: 1.7; white-space: pre-wrap; word-break: break-word; }
.ed-sug-form {
  display: flex; flex-direction: column; gap: 6px;
  border: 1px dashed #c5d0de; border-radius: 8px;
  padding: 8px; background: #f8fbfe;
}
.ed-sug-author { max-width: 190px; }
.ed-sug-actions { display: flex; align-items: center; justify-content: space-between; }
.ed-sug-hint { font-size: 11.5px; color: #9ca3af; }
.ed-resize {
  height: 14px; margin: 2px auto -6px; width: 100%;
  display: flex; align-items: center; justify-content: center;
  cursor: ns-resize;
}
.ed-resize-bar {
  width: 60px; height: 4px; border-radius: 2px;
  background: linear-gradient(90deg, transparent, #b8c8dc, transparent);
}
.ed-resize:hover .ed-resize-bar { background: linear-gradient(90deg, transparent, #5b8def, transparent); }

.ed-footer { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.ed-hint { font-size: 12px; color: #8a9ab0; }
.ed-btns { display: flex; gap: 8px; }
</style>
