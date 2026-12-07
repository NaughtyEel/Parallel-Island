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
  geoList: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'changed'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const loading = ref(false)
const loadedId = ref(null)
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
watch(() => props.modelValue, (v) => { if (v) load() })
</script>

<style scoped>
.ed-head { display: flex; align-items: center; gap: 14px; }
.ed-head-title { font-size: 15px; font-weight: 700; color: #1e3a5f; }
.ed-head-status { font-size: 12px; color: #b45309; }
.ed-head-status.ok { color: #15803d; }
.ed-head-status.edit { color: #2563eb; }

.ed-body { display: flex; flex-direction: column; gap: 10px; overflow: auto; padding-right: 4px; }
.ed-row { display: flex; flex-direction: column; gap: 6px; }
.ed-row-split { flex-direction: row; gap: 16px; }
.ed-row-split .ed-col { flex: 1; display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.ed-row.ed-grow { flex: 1; min-height: 0; }
.ed-label { font-size: 12px; color: #5a6a7e; font-weight: 600; }
.ed-desc :deep(.el-textarea__inner) { font-family: inherit; line-height: 1.75; }
.dot { display: inline-block; width: 10px; height: 10px; border-radius: 3px; margin-right: 6px; }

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
