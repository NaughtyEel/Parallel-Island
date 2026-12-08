<template>
  <div class="page">
    <!-- 顶部工具栏：作品 -> 部 -> 卷 -->
    <div class="toolbar">
      <div class="action-group">
        <span class="group-label">作品</span>
        <el-select v-model="currentWorkId" placeholder="选择作品" style="width: 200px" @change="onWorkChange">
          <el-option v-for="w in works" :key="w.id" :label="w.title" :value="w.id" />
        </el-select>
        <el-button size="small" :disabled="isGuest" @click="addWork">＋新建</el-button>
        <el-button size="small" :disabled="isGuest" @click="openWorkDialog">管理</el-button>
      </div>
      <div class="action-divider"></div>
      <div class="action-group">
        <span class="group-label">部</span>
        <el-select v-model="currentPartId" placeholder="选择部" style="width: 160px" @change="onPartChange">
          <el-option v-for="p in parts" :key="p.id" :label="p.title" :value="p.id" />
        </el-select>
        <el-button size="small" :disabled="isGuest" @click="openPartDialog()">管理</el-button>
      </div>
      <template v-if="!volumeless">
        <div class="action-divider"></div>
        <div class="action-group">
          <span class="group-label">卷</span>
          <el-button size="small" type="primary" plain :disabled="isGuest" @click="addVolume">＋新增</el-button>
          <el-button size="small" type="primary" plain :disabled="isGuest" @click="editCurrentVolume">编辑</el-button>
          <el-button size="small" type="danger" plain :disabled="isGuest" @click="removeCurrentVolume">删除</el-button>
        </div>
      </template>
    </div>

    <!-- 作品简介 + 最后更新时间 -->
    <div class="work-info" v-if="currentWork">
      <div class="work-info-text">
        <span class="work-info-title">{{ currentWork.title }}</span>
        <span class="work-info-synopsis">{{ currentWork.synopsis || '暂无简介，点「管理」写一段' }}</span>
      </div>
      <div class="work-info-meta">最后更新：{{ formatTime(currentWork.updatedAt) }}</div>
    </div>
    <div class="work-info empty" v-else>
      <div class="work-info-text"><span class="work-info-synopsis">还没有作品，点上方「＋新建」开始</span></div>
    </div>

    <div class="empty-hint" v-if="currentWork && !parts.length">
      这个作品还没有「部」。点上方「部」右边的「管理」新增第一部，然后依次加卷、大段落、片段。
    </div>

    <!-- 卷页签（不分卷的部不显示） -->
    <div class="volume-tabs" v-if="volumes.length && !volumeless">
      <div
        v-for="v in volumes"
        :key="v.id"
        class="vol-tab"
        :class="{ active: String(v.id) === String(currentVolumeId) }"
        @click="switchVolume(v.id)"
      >{{ v.title }}</div>
    </div>

    <!-- 剧情管理工具栏 -->
    <div class="section-toolbar">
      <span class="section-title">
        <span class="title-icon">◆</span>
        剧情管理
        <span class="title-sub">Plot Management</span>
      </span>
      <div class="section-actions">
        <div class="action-group">
          <span class="group-label">大段落</span>
          <el-button size="small" type="primary" plain :disabled="isGuest" @click="addSection">＋新增</el-button>
          <el-button size="small" type="danger" plain :icon="Warning" :disabled="isGuest" @click="openSectionDeleteDialog">删除</el-button>
        </div>
        <div class="action-divider"></div>
        <div class="action-group">
          <span class="group-label">片段</span>
          <el-button size="small" type="primary" :icon="Plus" :disabled="isGuest" @click="addSegment">添加</el-button>
          <el-button size="small" :icon="Connection" :disabled="isGuest" @click="openRelationDialog()">联系</el-button>
        </div>
        <div class="action-divider"></div>
        <div class="action-group">
          <span class="group-label">投稿</span>
          <el-button size="small" :icon="ChatDotRound" @click="openTodo">
            {{ isGuest ? '建议' : '待办' }}
            <span v-if="todoCount" class="todo-badge">{{ todoCount }}</span>
          </el-button>
        </div>
      </div>
    </div>

    <!-- 主体：时序图 + 右侧详情 -->
    <div class="body">
      <div class="timeline-wrap" ref="timelineWrapRef">
        <el-button class="center-btn" size="small" :icon="Aim" @click="centerTimeline" title="重新居中">居中</el-button>
        <!-- 大段落列表：点击编辑开头结尾 -->
        <div class="section-list" v-if="sectionListOpen">
          <div class="section-list-title" @click="sectionListOpen = false">
            大段落<span class="section-list-fold">收起</span>
          </div>
          <div
            v-for="(sec, idx) in sections"
            :key="sec.id"
            class="section-list-item"
            :class="{ active: String(selectedSectionId) === String(sec.id) }"
            @click="editSection(sec)"
          >
            <span class="section-idx">{{ idx + 1 }}</span>
            <span class="section-name">{{ sec.title }}</span>
          </div>
        </div>
        <button v-else class="section-list-toggle" @click="sectionListOpen = true">大段落</button>
        <div ref="mermaidRef" class="mermaid-container">
          <div ref="mermaidSvgContainer" class="mermaid-svg-container" :style="{ transform: `scale(${canvasScale})`, transformOrigin: 'top left' }"></div>
        </div>
        <!-- 画布缩放控制栏 -->
        <div class="zoom-control">
          <el-button size="small" :icon="Minus" circle @click="zoomOut" title="缩小" />
          <span class="zoom-value">{{ Math.round(canvasScale * 100) }}%</span>
          <el-button size="small" :icon="Plus" circle @click="zoomIn" title="放大" />
          <el-button size="small" @click="resetZoom" title="重置">1:1</el-button>
        </div>
        <el-empty v-if="!sections.length && parts.length" description="当前卷暂无大段落，请先新增大段落" />
      </div>

      <SegmentDetailPanel
        :segment-id="selectedSegmentId"
        :geo-list="geoList"
        :total-order="currentSectionTotal"
        @changed="reloadTimeline"
        @deleted="onPanelDeleted"
        @move-order="onMoveOrder"
        @open-editor="openSegmentEditor"
        :expand-suggestions="expandSuggestions"
      />
    </div>

    <!-- 建议抽屉：双方都看全部建议，开发者待看置顶 -->
    <el-drawer v-model="todoVisible" title="全部片段建议" size="560px">
      <div v-if="todoLoading" class="todo-empty">加载中…</div>
      <div v-else-if="!sugRows.length" class="todo-empty">还没有投稿</div>
      <div v-else class="todo-list">
        <div
          v-for="row in sugRows"
          :key="row.id"
          class="todo-row"
          @click="jumpToSegment(row.segmentId)"
        >
          <div class="todo-head">
            <span class="todo-seg">{{ row.segmentTitle }}</span>
            <span class="todo-sec">{{ row.sectionTitle }}</span>
            <span class="todo-spacer"></span>
            <!-- 待看只对开发者有意义，游客只看到审核结果 -->
            <span v-if="row.status === 1" class="todo-badge-chip accepted">已采纳</span>
            <span v-else-if="row.status === 2" class="todo-badge-chip rejected">已驳回</span>
            <span v-else-if="!isGuest" class="todo-badge-chip pending">待看</span>
          </div>
          <div class="todo-latest">
            <span class="todo-author">{{ row.author }}</span>
            <span class="todo-time">{{ formatTime(row.createdAt) }}</span>
          </div>
          <div class="todo-content">{{ row.content }}</div>
        </div>
      </div>
    </el-drawer>

    <!-- 片段大窗口编辑器 -->
    <SegmentEditorDialog
      v-model="editorVisible"
      :segment-id="editorSegmentId"
      :sections="sections"
      :geo-list="geoList"
      :expand-suggestions="expandSuggestions"
      @changed="reloadTimeline"
    />

    <!-- 作品管理弹窗 -->
    <el-dialog v-model="workDialogVisible" title="作品信息" width="600px">
      <el-form :model="workForm" label-width="90px">
        <el-form-item label="作品名称">
          <el-input v-model="workForm.title" placeholder="例如：诡秘之主" />
        </el-form-item>
        <el-form-item label="大致简介">
          <el-input v-model="workForm.synopsis" type="textarea" :rows="6" placeholder="这部作品大致讲什么" />
        </el-form-item>
      </el-form>
      <div class="work-dialog-meta">最后更新时间：{{ formatTime(currentWork?.updatedAt) }}</div>
      <template #footer>
        <el-popconfirm title="删除该作品及其下所有部/卷/大段落/片段？" @confirm="deleteWork">
          <template #reference>
            <el-button type="danger" plain :disabled="isGuest">删除作品</el-button>
          </template>
        </el-popconfirm>
        <el-button @click="workDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="isGuest" @click="saveWork">保存</el-button>
      </template>
    </el-dialog>

    <!-- 部管理弹窗 -->
    <el-dialog v-model="partDialogVisible" title="部管理" width="480px">
      <div class="part-dialog-tip">
        关闭「分卷」后，这个部下面不再分卷，大段落直接挂在部上（适合单线 RPG / 短篇 galgame）。
      </div>
      <div v-for="(p, i) in parts" :key="p.id" class="part-row">
        <el-input v-model="p.title" size="small" style="width: 200px" @change="savePart(p)" />
        <el-input-number v-model="p.orderNum" size="small" :min="1" @change="savePart(p)" />
        <span class="part-switch">
          <el-switch v-model="p.volumeEnabled" size="small" @change="toggleVolumeEnabled(p)" />
          <span class="part-switch-label">分卷</span>
        </span>
        <el-popconfirm title="删除？" @confirm="removePart(p)">
          <el-button size="small" type="danger">删除</el-button>
        </el-popconfirm>
      </div>
      <el-button size="small" :icon="Plus" :disabled="isGuest" @click="addPartRow">新增部</el-button>
    </el-dialog>

    <!-- 片段编辑弹窗 -->
    <el-dialog v-model="segDialogVisible" title="片段信息" width="560px">
      <el-form :model="segForm" label-width="100px">
        <el-form-item label="所属大段落">
          <el-select v-model="segForm.sectionId" placeholder="选择大段落" style="width: 100%">
            <el-option v-for="s in sections" :key="s.id" :label="s.title" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="segForm.title" /></el-form-item>
        <el-form-item label="具体描述"><el-input v-model="segForm.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="背景故事"><el-input v-model="segForm.backgroundStory" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="地点">
          <el-select v-model="segForm.locationId" clearable style="width: 100%">
            <el-option v-for="g in geoList" :key="g.id" :label="g.name" :value="g.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="segDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="isGuest" @click="saveSegment">保存</el-button>
      </template>
    </el-dialog>

    <!-- 大段落编辑弹窗 -->
    <el-dialog v-model="volDialogVisible" title="编辑大段落" width="560px">
      <el-form :model="volForm" label-width="90px">
        <el-form-item label="段落名称">
          <el-input v-model="volForm.title" placeholder="大段落名称（显示在时序图顶部）" />
        </el-form-item>
        <el-form-item label="结尾总结">
          <el-input v-model="volForm.ending" type="textarea" :rows="4" placeholder="大段落的结尾总结（显示在时序图底部）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="volDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="isGuest" @click="saveVolume">保存</el-button>
      </template>
    </el-dialog>

    <!-- 关系编辑弹窗 -->
    <el-dialog v-model="relDialogVisible" title="片段剧情联系" width="520px">
      <el-form label-width="100px">
        <el-form-item label="从片段">
          <el-select v-model="relForm.fromSegmentId" placeholder="选择片段">
            <el-option v-for="s in allSegments" :key="s.id" :label="s._fullTitle" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="到片段">
          <el-select v-model="relForm.toSegmentId" placeholder="选择片段">
            <el-option v-for="s in allSegments" :key="s.id" :label="s._fullTitle" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="连线样式">
          <el-radio-group v-model="relForm.arrow">
            <el-radio :value="1">带箭头</el-radio>
            <el-radio :value="0">不带箭头（可重合）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="联系说明">
          <el-input v-model="relForm.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button v-if="relForm.id" type="danger" :disabled="isGuest" @click="deleteRelation">删除</el-button>
        <el-button @click="relDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="isGuest" @click="saveRelation">保存</el-button>
      </template>
    </el-dialog>

    <!-- 多选删除大段落弹窗 -->
    <el-dialog v-model="sectionDeleteDialogVisible" title="删除大段落" width="480px">
      <el-alert type="warning" :closable="false" style="margin-bottom: 16px">
        请选择要删除的大段落，删除后其下所有片段将一并删除，且不可恢复。
      </el-alert>
      <el-checkbox-group v-model="selectedSectionsToDelete">
        <div v-for="sec in sections" :key="sec.id" style="padding: 8px 0; border-bottom: 1px solid #eee">
          <el-checkbox :value="sec.id">
            <span style="font-weight: 600">{{ sec.title }}</span>
            <span style="color: #999; margin-left: 12px; font-size: 12px">
              {{ sec.segments?.length || 0 }} 个片段
            </span>
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="sectionDeleteDialogVisible = false">取消</el-button>
        <el-button type="danger" :disabled="isGuest || selectedSectionsToDelete.length === 0" @click="confirmSectionDelete">
          确认删除（{{ selectedSectionsToDelete.length }}）
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, watch, computed } from 'vue'
import { Plus, Minus, Connection, Warning, Aim, ChatDotRound } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'
import { isGuest } from '../store/auth'
import SegmentDetailPanel from '../components/SegmentDetailPanel.vue'
import SegmentEditorDialog from '../components/SegmentEditorDialog.vue'

const parts = ref([])
const currentPartId = ref(null)
const timeline = ref(null)

// ---- 作品 ----
const works = ref([])
const currentWorkId = ref(null)
const currentWork = computed(() => works.value.find(w => String(w.id) === String(currentWorkId.value)) || null)
const workDialogVisible = ref(false)
const workForm = reactive({ id: null, title: '', synopsis: '' })

function formatTime(ts) {
  if (!ts) return '—'
  const d = new Date(Number(ts))
  if (Number.isNaN(d.getTime())) return '—'
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

async function loadWorks(selectId) {
  works.value = await http.get('/work') || []
  if (!works.value.length) {
    currentWorkId.value = null
    return
  }
  const keep = selectId != null ? selectId : currentWorkId.value
  currentWorkId.value = works.value.some(w => String(w.id) === String(keep))
    ? keep
    : works.value[0].id
}

/** 只刷新当前作品的“最后更新时间”，不打断编辑 */
async function refreshWorkTime() {
  if (!currentWorkId.value) return
  try {
    const fresh = await http.get(`/work/${currentWorkId.value}`)
    const idx = works.value.findIndex(w => String(w.id) === String(fresh.id))
    if (idx >= 0) works.value[idx] = fresh
  } catch (e) {
    // 刷新失败不影响编辑
  }
}

async function onWorkChange() {
  selectedSegmentId.value = null
  selectedSectionId.value = null
  currentPartId.value = null
  currentVolumeId.value = null
  timeline.value = null
  parts.value = []
  await loadParts(true)
}

async function addWork() {
  try {
    const { value } = await ElMessageBox.prompt('作品名称', '新建作品', {
      inputValue: '新作品',
      inputValidator: v => (v && v.trim() ? true : '名称不能为空')
    })
    if (!value) return
    const created = await http.post('/work', { title: value.trim(), synopsis: '' })
    await loadWorks(created.id)
    await onWorkChange()
    ElMessage.success('已新建作品，可在「管理」里补充简介')
  } catch (e) {
    if (e !== 'cancel') console.error('addWork error', e)
  }
}

function openWorkDialog() {
  if (!currentWork.value) {
    ElMessage.warning('请先选择或新建作品')
    return
  }
  workForm.id = currentWork.value.id
  workForm.title = currentWork.value.title
  workForm.synopsis = currentWork.value.synopsis || ''
  workDialogVisible.value = true
}

async function saveWork() {
  if (!workForm.title || !workForm.title.trim()) {
    ElMessage.warning('作品名称不能为空')
    return
  }
  await http.put(`/work/${workForm.id}`, {
    title: workForm.title.trim(),
    synopsis: workForm.synopsis || ''
  })
  workDialogVisible.value = false
  await loadWorks(currentWorkId.value)
  ElMessage.success('已保存作品信息')
}

async function deleteWork() {
  const id = workForm.id || currentWorkId.value
  if (!id) return
  await http.delete(`/work/${id}`)
  workDialogVisible.value = false
  await loadWorks()
  await onWorkChange()
  ElMessage.success('已删除作品')
}
const volumes = computed(() => timeline.value?.volumes || [])
const currentVolumeId = ref(null)
// 当前部是否使用「卷」层
const currentPart = computed(() => parts.value.find(p => String(p.id) === String(currentPartId.value)) || null)
const volumeless = computed(() => !!currentPart.value && currentPart.value.volumeEnabled === false)
const currentVolume = computed(() => volumes.value.find(v => String(v.id) === String(currentVolumeId.value)) || null)
const sections = computed(() => currentVolume.value?.sections || [])
const geoList = ref([])
const selectedSegmentId = ref(null)

// 当前选中片段所属大段落的片段总数
const currentSectionTotal = computed(() => {
  if (!selectedSegmentId.value) return 0
  for (const sec of sections.value) {
    if ((sec.segments || []).find(s => s.id === selectedSegmentId.value)) {
      return (sec.segments || []).length
    }
  }
  return 0
})

const mermaidRef = ref(null)
const mermaidSvgContainer = ref(null)
const overlaySvgRef = ref(null)
const timelineColumnsRef = ref(null)
const canvasScale = ref(0.7)
const sectionListOpen = ref(false)
const locationSvgRef = ref(null)
const relationSvgRef = ref(null)
const timelineWrapRef = ref(null)
const rendering = ref(false)
const overlay = ref(null)
const locationBoxes = ref([])
const renderedRelations = ref([])

// 自定义时序图布局常量
const columnWidth = 180
const columnGap = 60
const headerHeight = 56
const footerHeight = 50
const segmentHeight = 48
const segmentMargin = 16
const locationGap = 40 // 地点变化时的额外间距

// 排序后的大段落
const sortedSections = computed(() => {
  return [...(sections.value || [])].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
})

// 获取大段落内排序后的片段
function sortedSegments(sec) {
  return [...(sec.segments || [])].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
}

// 计算片段的top偏移（独立排列，地点变化时增加间距）
function getSegmentTop(seg, sec) {
  const segs = sortedSegments(sec)
  const idx = segs.findIndex(s => s.id === seg.id)
  if (idx <= 0) return 0
  let top = 0
  for (let i = 1; i <= idx; i++) {
    top += segmentHeight + segmentMargin
    // 地点变化时增加额外间距
    if (segs[i].locationId !== segs[i - 1].locationId) {
      top += locationGap
    }
  }
  return top
}

// 拖拽平移 - 直接操作DOM，不用响应式避免重新渲染
let panOffsetX = 0
let panOffsetY = 0
let isPanning = false
let hasPanned = false
let panStartX = 0
let panStartY = 0
let panStartOffsetX = 0
let panStartOffsetY = 0

function onPanStart(ev) {
  if (ev.button !== 0) return
  isPanning = true
  hasPanned = false
  panStartX = ev.clientX
  panStartY = ev.clientY
  panStartOffsetX = panOffsetX
  panStartOffsetY = panOffsetY
  document.addEventListener('mousemove', onPanMove)
  document.addEventListener('mouseup', onPanEnd)
}
function onPanMove(ev) {
  if (!isPanning) return
  const dx = ev.clientX - panStartX
  const dy = ev.clientY - panStartY
  if (Math.abs(dx) > 3 || Math.abs(dy) > 3) hasPanned = true
  const maxOffset = 3000
  panOffsetX = Math.max(-maxOffset, Math.min(maxOffset, panStartOffsetX + dx))
  panOffsetY = Math.max(-maxOffset, Math.min(maxOffset, panStartOffsetY + dy))
  if (mermaidRef.value) {
    mermaidRef.value.style.transform = `translate(${panOffsetX}px, ${panOffsetY}px)`
  }
}
function onPanEnd() {
  isPanning = false
  document.removeEventListener('mousemove', onPanMove)
  document.removeEventListener('mouseup', onPanEnd)
  setTimeout(() => { hasPanned = false }, 100)
}
function centerTimeline() {
  panOffsetX = 0
  panOffsetY = 0
  if (mermaidRef.value) {
    mermaidRef.value.style.transform = 'translate(0px, 0px)'
  }
}

function zoomIn() {
  canvasScale.value = Math.min(canvasScale.value + 0.1, 3)
}
function zoomOut() {
  canvasScale.value = Math.max(canvasScale.value - 0.1, 0.3)
}
function resetZoom() {
  canvasScale.value = 1
}

const partDialogVisible = ref(false)
const segDialogVisible = ref(false)
const segForm = reactive({ id: null, sectionId: null, title: '', description: '', backgroundStory: '', locationId: null, orderNum: 1 })

const relDialogVisible = ref(false)
const relForm = reactive({ id: null, fromSegmentId: null, toSegmentId: null, description: '', arrow: 1 })

const volDialogVisible = ref(false)
const volForm = reactive({ id: null, title: '', ending: '' })
const selectedSectionId = ref(null)
const sectionDeleteDialogVisible = ref(false)
const selectedSectionsToDelete = ref([])
const selectedSectionTitle = computed(() => {
  if (!selectedSectionId.value) return ''
  const s = sections.value.find(s => String(s.id) === String(selectedSectionId.value))
  return s ? s.title : ''
})

const openingPos = ref(null)
const endingPos = ref(null)
let timelineClickHandler = null
const clickState = { posMap: {}, relationsToDraw: [], svgWidth: 800, svgHeight: 600, titleToSegment: {}, vbX: 0, vbY: 0, vbW: 800, vbH: 600 }
// 位置计算相关
function onTimelineClick(ev) {
  if (timelineClickHandler) timelineClickHandler(ev)
}

const allSegments = computed(() => {
  if (!sections.value) return []
  const arr = []
  sections.value.forEach(sec => {
    ;(sec.segments || []).forEach(s => arr.push({ ...s, _fullTitle: `[${sec.title}] ${s.title}` }))
  })
  return arr
})

async function loadParts(reset = false) {
  if (!currentWorkId.value) {
    parts.value = []
    currentPartId.value = null
    currentVolumeId.value = null
    timeline.value = null
    renderedRelations.value = []
    await nextTick()
    renderTimeline()
    return
  }
  parts.value = await http.get('/novel/part', { params: { workId: currentWorkId.value } }) || []
  const keepCurrent = parts.value.some(p => String(p.id) === String(currentPartId.value))
  if (!reset && keepCurrent) return
  if (!parts.value.length) {
    currentPartId.value = null
    currentVolumeId.value = null
    timeline.value = null
    renderedRelations.value = []
    await nextTick()
    renderTimeline()
    return
  }
  currentPartId.value = parts.value[0].id
  await onPartChange()
}

async function onPartChange() {
  selectedSegmentId.value = null
  loadTodo()
  const oldVolumeId = currentVolumeId.value
  currentVolumeId.value = null
  timeline.value = await http.get(`/novel/part/${currentPartId.value}/timeline`)
  // 先设置当前卷，再加载关系线和渲染
  if (volumes.value.length) {
    currentVolumeId.value = volumes.value[0].id
    // 如果卷ID没变，watch不会触发，需要手动加载
    if (String(oldVolumeId) === String(volumes.value[0].id)) {
      await loadTimeline(true)
    }
    // 如果卷ID变了，watch会自动触发loadTimeline
  } else {
    await loadTimeline(true)
  }
}

let loadTimelineTimer = null
async function loadTimeline(immediate = false) {
  if (!currentPartId.value) { timeline.value = null; renderedRelations.value = []; return }
  
  const doLoad = async () => {
    // 如果timeline还没加载，先加载
    if (!timeline.value) {
      timeline.value = await http.get(`/novel/part/${currentPartId.value}/timeline`)
    }
    await nextTick()
    // 加载关系线
    try {
      const allRels = await http.get('/segment/relation', { params: { partId: currentPartId.value } }) || []
      // 获取当前卷所有片段ID
      const currentSegIds = new Set()
      sections.value.forEach(sec => {
        (sec.segments || []).forEach(s => currentSegIds.add(s.id))
      })
      renderedRelations.value = allRels.filter(r => currentSegIds.has(r.fromSegmentId) && currentSegIds.has(r.toSegmentId))
    } catch (e) {
      renderedRelations.value = []
    }
    renderTimeline()
    // 任何改动都会刷新作品的“最后更新时间”
    await refreshWorkTime()
  }
  
  if (immediate) {
    if (loadTimelineTimer) { clearTimeout(loadTimelineTimer); loadTimelineTimer = null }
    await doLoad()
  } else {
    if (loadTimelineTimer) clearTimeout(loadTimelineTimer)
    loadTimelineTimer = setTimeout(doLoad, 200)
  }
}

function switchVolume(volId) {
  currentVolumeId.value = volId
  selectedSegmentId.value = null
  selectedSectionId.value = null
  loadTimeline()
}

/**
 * 保存后强制从后端重新拉一次 timeline 再重绘。
 * 只调用 loadTimeline() 是不够的：它看到 timeline.value 已存在就直接重绘，
 * 地点名称/颜色这些服务端算好的字段会一直是旧的，画布看起来“没反应”。
 */
async function refreshTimelineData() {
  if (!currentPartId.value) {
    timeline.value = null
    renderedRelations.value = []
    return
  }
  const keepVolume = currentVolumeId.value
  timeline.value = await http.get(`/novel/part/${currentPartId.value}/timeline`)
  const stillValid = volumes.value.some(v => String(v.id) === String(keepVolume))
  if (!stillValid) {
    currentVolumeId.value = volumes.value.length ? volumes.value[0].id : null
  }
  await loadTimeline(true)
}

function reloadTimeline() {
  refreshTimelineData()
}

// 监听当前卷变化，重新渲染时序图
watch(currentVolumeId, () => {
  if (currentVolumeId.value) {
    selectedSectionId.value = null
    selectedSegmentId.value = null
    loadTimeline()
  }
})

// ================= 自绘时序图 =================
// 列 = 大段落，行 = 该大段落内的片段序号；全部按网格计算，位置确定、不会错位。
const LAYOUT = {
  colW: 190, colGap: 64,
  headerH: 58, endBoxH: 44,
  segH: 54, segGap: 40,          // 片段之间的上下间距（需容纳区域框上下留白与框间距）
  padX: 48, padTop: 12,
  gapAfterHeader: 24, gapBeforeEnd: 34, gapBeforeSummary: 14
}

function colX(i) {
  return LAYOUT.padX + i * (LAYOUT.colW + LAYOUT.colGap)
}

// 首行之前额外留出内容高度 10% 的空白（渲染时按实际行数计算）
let contentShift = 0

function rowY(r) {
  return LAYOUT.padTop + LAYOUT.headerH + LAYOUT.gapAfterHeader + contentShift +
    r * (LAYOUT.segH + LAYOUT.segGap)
}

function esc(text) {
  return String(text == null ? '' : text)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function clip(text, maxChars) {
  const t = String(text || '')
  return t.length > maxChars ? t.slice(0, maxChars - 1) + '…' : t
}

function wrapLines(text, width, fontSize) {
  const cpl = Math.max(6, Math.floor((width - 14) / fontSize))
  const lines = []
  const src = String(text || '')
  for (let i = 0; i < src.length && lines.length < 6; i += cpl) {
    lines.push(src.slice(i, i + cpl))
  }
  if (src.length > cpl * 6) lines[5] = lines[5].slice(0, cpl - 1) + '…'
  return lines
}

function renderTimeline() {
  const host = mermaidSvgContainer.value
  if (!host) return
  contentShift = 0
  const cols = sortedSections.value
  if (!cols.length) {
    host.innerHTML = ''
    return
  }

  // 先按行数算出内容高度，再整体下移 10%，让首行与列头拉开距离
  const maxRows = cols.reduce((m, sec) => Math.max(m, sortedSegments(sec).length), 0)
  const contentSpan = Math.max(1, maxRows) * (LAYOUT.segH + LAYOUT.segGap)
  contentShift = Math.round(contentSpan * 0.04)

  // 层级（从下到上）：
  //   竖线 → 区域框底色 → 关系连线 → 片段盒子 → 列头/结尾/虚线箭头 → 区域名称
  const head = []      // 最底层：竖线
  const mid = []       // 地点框（底色）
  const boxes = {}     // segmentId -> 位置
  const body = []      // 片段盒子
  const top = []       // 列头、齿轮、结尾框、总结、虚线箭头
  const relLayer = []  // 关系线（压在片段下面、区域框上面）

  // 1. 计算每列片段位置
  let contentBottom = rowY(0) + LAYOUT.segH
  cols.forEach((sec, ci) => {
    const segs = sortedSegments(sec)
    segs.forEach((seg, ri) => {
      boxes[seg.id] = { x: colX(ci), y: rowY(ri), w: LAYOUT.colW, h: LAYOUT.segH, col: ci, row: ri, seg }
      contentBottom = Math.max(contentBottom, rowY(ri) + LAYOUT.segH)
    })
  })

  // 每列结尾框的位置：紧跟本列最后一个片段，不再跨列对齐
  const endYOf = (segs) => (segs.length ? rowY(segs.length - 1) + LAYOUT.segH : rowY(0)) + LAYOUT.gapBeforeEnd

  // 2. 竖线
  cols.forEach((sec, ci) => {
    const x = colX(ci) + LAYOUT.colW / 2
    head.push(`<line x1="${x}" y1="${LAYOUT.padTop + LAYOUT.headerH}" x2="${x}" y2="${endYOf(sortedSegments(sec))}"
      stroke="#ddd6fe" stroke-width="1.5" />`)
  })

  // 3. 地点框（底色），标签最后单独画，保证不被片段盖住
  const locLabels = []
  cols.forEach((sec, ci) => {
    const segs = sortedSegments(sec)
    let run = []
    let runLoc = null
    const flush = () => {
      if (!run.length || runLoc == null) { run = []; return }
      const first = run[0]
      const last = run[run.length - 1]
      const color = first.locationColor || '#94a3b8'
      const x = colX(ci) - 10
      const y = rowY(first.__row) - 20        // 上方留白（放地点标签）
      // 下沿留 8px，既不贴片段边框；相邻区域框之间仍空出 40-20-8=12px
      const h = (last.__row - first.__row) * (LAYOUT.segH + LAYOUT.segGap) + LAYOUT.segH + 28
      mid.push(`<rect x="${x}" y="${y}" width="${LAYOUT.colW + 20}" height="${h}" rx="10"
        fill="${esc(color)}" fill-opacity="0.12" stroke="${esc(color)}" stroke-width="1.5" />`)
      locLabels.push(`<text x="${x + 8}" y="${y + 14}" font-size="11" font-style="italic" font-weight="600"
        fill="${esc(color)}" fill-opacity="0.85" style="pointer-events:none">${esc(first.locationName || '未知地点')}</text>`)
      run = []
    }
    segs.forEach((seg, ri) => {
      seg.__row = ri
      const key = seg.locationId == null ? null : String(seg.locationId)
      if (key !== runLoc) { flush(); runLoc = key }
      run.push(seg)
    })
    flush()
  })

  // 4. 关系线：同一对片段之间的多条线自动左右错开
  const rels = renderedRelations.value || []
  const relColors = ['#e74c3c', '#3498db', '#2ecc71', '#f39c12', '#9b59b6', '#1abc9c', '#e67e22', '#34495e']
  const groups = {}
  rels.forEach(r => {
    const key = [r.fromSegmentId, r.toSegmentId].sort((a, b) => a - b).join('-')
    ;(groups[key] = groups[key] || []).push(r)
  })
  // ── 无箭头「链」：同列相邻片段之间连续的无箭头连线视为一组，同组同色 ──
  const noArrowChain = {}        // relId -> chainIndex
  const chainMembers = {}        // chainIndex -> Set(segmentId) 该链涉及的所有片段
  const chainOrder = []
  {
    const byStart = {}
    const incoming = new Set()
    rels.forEach(r => {
      const noA = Number(r.arrow == null ? 1 : r.arrow) === 0
      const a = boxes[r.fromSegmentId]
      const b = boxes[r.toSegmentId]
      if (!noA || !a || !b) return
      if (a.col !== b.col || b.row !== a.row + 1) return
      byStart[r.fromSegmentId] = r
      incoming.add(r.toSegmentId)
    })
    const visited = new Set()
    Object.keys(byStart).map(Number).sort((x, y) => x - y).forEach(startId => {
      if (incoming.has(startId)) return            // 有上游，不是链头
      let cur = byStart[startId]
      if (!cur || visited.has(cur.id)) return
      const idx = chainOrder.length
      chainOrder.push(idx)
      chainMembers[idx] = new Set()
      while (cur && !visited.has(cur.id)) {
        visited.add(cur.id)
        noArrowChain[cur.id] = idx
        chainMembers[idx].add(String(cur.fromSegmentId))
        chainMembers[idx].add(String(cur.toSegmentId))
        cur = byStart[cur.toSegmentId]             // 顺着往下接
      }
    })
  }
  const chainColors = ['#16a34a', '#0891b2', '#a855f7', '#dc2626', '#ca8a04', '#2563eb', '#db2777', '#0f766e']

  // 选中的片段 -> 被「带箭头」连线牵到的另一端片段（这些片段外框要淡绿闪烁）
  const relatedSegIds = new Set()
  {
    const selId = selectedSegmentId.value
    if (selId != null) {
      const selKey = String(selId)
      rels.forEach(r => {
        const from = String(r.fromSegmentId)
        const to = String(r.toSegmentId)
        const chainIdx = noArrowChain[r.id]
        if (chainIdx != null) {
          // 无箭头绿链：整条链上的片段一起点亮（选 C，A、B 也亮）
          const members = chainMembers[chainIdx]
          if (members && (members.has(selKey))) {
            members.forEach(id => relatedSegIds.add(id))
          }
          return
        }
        // 带箭头：只点亮另一端
        if (from === selKey) relatedSegIds.add(to)
        else if (to === selKey) relatedSegIds.add(from)
      })
      relatedSegIds.delete(String(selId))
    }
  }

  // 选中的片段 -> 与它直接相连的连线；链内任一成员相连，整条链都算激活
  const selectedRelIds = new Set()
  const activeChains = new Set()
  {
    const selId = selectedSegmentId.value
    if (selId != null) {
      rels.forEach(r => {
        if (String(r.fromSegmentId) === String(selId) || String(r.toSegmentId) === String(selId)) {
          selectedRelIds.add(r.id)
        }
      })
      rels.forEach(r => {
        const c = noArrowChain[r.id]
        if (c != null && selectedRelIds.has(r.id)) activeChains.add(c)
      })
    }
  }

  // 接线点：同一个片段上所有「出线 + 进线」统一排队错开，
  // 否则上一条线的终点会和下一条线的起点落在同一点上。
  const anchors = {}
  const perSeg = {}
  // 无箭头的连线不参与接线点排队，避免把带箭头的线挤开
  const anchored = rels.filter(r => Number(r.arrow == null ? 1 : r.arrow) !== 0)
  anchored.forEach(r => {
    // 注意分号：以 ( 开头的下一行会被 ASI 拼成一次调用
    if (!perSeg[r.fromSegmentId]) perSeg[r.fromSegmentId] = [];
    perSeg[r.fromSegmentId].push({ relId: r.id, role: 'out' });
    if (!perSeg[r.toSegmentId]) perSeg[r.toSegmentId] = [];
    perSeg[r.toSegmentId].push({ relId: r.id, role: 'in' });
  })
  Object.entries(perSeg).forEach(([segId, list]) => {
    const n = list.length
    list.forEach((item, i) => {
      const off = (i - (n - 1) / 2) * 11
      anchors[`${segId}-${item.role}-${item.relId}`] = Math.max(-22, Math.min(22, off))
    })
  })

  // 同一列内的关系（A 在上、B 在下）其右侧竖干会重合，按终点分道错开
  const sameColLane = {}
  const laneCount = {}
  rels.forEach(r => {
    const a = boxes[r.fromSegmentId]
    const b = boxes[r.toSegmentId]
    if (!a || !b || a.col !== b.col) return
    const k = `${a.col}-${r.toSegmentId}`
    laneCount[k] = (laneCount[k] || 0) + 1
    sameColLane[r.id] = laneCount[k] - 1
  })

  rels.forEach((rel, idx) => {
    const a = boxes[rel.fromSegmentId]
    const b = boxes[rel.toSegmentId]
    if (!a || !b) return
    const noArrow = Number(rel.arrow == null ? 1 : rel.arrow) === 0
    const chainIdx = noArrowChain[rel.id]
    const color = chainIdx != null
      ? chainColors[chainIdx % chainColors.length]
      : relColors[idx % relColors.length]
    const key = [rel.fromSegmentId, rel.toSegmentId].sort((x, y) => x - y).join('-')
    const peers = (groups[key] || [rel]).filter(r => Number(r.arrow == null ? 1 : r.arrow) !== 0)
    const pi = peers.findIndex(x => x.id === rel.id)
    // 无箭头的线允许重合：不偏移
    const spread = noArrow ? 0 : (pi - (peers.length - 1) / 2) * 12

    // 起点/终点使用上面统一分配的接线点
    const offA = noArrow ? 0 : (anchors[`${rel.fromSegmentId}-out-${rel.id}`] || 0)
    const offB = noArrow ? 0 : (anchors[`${rel.toSegmentId}-in-${rel.id}`] || 0)

    let d
    if (a.col === b.col) {
      const lane = noArrow ? 0 : (sameColLane[rel.id] || 0)
      const xr = a.x + a.w + 16 + lane * 14 + spread
      const yA = a.y + a.h / 2 + offA
      const yB = b.y + b.h / 2 + offB
      d = `M ${a.x + a.w} ${yA} L ${xr} ${yA} L ${xr} ${yB} L ${b.x + b.w} ${yB}`
    } else {
      const ltr = a.col < b.col
      const x1 = ltr ? a.x + a.w : a.x
      const x2 = ltr ? b.x : b.x + b.w
      const y1 = a.y + a.h / 2 + offA
      const y2 = b.y + b.h / 2 + offB
      const midX = (x1 + x2) / 2 + spread
      d = `M ${x1} ${y1} L ${midX} ${y1} L ${midX} ${y2} L ${x2} ${y2}`
    }
    // 无箭头的线不显示流动白点（悬停时整组缓慢闪烁，见 CSS）
    const dots = noArrow ? '' : [0, 0.9, 1.8].map(begin => `<circle class="rel-dot" r="3" fill="#ffffff" style="pointer-events:none">
        <animateMotion dur="2.7s" begin="${begin}s" repeatCount="indefinite" path="${d}" />
      </circle>`).join('')

    const active = selectedRelIds.has(rel.id)
    const chainAttr = chainIdx != null ? ` data-chain="c${chainIdx}"` : ''
    const activeCls = active ? ' rel-active' : ''
    const chainCls = (chainIdx != null && activeChains.has(chainIdx)) ? ' chain-flash' : ''
    relLayer.push(`<g class="rel-group${noArrow ? ' rel-noarrow' : ''}${activeCls}${chainCls}" data-rel-id="${rel.id}"${chainAttr} style="cursor:pointer">
      <path d="${d}" fill="none" stroke="transparent" stroke-width="14" style="pointer-events:stroke" />
      <path class="rel-line" d="${d}" fill="none" stroke="${color}" stroke-width="2"
        ${noArrow ? '' : 'marker-end="url(#tlArrow)"'} />
      ${dots}
    </g>`)
  })

  // 5. 片段盒子
  cols.forEach((sec, ci) => {
    sortedSegments(sec).forEach((seg, ri) => {
      const b = boxes[seg.id]
      const selected = String(selectedSegmentId.value) === String(seg.id)
      const related = relatedSegIds.has(String(seg.id))
      body.push(`<g data-seg-id="${seg.id}" class="${related ? 'seg-related' : ''}" style="cursor:pointer">
        <rect x="${b.x}" y="${b.y}" width="${b.w}" height="${b.h}" rx="8"
          fill="url(#segGrad)" stroke="${selected ? '#f59e0b' : '#4fc3f7'}" stroke-width="${selected ? 2.5 : 1.8}"
          filter="url(#segShadow)" />
        <text x="${b.x + b.w / 2}" y="${b.y + b.h / 2 + 4}" text-anchor="middle" font-size="12.5"
          font-weight="600" fill="#0d47a1" style="pointer-events:none">${esc(clip(seg.title, 14))}</text>
      </g>`)
    })
  })

  // 6. 段落之间的虚线箭头（列头之间，从左指向右）
  //    选中某个片段时，它所在大段落左右两侧的箭头会流动起来
  const selIdx = (() => {
    if (!selectedSegmentId.value) return -1
    return cols.findIndex(sec =>
      sortedSegments(sec).some(s => String(s.id) === String(selectedSegmentId.value)))
  })()

  for (let i = 0; i + 1 < cols.length; i++) {
    const y = LAYOUT.padTop + LAYOUT.headerH / 2
    const x1 = colX(i) + LAYOUT.colW + 6
    const x2 = colX(i + 1) - 6
    if (x2 <= x1) continue
    const midX = (x1 + x2) / 2
    const active = selIdx >= 0 && (i === selIdx - 1 || i === selIdx)
    const cls = active ? ' gap-active' : ''
    // 未选中时保留原来的静态箭头；选中时去掉静态箭头，改由移动的三角当箭头
    const marker = active ? '' : ' marker-end="url(#tlArrow)"'
    top.push(`<line class="gap-dash${cls}" x1="${x1}" y1="${y}" x2="${midX}" y2="${y}" stroke="#94a3b8"
      stroke-width="1.4" stroke-dasharray="5 4"${marker} />`)
    top.push(`<line class="gap-dash${cls}" x1="${midX}" y1="${y}" x2="${x2}" y2="${y}" stroke="#94a3b8"
      stroke-width="1.4" stroke-dasharray="5 4" />`)
    if (active) {
      // 单枚箭头匀速走完整条虚线：
      //  · 起点 6% 的路程内淡入，终点前 6% 淡出，不会“啪”地消失或凭空出现；
      //  · 走完立刻从起点重新淡入，中间没有停顿；
      //  · 所有虚线同相位出发，左右两组箭头严格同步。
      top.push(`<polygon points="0,-5.5 11,0 0,5.5" fill="#64748b" style="pointer-events:none">
        <animateMotion dur="1.4s" begin="0s" repeatCount="indefinite" rotate="auto"
          calcMode="linear" keyTimes="0;1" keyPoints="0;1"
          path="M ${x1} ${y} L ${x2} ${y}" />
        <animate attributeName="opacity" dur="1.4s" begin="0s" repeatCount="indefinite"
          calcMode="linear" values="0;1;1;0" keyTimes="0;0.07;0.93;1" />
      </polygon>`)
    }
  }

  // 7. 列头（开始名称框）
  cols.forEach((sec, ci) => {
    const x = colX(ci)
    top.push(`<g data-sec-id="${sec.id}" style="cursor:pointer">
      <rect x="${x}" y="${LAYOUT.padTop}" width="${LAYOUT.colW}" height="${LAYOUT.headerH}" rx="8"
        fill="#ede9fe" stroke="#ddd6fe" stroke-width="1.5" />
      <text x="${x + LAYOUT.colW / 2}" y="${LAYOUT.padTop + LAYOUT.headerH / 2 + 5}" text-anchor="middle"
        font-size="13" font-weight="700" fill="#4c1d95" style="pointer-events:none">${esc(clip(sec.title, 12))}</text>
    </g>`)
    if (!isGuest.value) {
      const cx = x + LAYOUT.colW - 12
      const cy = LAYOUT.padTop + 12
      top.push(`<g class="section-gear" data-sec-id="${sec.id}" style="cursor:pointer">
        <circle cx="${cx}" cy="${cy}" r="9" fill="#eff6ff" stroke="#38bdf8" stroke-width="1.2" />
        <text x="${cx}" y="${cy + 4}" text-anchor="middle" font-size="11" fill="#0284c7"
          style="pointer-events:none">⚙</text>
      </g>`)
    }
  })

  // 8. 列尾（结束名称框）+ 结尾总结：各自跟随本列最后一个片段
  let summaryBottom = 0
  cols.forEach((sec, ci) => {
    const x = colX(ci)
    const endBoxY = endYOf(sortedSegments(sec))
    summaryBottom = Math.max(summaryBottom, endBoxY + LAYOUT.endBoxH)
    top.push(`<g data-sec-id="${sec.id}" style="cursor:pointer">
      <rect x="${x}" y="${endBoxY}" width="${LAYOUT.colW}" height="${LAYOUT.endBoxH}" rx="8"
        fill="#ede9fe" stroke="#ddd6fe" stroke-width="1.5" />
      <text x="${x + LAYOUT.colW / 2}" y="${endBoxY + LAYOUT.endBoxH / 2 + 4}" text-anchor="middle"
        font-size="12" font-weight="600" fill="#6d28d9" style="pointer-events:none">${esc(clip(sec.title, 13))}</text>
    </g>`)

    const text = (sec.ending || '').trim()
    if (!text) return
    const baseY = endBoxY + LAYOUT.endBoxH + LAYOUT.gapBeforeSummary
    const lines = wrapLines(text, LAYOUT.colW, 11)
    const boxH = lines.length * 15 + 10
    top.push(`<rect x="${x}" y="${baseY}" width="${LAYOUT.colW}" height="${boxH}" rx="6"
      fill="rgba(148,163,184,0.16)" stroke="rgba(148,163,184,0.4)" stroke-width="1" />`)
    lines.forEach((line, li) => {
      top.push(`<text x="${x + 7}" y="${baseY + 13 + li * 15}" font-size="11"
        font-family="SimSun, 宋体, 'Songti SC', serif" fill="#475569">${esc(line)}</text>`)
    })
    summaryBottom = Math.max(summaryBottom, baseY + boxH)
  })

  const n = cols.length
  const width = LAYOUT.padX * 2 + n * LAYOUT.colW + Math.max(0, n - 1) * LAYOUT.colGap
  const height = summaryBottom + 40

  host.innerHTML = `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"
    viewBox="0 0 ${width} ${height}" style="display:block;max-width:none">
    <defs>
      <linearGradient id="segGrad" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#e3f2fd" /><stop offset="100%" stop-color="#bbdefb" />
      </linearGradient>
      <filter id="segShadow" x="-20%" y="-20%" width="140%" height="140%">
        <feDropShadow dx="0" dy="2" stdDeviation="2" flood-color="#4fc3f7" flood-opacity="0.35" />
      </filter>
      <marker id="tlArrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto">
        <path d="M 0 0 L 10 5 L 0 10 z" fill="#94a3b8" />
      </marker>
    </defs>
    ${head.join('\n')}
    ${mid.join('\n')}
    ${relLayer.join('\n')}
    ${body.join('\n')}
    ${top.join('\n')}
    ${locLabels.join('\n')}
  </svg>`

  // 9. 交互
  host.querySelectorAll('[data-seg-id]').forEach(el => {
    el.addEventListener('click', (ev) => {
      ev.stopPropagation()
      if (hasPanned) return
      selectedSegmentId.value = Number(el.dataset.segId)
      renderTimeline()
    })
  })
  host.querySelectorAll('[data-sec-id]').forEach(el => {
    el.addEventListener('click', (ev) => {
      ev.stopPropagation()
      if (hasPanned) return
      const sec = cols.find(x => String(x.id) === el.dataset.secId)
      if (sec) editSection(sec)
    })
  })
  // 无箭头链：鼠标进入任一成员，整条链一起缓慢闪烁
  host.querySelectorAll('.rel-group[data-chain]').forEach(el => {
    const chain = el.dataset.chain
    const members = () => host.querySelectorAll(`.rel-group[data-chain="${chain}"]`)
    el.addEventListener('mouseenter', () => {
      members().forEach(m => m.classList.add('chain-flash'))
    })
    el.addEventListener('mouseleave', () => {
      members().forEach(m => m.classList.remove('chain-flash'))
    })
  })

  host.querySelectorAll('.rel-group').forEach(el => {
    el.addEventListener('click', (ev) => {
      ev.stopPropagation()
      ev.preventDefault()
      const rel = (renderedRelations.value || []).find(r => String(r.id) === el.dataset.relId)
      if (rel) openRelationDialog(rel)
    })
  })
}

// ---- 部/卷管理 ----
function openPartDialog() { partDialogVisible.value = true }
function addPartRow() { parts.value.push({ title: '新部', orderNum: parts.value.length + 1, volumeEnabled: true }) }
async function savePart(p) {
  if (p.id) await http.put(`/novel/part/${p.id}`, p)
  else {
    const created = await http.post('/novel/part', { ...p, workId: currentWorkId.value })
    p.id = created.id
  }
  await loadParts()
  await refreshWorkTime()
}
async function toggleVolumeEnabled(p) {
  try {
    await http.put(`/novel/part/${p.id}`, { volumeEnabled: p.volumeEnabled })
    ElMessage.success(p.volumeEnabled ? '已开启分卷' : '已关闭分卷：大段落直接挂在部下')
  } catch (e) {
    p.volumeEnabled = !p.volumeEnabled   // 后端拒绝时回滚开关
    return
  }
  await loadParts()
  await onPartChange()
}

async function removePart(p) {
  await http.delete(`/novel/part/${p.id}`)
  await loadParts()
  await refreshWorkTime()
}

// ---- 卷操作 ----
async function addVolume() {
  if (!currentPartId.value) { ElMessage.warning('请先选择或新增一个部'); return }
  try {
    const { value } = await ElMessageBox.prompt('卷名称', '新增卷', { inputValue: '新卷' })
    if (!value) return
    await http.post('/novel/volume', {
      partId: currentPartId.value,
      title: value,
      orderNum: volumes.value.length + 1
    })
    ElMessage.success('已新增卷')
    await refreshTimelineData()
    // 选中新卷
    const newVol = volumes.value[volumes.value.length - 1]
    if (newVol) currentVolumeId.value = newVol.id
  } catch (e) {
    console.error('addVolume error', e)
  }
}
function editCurrentVolume() {
  if (!currentVolume.value) { ElMessage.warning('请先选择一个卷'); return }
  ElMessageBox.prompt('卷名称', '编辑卷', { inputValue: currentVolume.value.title })
    .then(async ({ value }) => {
      if (!value) return
      await http.put(`/novel/volume/${currentVolume.value.id}`, { title: value })
      ElMessage.success('已保存卷')
      await refreshTimelineData()
    }).catch(() => {})
}
async function removeCurrentVolume() {
  if (!currentVolume.value) { ElMessage.warning('请先选择一个卷'); return }
  await ElMessageBox.confirm(`确认删除卷「${currentVolume.value.title}」及其所有大段落和片段？`, '警告', { type: 'warning' })
  await http.delete(`/novel/volume/${currentVolume.value.id}`)
  ElMessage.success('已删除卷')
  currentVolumeId.value = null
  await refreshTimelineData()
  if (volumes.value.length) currentVolumeId.value = volumes.value[0].id
}

// ---- 大段落操作 ----
async function addSection() {
  if (!currentVolumeId.value) { ElMessage.warning('请先选择一个卷'); return }
  try {
    const { value } = await ElMessageBox.prompt('大段落名称', '新增大段落', { inputValue: '新段落' })
    if (!value) return
    await http.post('/novel/section', {
      volumeId: currentVolumeId.value,
      title: value,
      ending: '',
      orderNum: sections.value.length + 1
    })
    ElMessage.success('已新增大段落')
    await refreshTimelineData()
  } catch (e) {
    console.error('addSection error', e)
  }
}
function editSection(sec) {
  if (isGuest.value) return
  volForm.id = sec.id
  volForm.title = sec.title
  volForm.ending = sec.ending || ''
  volDialogVisible.value = true
}
function editSelectedSection() {
  if (!selectedSectionId.value) { ElMessage.warning('请先点击时序图中的大段落名称框选中'); return }
  const s = sections.value.find(x => String(x.id) === String(selectedSectionId.value))
  if (s) editSection(s)
}
async function removeSelectedSection() {
  if (!selectedSectionId.value) { ElMessage.warning('请先点击时序图中的大段落名称框选中'); return }
  const s = sections.value.find(x => String(x.id) === String(selectedSectionId.value))
  if (!s) return
  await ElMessageBox.confirm(`确认删除大段落「${s.title}」及其所有片段？`, '警告', { type: 'warning' })
  await http.delete(`/novel/section/${s.id}`)
  ElMessage.success('已删除大段落')
  selectedSectionId.value = null
  await loadTimeline()
}
function openSectionDeleteDialog() {
  selectedSectionsToDelete.value = []
  sectionDeleteDialogVisible.value = true
}
async function confirmSectionDelete() {
  if (selectedSectionsToDelete.value.length === 0) return
  const names = selectedSectionsToDelete.value.map(id => {
    const s = sections.value.find(x => String(x.id) === String(id))
    return s ? s.title : ''
  }).filter(Boolean).join('、')
  sectionDeleteDialogVisible.value = false
  try {
    await ElMessageBox.confirm(
      `确认删除以下 ${selectedSectionsToDelete.value.length} 个大段落及其所有片段？\n${names}`,
      '二次确认',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
  } catch { return }
  for (const id of selectedSectionsToDelete.value) {
    await http.delete(`/novel/section/${id}`)
  }
  ElMessage.success(`已删除 ${selectedSectionsToDelete.value.length} 个大段落`)
  selectedSectionId.value = null
  selectedSectionsToDelete.value = []
  await refreshTimelineData()
}
async function saveVolume() {
  try {
    await http.put(`/novel/section/${volForm.id}`, { title: volForm.title, ending: volForm.ending })
    ElMessage.success('已保存大段落')
    volDialogVisible.value = false
    await refreshTimelineData()
  } catch (e) {
    console.error('saveSection error', e)
    ElMessage.error('保存失败：' + (e?.message || '未知错误'))
  }
}

// ---- 片段 ----
function selectSegment(seg) {
  selectedSegmentId.value = typeof seg === 'object' ? seg.id : seg
}

async function editSegment(id) {
  const full = await http.get(`/novel/segment/${id}`)
  segForm.id = full.id
  segForm.sectionId = full.sectionId
  segForm.title = full.title
  segForm.description = full.description
  segForm.backgroundStory = full.backgroundStory
  segForm.locationId = full.locationId
  segForm.orderNum = full.orderNum
  segDialogVisible.value = true
}

async function deleteSegment(id) {
  await ElMessageBox.confirm('确认删除该片段？', '提示', { type: 'warning' })
  await http.delete(`/novel/segment/${id}`)
  ElMessage.success('已删除')
  if (selectedSegmentId.value === id) selectedSegmentId.value = null
  await loadTimeline()
}

// ---- 投稿待办 ----
const todoVisible = ref(false)
const todoLoading = ref(false)
const sugRows = ref([])
const expandSuggestions = ref(false)

/** 开发者看的是待看数量，游客看的是全部建议总数 */
const todoCount = computed(() => isGuest.value
  ? sugRows.value.length
  : sugRows.value.filter(r => (r.status || 0) === 0).length)


async function loadTodo() {
  if (!currentPartId.value) { sugRows.value = []; return }
  try {
    const rows = await http.get('/suggestion/list', {
      params: { partId: currentPartId.value }
    }) || []
    // 双方都按时间倒序；开发者额外把「待看」提到最上面
    rows.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
    if (!isGuest.value) {
      rows.sort((a, b) => {
        const pa = (a.status || 0) === 0 ? 0 : 1
        const pb = (b.status || 0) === 0 ? 0 : 1
        if (pa !== pb) return pa - pb
        return (b.createdAt || 0) - (a.createdAt || 0)
      })
    }
    sugRows.value = rows
  } catch (e) {
    sugRows.value = []
  }
}

async function openTodo() {
  todoVisible.value = true
  todoLoading.value = true
  try {
    await loadTodo()
  } finally {
    todoLoading.value = false
  }
}

function jumpToSegment(segmentId) {
  expandSuggestions.value = true
  selectedSegmentId.value = segmentId
  editorSegmentId.value = segmentId
  editorVisible.value = true
  todoVisible.value = false
}

const editorVisible = ref(false)
const editorSegmentId = ref(null)
function openSegmentEditor(segmentId) {
  expandSuggestions.value = false
  editorSegmentId.value = segmentId
  editorVisible.value = true
}

function onPanelDeleted() {
  selectedSegmentId.value = null
}

async function onMoveOrder({ segmentId, direction }) {
  // 只请求“移动”接口，服务端只改 order_num，正文/地点不会被覆盖
  try {
    await http.post(`/novel/segment/${segmentId}/move`, { direction })
    await refreshTimelineData()
    selectedSegmentId.value = null
    await nextTick()
    selectedSegmentId.value = segmentId
    ElMessage.success(direction < 0 ? '已上移' : '已下移')
  } catch (e) {
    ElMessage.error('排序失败：' + (e?.message || e))
  }
}

async function addSegment() {
  if (!sections.value.length) { ElMessage.warning('请先创建大段落'); return }
  // 默认添加到第一个大段落，或选中的大段落
  let targetSec = sections.value.find(s => String(s.id) === String(selectedSectionId.value))
  if (!targetSec) targetSec = sections.value[0]
  const nextOrder = (targetSec?.segments?.length || 0) + 1
  segForm.id = null
  segForm.sectionId = Number(targetSec.id)
  segForm.title = `片段 ${nextOrder}`
  segForm.description = ''
  segForm.backgroundStory = ''
  segForm.locationId = null
  segForm.orderNum = nextOrder
  segDialogVisible.value = true
}
async function saveSegment() {
  if (segForm.id) {
    await http.put(`/novel/segment/${segForm.id}`, { ...segForm })
  } else {
    await http.post('/novel/segment', { ...segForm })
  }
  ElMessage.success('已保存')
  segDialogVisible.value = false
  await refreshTimelineData()
}

// ---- 关系 ----
function openRelationDialog(existing) {
  if (existing) {
    relForm.id = existing.id
    relForm.fromSegmentId = existing.fromSegmentId
    relForm.toSegmentId = existing.toSegmentId
    relForm.description = existing.description
    relForm.arrow = existing.arrow == null ? 1 : Number(existing.arrow)
  } else {
    relForm.id = null
    relForm.fromSegmentId = null
    relForm.toSegmentId = null
    relForm.description = ''
    relForm.arrow = 1
  }
  relDialogVisible.value = true
}
async function saveRelation() {
  if (!relForm.fromSegmentId || !relForm.toSegmentId) {
    ElMessage.warning('请选择从/到片段')
    return
  }
  if (relForm.id) {
    await http.put(`/segment/relation/${relForm.id}`, {
      description: relForm.description,
      arrow: relForm.arrow
    })
  } else {
    await http.post('/segment/relation', { ...relForm })
  }
  ElMessage.success('已保存')
  relDialogVisible.value = false
  await refreshTimelineData()
}
async function deleteRelation() {
  await http.delete(`/segment/relation/${relForm.id}`)
  ElMessage.success('已删除')
  relDialogVisible.value = false
  await refreshTimelineData()
}

async function onAuthChanged() {
  // 登录/退出后按新权限重绘画布（齿轮只在可编辑时出现），并补/清地点数据
  await loadGeoList()
  await loadTodo()
  if (currentPartId.value) refreshTimelineData()
}

async function loadGeoList() {
  if (isGuest.value) { geoList.value = []; return }
  try {
    geoList.value = await http.get('/world-view', { params: { type: 'GEOGRAPHY' } }) || []
  } catch (e) {
    geoList.value = []
  }
}

onMounted(async () => {
  window.addEventListener('plot:auth-changed', onAuthChanged)
  await loadGeoList()
  await loadWorks()
  await loadParts(true)
  // 原生绑定拖拽事件，确保可靠触发
  if (timelineWrapRef.value) {
    timelineWrapRef.value.addEventListener('mousedown', onPanStart)
  }
})
onUnmounted(() => {
  window.removeEventListener('plot:auth-changed', onAuthChanged)
  if (timelineWrapRef.value) {
    timelineWrapRef.value.removeEventListener('mousedown', onPanStart)
  }
  document.removeEventListener('mousemove', onPanMove)
  document.removeEventListener('mouseup', onPanEnd)
})
</script>

<style>
.section-gear circle { transition: fill 0.15s ease; }
.section-gear:hover circle { fill: #dbeafe; }

/* 关系线：默认半透明，鼠标悬停整条线高亮 */
.mermaid-svg-container svg .rel-line { opacity: 0.6; transition: opacity 0.15s ease; }
.mermaid-svg-container svg .rel-group:hover .rel-line { opacity: 1; }
/* 白色光点只在鼠标悬停时出现 */
/* 选中片段时，相邻大段落之间的虚线会流动 */
@keyframes gapDashFlow { to { stroke-dashoffset: -18; } }
.mermaid-svg-container svg .gap-dash.gap-active {
  stroke: #60a5fa;
  animation: gapDashFlow 0.9s linear infinite;
}
/* 选中小片段时，被带箭头连线牵到的其他片段：淡绿色外框闪烁 */
@keyframes segRelatedFlash {
  0%   { stroke: #dcfce7; stroke-width: 2; }
  40%  { stroke: #4ade80; stroke-width: 3; }
  100% { stroke: #4ade80; stroke-width: 2.2; }
}
/* 只闪一次，随后保持绿色（fill-mode both 把最后一帧留下来） */
.mermaid-svg-container svg .seg-related rect {
  animation: segRelatedFlash 0.9s ease-out 1 both;
}

/* 无箭头链悬停：整条链缓慢闪烁（不做白点流动） */
@keyframes chainFlash {
  0%, 100% { opacity: 0.6; }
  50% { opacity: 1; }
}
.mermaid-svg-container svg .rel-group.chain-flash .rel-line {
  animation: chainFlash 2.4s ease-in-out infinite;
}
.mermaid-svg-container svg .rel-group.chain-flash .rel-line {
  stroke-width: 2.6;
}
.mermaid-svg-container svg .rel-dot { opacity: 0; transition: opacity 0.2s ease; }
.mermaid-svg-container svg .rel-group:hover .rel-dot { opacity: 0.95; }
/* 选中小片段时：它关联的带箭头连线自动显示流动白点 */
.mermaid-svg-container svg .rel-group.rel-active .rel-dot { opacity: 0.95; }
.mermaid-svg-container svg .rel-group.rel-active .rel-line { opacity: 1; stroke-width: 2.6; }
</style>

<style scoped>
.page { display: flex; flex-direction: column; height: 100%; overflow: hidden; background: linear-gradient(135deg, #f0f4f9 0%, #d9e2ed 100%); }
.toolbar {
  display: flex; align-items: center; gap: 8px; padding: 12px 20px;
  background: linear-gradient(180deg, rgba(255,255,255,0.9) 0%, rgba(230,238,248,0.95) 100%);
  border-bottom: 1px solid rgba(180,195,215,0.5);
  backdrop-filter: blur(10px);
  box-shadow: 0 2px 12px rgba(100,120,150,0.1);
}
.toolbar :deep(.el-button) {
  background: linear-gradient(180deg, #ffffff 0%, #e8eef5 100%);
  border: 1px solid #c5d0de;
  box-shadow: 0 1px 3px rgba(100,120,150,0.15), inset 0 1px 0 rgba(255,255,255,0.8);
  transition: all 0.2s;
}
.toolbar :deep(.el-button:hover) {
  background: linear-gradient(180deg, #ffffff 0%, #dce5f0 100%);
  box-shadow: 0 2px 6px rgba(100,120,150,0.25), inset 0 1px 0 rgba(255,255,255,0.9);
  transform: translateY(-1px);
}
.toolbar :deep(.el-button--primary) {
  background: linear-gradient(180deg, #5b8def 0%, #3d6fd6 100%);
  border: 1px solid #2d5bb8;
  color: #fff;
}
.toolbar :deep(.el-button--primary:hover) {
  background: linear-gradient(180deg, #6b9df5 0%, #4d7fe6 100%);
}
.lbl { font-size: 13px; color: #5a6a7e; font-weight: 500; }
.work-info {
  display: flex; flex-direction: column; align-items: flex-start; gap: 4px;
  padding: 10px 20px 12px;
  background: linear-gradient(135deg, rgba(30,58,95,0.07) 0%, rgba(61,111,214,0.03) 100%);
  border-bottom: 1px solid rgba(180,195,215,0.3);
}
.work-info.empty { color: #8a9ab0; }
.work-info-text { display: flex; align-items: baseline; gap: 12px; min-width: 0; max-width: 100%; }
.work-info-title {
  font-size: 15px; font-weight: 700; color: #1e3a5f; flex-shrink: 0;
  letter-spacing: 0.5px;
}
.work-info-synopsis {
  font-size: 12.5px; color: #5a6a7e; line-height: 1.5;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  max-width: 60vw;
}
.work-info-meta { font-size: 12px; color: #7a8aa0; }
.work-dialog-meta { font-size: 12px; color: #7a8aa0; text-align: right; padding-top: 4px; }
.empty-hint {
  margin: 12px 20px 0; padding: 10px 14px;
  font-size: 13px; color: #3d6fd6;
  background: rgba(91,141,239,0.08);
  border: 1px dashed rgba(91,141,239,0.45);
  border-radius: 8px;
}
.section-toolbar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 20px;
  background: linear-gradient(135deg, rgba(30,58,95,0.08) 0%, rgba(61,111,214,0.05) 100%);
  border-bottom: 1px solid rgba(180,195,215,0.3);
}
.section-title {
  font-size: 16px; font-weight: 700;
  background: linear-gradient(135deg, #1e3a5f 0%, #3d6fd6 50%, #5b8def 100%);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text;
  display: flex; align-items: center; gap: 8px;
  letter-spacing: 1px;
}
.section-title .title-icon {
  font-size: 14px; color: #3d6fd6;
  animation: pulse 2s ease-in-out infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.6; transform: scale(1.2); }
}
.section-title .title-sub {
  font-size: 10px; font-weight: 400; color: #8a9ab0;
  letter-spacing: 2px; text-transform: uppercase;
  -webkit-text-fill-color: #8a9ab0;
}
.section-actions { display: flex; align-items: center; gap: 12px; }
.action-group {
  display: flex; align-items: center; gap: 6px;
  padding: 4px 10px;
  background: rgba(255,255,255,0.6);
  border: 1px solid rgba(180,195,215,0.4);
  border-radius: 8px;
}
.group-label {
  font-size: 11px; font-weight: 600; color: #7a8aa0;
  padding-right: 6px; border-right: 1px solid rgba(180,195,215,0.3);
  margin-right: 4px;
}
.action-divider {
  width: 2px; height: 24px;
  background: linear-gradient(180deg, transparent, rgba(180,195,215,0.5), transparent);
}
.volume-tabs {
  display: flex; padding: 6px 20px 0;
  background: linear-gradient(180deg, rgba(240,245,252,0.9) 0%, rgba(225,233,244,0.95) 100%);
  gap: 4px;
}
.vol-tab {
  padding: 8px 20px;
  background: linear-gradient(180deg, #ffffff 0%, #e5ecf5 100%);
  border: 1px solid #c5d0de;
  border-bottom: none;
  border-radius: 6px 6px 0 0;
  color: #5a6a7e;
  font-weight: 500;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 -1px 3px rgba(100,120,150,0.1);
  transition: all 0.2s;
}
.vol-tab:hover {
  background: linear-gradient(180deg, #ffffff 0%, #dce5f0 100%);
}
.vol-tab.active {
  background: linear-gradient(180deg, #ffffff 0%, #f0f5fc 100%);
  color: #3d6fd6;
  border-color: #a0b8d8;
  box-shadow: 0 -2px 8px rgba(61,111,214,0.15);
}
.vol-tabs-wrap {
  display: flex; align-items: center; padding: 0 20px;
  background: linear-gradient(180deg, rgba(240,245,252,0.9) 0%, rgba(225,233,244,0.95) 100%);
  border-bottom: 1px solid rgba(180,195,215,0.4);
}
.vol-tabs { flex: 1; }
.vol-tabs :deep(.el-tabs__header) { margin: 8px 0 0; }
.vol-tabs :deep(.el-tabs__item) {
  background: linear-gradient(180deg, #ffffff 0%, #e5ecf5 100%);
  border: 1px solid #c5d0de;
  border-bottom: none;
  border-radius: 6px 6px 0 0;
  margin-right: 4px;
  color: #5a6a7e;
  font-weight: 500;
  box-shadow: 0 -1px 3px rgba(100,120,150,0.1);
}
.vol-tabs :deep(.el-tabs__item.is-active) {
  background: linear-gradient(180deg, #ffffff 0%, #f0f5fc 100%);
  color: #3d6fd6;
  border-color: #a0b8d8;
  box-shadow: 0 -2px 8px rgba(61,111,214,0.15);
}
.edit-vol-btn { margin-left: 8px; margin-bottom: 8px; }
.del-vol-btn { margin-left: 8px; margin-bottom: 8px; }
.add-vol-btn { margin-left: 8px; margin-bottom: 8px; }
.edit-vol-btn, .del-vol-btn {
  background: linear-gradient(180deg, #ffffff 0%, #e8eef5 100%) !important;
  border: 1px solid #c5d0de !important;
  box-shadow: 0 1px 3px rgba(100,120,150,0.15), inset 0 1px 0 rgba(255,255,255,0.8) !important;
}
.del-vol-btn { color: #d64545 !important; border-color: #e0a8a8 !important; }
.body { flex: 1; display: flex; overflow: hidden; padding: 12px; gap: 12px; }
.timeline-wrap {
  flex: 1; position: relative; overflow: hidden; padding: 40px;
  background: linear-gradient(145deg, #ffffff 0%, #f5f8fc 50%, #eef3f9 100%);
  border-radius: 12px;
  border: 1px solid rgba(180,195,215,0.5);
  box-shadow: 0 4px 20px rgba(100,120,150,0.12), inset 0 1px 0 rgba(255,255,255,0.9);
}
.timeline-wrap::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.8), transparent);
  pointer-events: none;
}
.mermaid-container { position: relative; display: inline-block; transition: transform 0.1s ease-out; }
.mermaid-svg-container { display: inline-block; padding: 0 70px; }
.mermaid-svg-container svg { display: block; max-width: none !important; }
.center-btn {
  position: absolute; top: 12px; left: 12px; z-index: 100;
  background: rgba(255,255,255,0.9); border: 1px solid #c5d0de;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}
.center-btn:hover { background: #fff; border-color: #5b8def; color: #5b8def; }
.zoom-control {
  position: absolute; bottom: 12px; right: 12px; z-index: 100;
  background: rgba(255,255,255,0.95); border: 1px solid #c5d0de;
  border-radius: 8px; padding: 4px 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  display: flex; align-items: center; gap: 6px;
}
.zoom-value { font-size: 12px; color: #666; min-width: 40px; text-align: center; }
.section-list {
  position: absolute; top: 50px; left: 12px; z-index: 100;
  background: rgba(255,255,255,0.95); border: 1px solid #c5d0de;
  border-radius: 8px; padding: 8px; min-width: 140px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}
.section-list-title {
  font-size: 12px; font-weight: 600; color: #666;
  padding: 4px 8px; border-bottom: 1px solid #eee; margin-bottom: 4px;
}
.section-list-toggle {
  position: absolute; top: 50px; left: 12px; z-index: 100;
  background: rgba(255,255,255,0.95); border: 1px solid #c5d0de; border-radius: 8px;
  padding: 6px 12px; font-size: 12px; color: #5a6a7e; cursor: pointer;
  box-shadow: 0 2px 8px rgba(100,120,150,0.1);
}
.section-list-toggle:hover { border-color: #5b8def; color: #3d6fd6; }
.section-list-fold { float: right; font-size: 11px; color: #5b8def; margin-left: 8px; font-weight: 400; }
.section-list-item {
  display: flex; align-items: center; gap: 8px;
  padding: 6px 8px; border-radius: 6px; cursor: pointer;
  font-size: 13px; transition: all 0.15s;
}
.section-list-item:hover { background: rgba(91,141,239,0.1); }
.section-list-item.active { background: rgba(91,141,239,0.2); color: #3d6fd6; font-weight: 600; }
.section-idx {
  width: 20px; height: 20px; border-radius: 50%;
  background: linear-gradient(135deg, #5b8def, #3d6fd6);
  color: #fff; font-size: 11px; font-weight: 600;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.section-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.timeline-wrap { cursor: grab; text-align: center; overflow: hidden; }
.timeline-wrap:active { cursor: grabbing; }
.overlay {
  position: absolute; top: 0; left: 0;
  pointer-events: none;
  z-index: 10;
}
.overlay polygon { pointer-events: auto; }
.part-row { display: flex; gap: 8px; align-items: center; margin-bottom: 8px; }
.part-dialog-tip { font-size: 12px; color: #7a8aa0; line-height: 1.6; margin-bottom: 10px; }
.todo-badge {
  display: inline-block; min-width: 16px; margin-left: 4px; padding: 0 4px;
  font-size: 11px; line-height: 16px; color: #fff; background: #e6a23c;
  border-radius: 8px;
}
.todo-empty { font-size: 13px; color: #9ca3af; text-align: center; padding: 40px 0; }
.todo-list { display: flex; flex-direction: column; gap: 10px; }
.todo-row {
  border: 1px solid #e3ebf5; border-radius: 10px; padding: 10px 12px;
  background: #fbfdff; cursor: pointer; transition: all 0.15s;
}
.todo-row:hover { border-color: #5b8def; box-shadow: 0 2px 10px rgba(91, 141, 239, 0.12); }
.todo-head { display: flex; align-items: baseline; gap: 8px; }
.todo-seg { font-size: 13.5px; font-weight: 700; color: #1e3a5f; }
.todo-sec { font-size: 11.5px; color: #8a9ab0; }
.todo-badges { display: flex; gap: 6px; margin-top: 6px; }
.todo-badge-chip {
  font-size: 11px; border-radius: 4px; padding: 1px 6px;
}
.todo-badge-chip.pending { color: #b45309; background: rgba(180, 83, 9, 0.1); }
.todo-badge-chip.accepted { color: #15803d; background: rgba(21, 128, 61, 0.1); }
.todo-badge-chip.rejected { color: #b91c1c; background: rgba(185, 28, 28, 0.1); }
.todo-latest {
  margin-top: 6px; font-size: 12px; color: #5a6a7e; line-height: 1.6;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.todo-author { color: #3d6fd6; font-weight: 600; margin-right: 8px; }
.todo-time { font-size: 11.5px; color: #9ca3af; margin-left: 8px; }
.todo-spacer { flex: 1; }
.todo-content {
  margin-top: 6px; font-size: 12.5px; color: #3d4f63; line-height: 1.7;
  white-space: pre-wrap; word-break: break-word;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden;
}
.part-switch { display: flex; align-items: center; gap: 4px; flex-shrink: 0; }
.part-switch-label { font-size: 12px; color: #5a6a7e; }
</style>
