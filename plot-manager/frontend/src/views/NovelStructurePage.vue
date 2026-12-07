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
        <div class="section-list">
          <div class="section-list-title">大段落</div>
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

    <!-- 投稿待办抽屉 -->
    <el-drawer v-model="todoVisible" :title="isGuest ? '全部片段建议' : '投稿待办'" size="560px">
      <div v-if="todoLoading" class="todo-empty">加载中…</div>

      <!-- 游客：逐条列出全部建议，只读 -->
      <div v-else-if="isGuest" class="todo-list">
        <div v-if="!guestRows.length" class="todo-empty">还没有投稿</div>
        <div
          v-for="row in guestRows"
          :key="row.id"
          class="todo-row"
          @click="jumpToSegment(row.segmentId)"
        >
          <div class="todo-head">
            <span class="todo-seg">{{ row.segmentTitle }}</span>
            <span class="todo-sec">{{ row.sectionTitle }}</span>
            <span class="todo-spacer"></span>
            <span v-if="row.status === 1" class="todo-badge-chip accepted">已采纳</span>
            <span v-else-if="row.status === 2" class="todo-badge-chip rejected">已驳回</span>
            <span v-else class="todo-badge-chip pending">待看</span>
          </div>
          <div class="todo-latest">
            <span class="todo-author">{{ row.author }}</span>
            <span class="todo-time">{{ formatTime(row.createdAt) }}</span>
          </div>
          <div class="todo-content">{{ row.content }}</div>
        </div>
      </div>

      <!-- 开发者：按片段汇总的待办 -->
      <div v-else-if="!todoRows.length" class="todo-empty">还没有投稿</div>
      <div v-else class="todo-list">
        <div
          v-for="row in todoRows"
          :key="row.segmentId"
          class="todo-row"
          @click="jumpToSegment(row.segmentId)"
        >
          <div class="todo-head">
            <span class="todo-seg">{{ row.segmentTitle }}</span>
            <span class="todo-sec">{{ row.sectionTitle }}</span>
          </div>
          <div class="todo-badges">
            <span v-if="row.pending" class="todo-badge-chip pending">待看 {{ row.pending }}</span>
            <span v-if="row.accepted" class="todo-badge-chip accepted">采纳 {{ row.accepted }}</span>
            <span v-if="row.rejected" class="todo-badge-chip rejected">驳回 {{ row.rejected }}</span>
          </div>
          <div class="todo-latest">
            <span class="todo-author">{{ row.latestAuthor }}：</span>{{ row.latestContent }}
          </div>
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
import mermaid from 'mermaid'
import http from '../api'
import { isGuest } from '../store/auth'
import SegmentDetailPanel from '../components/SegmentDetailPanel.vue'
import SegmentEditorDialog from '../components/SegmentEditorDialog.vue'

mermaid.initialize({
  startOnLoad: false,
  theme: 'default',
  securityLevel: 'loose',
  sequence: { useMaxWidth: false, noteMargin: 38, boxMargin: 18, actorMargin: 70, actorWidth: 130, messageMargin: 55 }
})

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
const canvasScale = ref(0.6)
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
const relForm = reactive({ id: null, fromSegmentId: null, toSegmentId: null, description: '' })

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
    await renderMermaid()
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
    await renderMermaid()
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
    await renderMermaid()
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

// 构建 mermaid 定义 - 显示当前部的所有卷，每卷一列（participant）
function buildMermaidDef() {
  if (!sections.value || !sections.value.length) return { def: '', flat: [], volumes: [] }
  const secs = [...sections.value].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
  let def = 'sequenceDiagram\n'
  // 每个大段落是一个 participant（一列）
  secs.forEach((s, i) => {
    def += `    participant V${i} as ${escapeMermaid(s.title)}\n`
  })
  // 按大段落分组，每个大段落内按orderNum排序
  const segGroups = secs.map((sec, si) => {
    const segs = [...(sec.segments || [])]
      .sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
      .map(s => ({ ...s, _vi: si, _sectionId: sec.id, _sectionTitle: sec.title }))
    return { sec, segs }
  })
  const maxLen = Math.max(...segGroups.map(g => g.segs.length), 0)
  // 简单交替排列：第1轮所有大段落的第1个片段，第2轮所有大段落的第2个片段...
  // 不插入任何空Note，间距由Mermaid默认控制，地点框由overlay自动计算
  const allSegs = []
  for (let row = 0; row < maxLen; row++) {
    segGroups.forEach(g => {
      if (g.segs[row]) {
        const globalIdx = allSegs.length
        def += `    Note over V${g.segs[row]._vi},V${g.segs[row]._vi}: ${globalIdx}@${escapeMermaid(g.segs[row].title || '片段')}\n`
        allSegs.push(g.segs[row])
      }
    })
  }
  return { def, flat: allSegs, volumes: secs }
}

function escapeMermaid(t) {
  return String(t || '')
    .replace(/[;\n\r]/g, ' ')
    .replace(/[()]/g, '')
    .replace(/【/g, '[')
    .replace(/】/g, ']')
    .replace(/\[/g, '［')
    .replace(/\]/g, '］')
    .replace(/:/g, '：')
}

let renderQueue = 0
let isRendering = false
async function renderMermaid() {
  if (isRendering) {
    renderQueue++
    return
  }
  isRendering = true
  const { def, flat } = buildMermaidDef()
  if (!def || !mermaidSvgContainer.value) {
    if (mermaidSvgContainer.value) mermaidSvgContainer.value.innerHTML = ''
    overlay.value = null
    locationBoxes.value = []
    renderedRelations.value = []
    isRendering = false
    if (renderQueue > 0) { renderQueue = 0; renderMermaid() }
    return
  }
  try {
    const id = 'mmd-' + Date.now() + '-' + Math.random().toString(36).slice(2, 6)
    const { svg } = await mermaid.render(id, def)
    mermaidSvgContainer.value.innerHTML = svg
    await nextTick()
    await new Promise(r => setTimeout(r, 300))
    const svgEl = mermaidSvgContainer.value.querySelector('svg')
    if (svgEl) {
      const w = svgEl.getAttribute('width') || '800'
      const h = svgEl.getAttribute('height') || '600'
      svgEl.style.cssText = `max-width: none !important; width: ${w}px !important; height: ${h}px !important; display: block !important; pointer-events: auto !important; visibility: visible !important; opacity: 1 !important;`
    }
    await computeOverlay(flat)
  } catch (e) {
    console.error('mermaid render error', e)
    ElMessage.error('时序图渲染失败：' + (e?.message || '未知错误'))
  } finally {
    isRendering = false
    if (renderQueue > 0) {
      renderQueue = 0
      renderMermaid()
    }
  }
}

async function computeOverlay(flat) {
  const container = mermaidSvgContainer.value
  const svg = container.querySelector('svg')
  if (!svg) return
  const posMap = {}
  // 先清除旧的overlay元素，确保计算位置时SVG是干净的
  svg.querySelectorAll('.overlay-elem').forEach(el => el.remove())

  // 添加渐变定义
  let defs = svg.querySelector('defs')
  if (!defs) {
    defs = document.createElementNS('http://www.w3.org/2000/svg', 'defs')
    svg.insertBefore(defs, svg.firstChild)
  }
  if (!defs.querySelector('#segmentGradient')) {
    const grad = document.createElementNS('http://www.w3.org/2000/svg', 'linearGradient')
    grad.setAttribute('id', 'segmentGradient')
    grad.setAttribute('x1', '0%')
    grad.setAttribute('y1', '0%')
    grad.setAttribute('x2', '100%')
    grad.setAttribute('y2', '100%')
    const stop1 = document.createElementNS('http://www.w3.org/2000/svg', 'stop')
    stop1.setAttribute('offset', '0%')
    stop1.setAttribute('stop-color', '#e3f2fd')
    const stop2 = document.createElementNS('http://www.w3.org/2000/svg', 'stop')
    stop2.setAttribute('offset', '100%')
    stop2.setAttribute('stop-color', '#bbdefb')
    grad.appendChild(stop1)
    grad.appendChild(stop2)
    defs.appendChild(grad)
  }

  // 计算SVG内部坐标的辅助函数
  function getSvgInternalPos(el) {
    try {
      const svg = el.ownerSVGElement
      if (!svg) return { x: 0, y: 0 }
      // 使用getCTM计算元素原点(0,0)在SVG坐标系中的位置
      const pt = svg.createSVGPoint()
      pt.x = 0
      pt.y = 0
      const ctm = el.getCTM()
      if (!ctm) return { x: 0, y: 0 }
      const transformed = pt.matrixTransform(ctm)
      return { x: transformed.x, y: transformed.y }
    } catch (e) {
      return { x: 0, y: 0 }
    }
  }

  // 1. 识别片段 - 通过包含@的text元素识别（编号前缀）
  const idxToG = new Map()
  // 优先从data属性读取（后续调用）
  const dataGs = svg.querySelectorAll('g[data-segment-idx]')
  if (dataGs.length > 0) {
    dataGs.forEach(g => {
      const idx = parseInt(g.dataset.segmentIdx)
      if (!idxToG.has(idx)) idxToG.set(idx, g)
    })
  } else {
    // 第一次调用：遍历所有text元素，查找包含@的编号前缀
    const allTexts = svg.querySelectorAll('text')
    allTexts.forEach((textEl, i) => {
      const raw = (textEl.textContent || '').trim()
      // 查找开头的编号前缀：数字@
      const match = raw.match(/^(\d+)@/)
      if (match) {
        const idx = parseInt(match[1])
        // 找到包含rect的父g元素
        let g = textEl.parentElement
        while (g && g !== svg && !g.querySelector('rect')) {
          g = g.parentElement
        }
        if (g && g !== svg && !idxToG.has(idx)) {
          g.dataset.segmentIdx = idx
          idxToG.set(idx, g)
        }
      }
    })
  }
  const outerGs = Array.from(idxToG.values()).sort((a, b) => parseInt(a.dataset.segmentIdx) - parseInt(b.dataset.segmentIdx))
  outerGs.forEach(g => {
    const idx = g.dataset.segmentIdx != null ? parseInt(g.dataset.segmentIdx) : -1
    const segment = flat[idx]
    if (!segment) return
    // 样式修改移到位置计算之后
    // const textEl = g.querySelector('text')
    // const rect = g.querySelector('rect')
    // if (rect) {
    //   rect.setAttribute('rx', '8')
    //   rect.setAttribute('ry', '8')
    //   rect.style.fill = 'url(#segmentGradient)'
    //   rect.style.fillOpacity = '0.95'
    //   rect.style.stroke = '#4fc3f7'
    //   rect.style.strokeWidth = '2'
    //   rect.style.filter = 'drop-shadow(0 2px 6px rgba(79, 195, 247, 0.4))'
    // }
    // if (textEl) {
    //   textEl.style.fill = '#0d47a1'
    //   textEl.style.fontWeight = '600'
    //   textEl.style.fontSize = '13px'
    // }
    // g.style.cursor = 'pointer'
    // g.style.pointerEvents = 'auto'
    // g.onclick = (ev) => {
    //   ev.stopPropagation()
    //   if (hasPanned) return
    //   selectedSegmentId.value = segment.id
    // }
  })

  // 建立id到g元素的映射，供地点框和关系线直接使用
  const idToG = {}
  outerGs.forEach(g => {
    const idx = g.dataset.segmentIdx != null ? parseInt(g.dataset.segmentIdx) : -1
    const segment = flat[idx]
    if (segment) idToG[segment.id] = g
  })

  // 辅助函数：直接从g元素计算位置
  function getPosFromG(segId) {
    const g = idToG[segId]
    if (!g) {
      return null
    }
    try {
      const rect = g.querySelector('rect')
      if (!rect) return null
      const svg = g.ownerSVGElement
      // 使用getBoundingClientRect计算相对于SVG的位置
      const rectEl = rect.getBoundingClientRect()
      const svgEl = svg.getBoundingClientRect()
      // 解析viewBox，计算SVG实际缩放比例（包含CSS transform缩放）
      const viewBox = svg.getAttribute('viewBox')
      let vbX = 0, vbY = 0, vbW = 0, vbH = 0
      if (viewBox) {
        const parts = viewBox.split(/\s+/).map(Number)
        if (parts.length === 4) {
          vbX = parts[0]; vbY = parts[1]; vbW = parts[2]; vbH = parts[3]
        }
      }
      // svgEl.width已经是CSS transform缩放后的宽度，所以scaleX包含了所有缩放
      const scaleX = vbW > 0 ? svgEl.width / vbW : 1
      const scaleY = vbH > 0 ? svgEl.height / vbH : 1
      const x = (rectEl.left - svgEl.left) / scaleX + vbX
      const y = (rectEl.top - svgEl.top) / scaleY + vbY
      const rw = rectEl.width / scaleX
      const rh = rectEl.height / scaleY
      return { x, y, width: rw, height: rh, centerX: x + rw/2, centerY: y + rh/2 }
    } catch (e) {
      return null
    }
  }

  // 计算posMap - 使用getPosFromG（与地点框一致的方法）
  outerGs.forEach(g => {
    const idx = g.dataset.segmentIdx != null ? parseInt(g.dataset.segmentIdx) : -1
    const segment = flat[idx]
    if (!segment) return
    const pos = getPosFromG(segment.id)
    if (pos) {
      posMap[segment.id] = { ...pos, sectionIdx: segment._vi }
    }
  })

  // 位置计算完成后，再统一修改样式和去掉编号前缀（不影响已计算的坐标）
  outerGs.forEach(g => {
    const idx = g.dataset.segmentIdx != null ? parseInt(g.dataset.segmentIdx) : -1
    const segment = flat[idx]
    if (!segment) return
    const textEl = g.querySelector('text')
    const rect = g.querySelector('rect')
    // 去掉编号前缀，只显示标题，并将全角括号改回半角
    if (textEl && textEl.textContent) {
      const raw = textEl.textContent.trim()
      const match = raw.match(/^\d+@(.*)$/)
      if (match) textEl.textContent = match[1].replace(/［/g, '[').replace(/］/g, ']')
    }
    if (rect) {
      rect.setAttribute('rx', '8')
      rect.setAttribute('ry', '8')
      rect.style.fill = 'url(#segmentGradient)'
      rect.style.fillOpacity = '1'
      rect.style.stroke = '#4fc3f7'
      rect.style.strokeWidth = '2'
      rect.style.filter = 'drop-shadow(0 2px 6px rgba(79, 195, 247, 0.4))'
    }
    if (textEl) {
      textEl.style.fill = '#0d47a1'
      textEl.style.fontWeight = '600'
      textEl.style.fontSize = '13px'
    }
    g.style.cursor = 'pointer'
    g.style.pointerEvents = 'auto'
    g.onclick = (ev) => {
      ev.stopPropagation()
      if (hasPanned) return
      selectedSegmentId.value = segment.id
    }
  })

  // 1.5 大段落命名框：右上角齿轮 + 整框可点，用来修改名称
  try {
    const actors = Array.from(svg.querySelectorAll('rect.actor'))
    if (actors.length) {
      const ys = actors.map(r => parseFloat(r.getAttribute('y')))
      const minY = Math.min(...ys)
      const tops = actors
        .filter(r => Math.abs(parseFloat(r.getAttribute('y')) - minY) < 1)
        .sort((a, b) => parseFloat(a.getAttribute('x')) - parseFloat(b.getAttribute('x')))
      const ordered = sortedSections.value
      tops.forEach((rect, i) => {
        const sec = ordered[i]
        if (!sec) return
        // 游客只读：不显示齿轮，命名框也不绑定点击
        if (isGuest.value) return
        const rx = parseFloat(rect.getAttribute('x'))
        const rw = parseFloat(rect.getAttribute('width'))
        const ry = parseFloat(rect.getAttribute('y'))
        const rh = parseFloat(rect.getAttribute('height'))

        // 整个命名框可点：改名称
        rect.style.cursor = 'pointer'
        rect.onclick = (ev) => {
          ev.stopPropagation()
          if (hasPanned) return
          editSection(sec)
        }

        // 右上角淡蓝描边齿轮
        const cx = rx + rw - 11
        const cy = ry + 11
        const g = document.createElementNS('http://www.w3.org/2000/svg', 'g')
        g.setAttribute('class', 'overlay-elem section-gear')
        const circle = document.createElementNS('http://www.w3.org/2000/svg', 'circle')
        circle.setAttribute('cx', cx)
        circle.setAttribute('cy', cy)
        circle.setAttribute('r', '9')
        circle.setAttribute('fill', '#eff6ff')
        circle.setAttribute('stroke', '#38bdf8')
        circle.setAttribute('stroke-width', '1.2')
        const icon = document.createElementNS('http://www.w3.org/2000/svg', 'text')
        icon.setAttribute('x', cx)
        icon.setAttribute('y', cy + 4)
        icon.setAttribute('text-anchor', 'middle')
        icon.setAttribute('font-size', '11')
        icon.setAttribute('fill', '#0284c7')
        icon.textContent = '⚙'
        g.appendChild(circle)
        g.appendChild(icon)
        const hit = document.createElementNS('http://www.w3.org/2000/svg', 'circle')
        hit.setAttribute('cx', cx)
        hit.setAttribute('cy', cy)
        hit.setAttribute('r', '11')
        hit.setAttribute('fill', 'transparent')
        g.appendChild(hit)
        g.onclick = (ev) => {
          ev.stopPropagation()
          if (hasPanned) return
          editSection(sec)
        }
        svg.appendChild(g)
      })

      // 大段落之间：虚线 + 中间箭头，从左往右指向下一个
      let defs = svg.querySelector('defs')
      if (!defs) {
        defs = document.createElementNS('http://www.w3.org/2000/svg', 'defs')
        svg.insertBefore(defs, svg.firstChild)
      }
      if (!defs.querySelector('#sectionArrow')) {
        const marker = document.createElementNS('http://www.w3.org/2000/svg', 'marker')
        marker.setAttribute('id', 'sectionArrow')
        marker.setAttribute('viewBox', '0 0 10 10')
        marker.setAttribute('refX', '9')
        marker.setAttribute('refY', '5')
        marker.setAttribute('markerWidth', '6')
        marker.setAttribute('markerHeight', '6')
        marker.setAttribute('orient', 'auto')
        const tri = document.createElementNS('http://www.w3.org/2000/svg', 'path')
        tri.setAttribute('d', 'M 0 0 L 10 5 L 0 10 z')
        tri.setAttribute('fill', '#94a3b8')
        marker.appendChild(tri)
        defs.appendChild(marker)
      }
      for (let i = 0; i + 1 < tops.length; i++) {
        const a = tops[i]
        const b = tops[i + 1]
        const ay = parseFloat(a.getAttribute('y')) + parseFloat(a.getAttribute('height')) / 2
        const x1 = parseFloat(a.getAttribute('x')) + parseFloat(a.getAttribute('width')) + 5
        const x2 = parseFloat(b.getAttribute('x')) - 5
        if (x2 <= x1) continue
        const mid = x1 + (x2 - x1) * 0.55
        const seg1 = document.createElementNS('http://www.w3.org/2000/svg', 'line')
        seg1.setAttribute('x1', x1); seg1.setAttribute('y1', ay)
        seg1.setAttribute('x2', mid); seg1.setAttribute('y2', ay)
        seg1.setAttribute('stroke', '#94a3b8')
        seg1.setAttribute('stroke-width', '1.4')
        seg1.setAttribute('stroke-dasharray', '5 4')
        seg1.setAttribute('marker-end', 'url(#sectionArrow)')
        seg1.setAttribute('class', 'overlay-elem')
        svg.appendChild(seg1)
        const seg2 = document.createElementNS('http://www.w3.org/2000/svg', 'line')
        seg2.setAttribute('x1', mid); seg2.setAttribute('y1', ay)
        seg2.setAttribute('x2', x2); seg2.setAttribute('y2', ay)
        seg2.setAttribute('stroke', '#94a3b8')
        seg2.setAttribute('stroke-width', '1.4')
        seg2.setAttribute('stroke-dasharray', '5 4')
        seg2.setAttribute('class', 'overlay-elem')
        svg.appendChild(seg2)
      }

      // 大段落下方：半透明灰底 + 宋体小字显示结尾总结
      const by = actors.map(r => parseFloat(r.getAttribute('y')))
      const maxY = Math.max(...by)
      const bottoms = actors
        .filter(r => Math.abs(parseFloat(r.getAttribute('y')) - maxY) < 1)
        .sort((a, b) => parseFloat(a.getAttribute('x')) - parseFloat(b.getAttribute('x')))
      let extraHeight = 0
      bottoms.forEach((rect, i) => {
        const sec = ordered[i]
        if (!sec) return
        const text = (sec.ending || '').trim()
        if (!text) return
        const bx = parseFloat(rect.getAttribute('x'))
        const bw = parseFloat(rect.getAttribute('width'))
        const bh = parseFloat(rect.getAttribute('height'))
        const fontSize = 11
        const lineHeight = 15
        const cpl = Math.max(6, Math.floor((bw - 14) / fontSize))
        const lines = []
        for (let k = 0; k < text.length && lines.length < 5; k += cpl) {
          lines.push(text.slice(k, k + cpl))
        }
        if (text.length > cpl * 5) lines[4] = lines[4].slice(0, cpl - 1) + '…'
        const boxH = lines.length * lineHeight + 10
        const boxY = parseFloat(rect.getAttribute('y')) + bh + 10

        const box = document.createElementNS('http://www.w3.org/2000/svg', 'rect')
        box.setAttribute('x', bx)
        box.setAttribute('y', boxY)
        box.setAttribute('width', bw)
        box.setAttribute('height', boxH)
        box.setAttribute('rx', '6')
        box.setAttribute('fill', 'rgba(148,163,184,0.16)')
        box.setAttribute('stroke', 'rgba(148,163,184,0.4)')
        box.setAttribute('stroke-width', '1')
        box.setAttribute('class', 'overlay-elem')
        svg.appendChild(box)

        lines.forEach((line, li) => {
          const t = document.createElementNS('http://www.w3.org/2000/svg', 'text')
          t.setAttribute('x', bx + 7)
          t.setAttribute('y', boxY + 13 + li * lineHeight)
          t.setAttribute('font-family', 'SimSun, 宋体, "Songti SC", serif')
          t.setAttribute('font-size', String(fontSize))
          t.setAttribute('fill', '#475569')
          t.textContent = line
          t.setAttribute('class', 'overlay-elem')
          svg.appendChild(t)
        })
        extraHeight = Math.max(extraHeight, boxH + 16)
      })

      if (extraHeight > 0) {
        const vb = (svg.getAttribute('viewBox') || '').split(/\s+/).map(Number)
        if (vb.length === 4) {
          svg.setAttribute('viewBox', `${vb[0]} ${vb[1]} ${vb[2]} ${vb[3] + extraHeight}`)
        }
        const curH = parseFloat(svg.getAttribute('height')) || 0
        if (curH) {
          svg.setAttribute('height', String(curH + extraHeight))
          svg.style.height = (curH + extraHeight) + 'px'
        }
      }
    }
  } catch (e) {
    console.warn('section gear render failed', e)
  }

  // 2. 绘制地点框（按大段落分组，连续相同地点）
  const secs = [...sections.value].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
  secs.forEach((sec, si) => {
    const segs = [...(sec.segments || [])].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
    let run = []
    let runLoc = null
    let lastBoxMaxY = -Infinity  // 每个大段落独立计算，不跨大段落共享
    const flush = () => {
      if (run.length && runLoc != null && runLoc !== '__null__') {
        // 用时间线里自带的地点名称/颜色，游客拿不到 /world-view 也能正常画框
        const first = run[0]
        const color = first?.locationColor || '#94a3b8'
        // 直接从g元素计算位置，不依赖posMap
        const boxes = run.map(s => getPosFromG(s.id)).filter(Boolean)
        if (boxes.length) {
          const minX = Math.min(...boxes.map(b => b.x)) - 12
          let minY = Math.min(...boxes.map(b => b.y)) - 5
          const maxX = Math.max(...boxes.map(b => b.x + b.width)) + 12
          const maxY = Math.max(...boxes.map(b => b.y + b.height)) + 5
          // 确保与上一个地点框有最小间距，避免重叠
          const minGap = 8
          if (minY < lastBoxMaxY + minGap) {
            minY = lastBoxMaxY + minGap
          }
          lastBoxMaxY = maxY
          // 地点框背景
          const rect = document.createElementNS('http://www.w3.org/2000/svg', 'rect')
          rect.setAttribute('x', minX)
          rect.setAttribute('y', minY)
          rect.setAttribute('width', maxX - minX)
          rect.setAttribute('height', maxY - minY)
          rect.setAttribute('rx', '8')
          rect.setAttribute('fill', color)
          rect.setAttribute('fill-opacity', '0.12')
          rect.setAttribute('stroke', color)
          rect.setAttribute('stroke-width', '2')
          rect.classList.add('overlay-elem')
          svg.insertBefore(rect, svg.firstChild)
          // 地点名称
          const text = document.createElementNS('http://www.w3.org/2000/svg', 'text')
          text.setAttribute('x', minX + 8)
          text.setAttribute('y', minY + 16)
          text.setAttribute('fill', color)
          text.setAttribute('fill-opacity', '0.6')
          text.setAttribute('font-size', '12')
          text.setAttribute('font-style', 'italic')
          text.setAttribute('font-weight', '600')
          text.textContent = first?.locationName || '未知地点'
          text.classList.add('overlay-elem')
          svg.appendChild(text)
        }
      }
      run = []
    }
    segs.forEach(seg => {
      const locKey = seg.locationId == null ? '__null__' : String(seg.locationId)
      if (locKey !== runLoc) {
        flush()
        runLoc = locKey
      }
      run.push(seg)
    })
    flush()
  })

  // 4. 绘制关系线
  const rels = renderedRelations.value || []
  const colors = ['#e74c3c','#3498db','#2ecc71','#f39c12','#9b59b6','#1abc9c','#e67e22','#34495e']
  const sectionRelCount = {}
  rels.forEach((rel, idx) => {
    const from = posMap[rel.fromSegmentId]
    const to = posMap[rel.toSegmentId]
    if (!from || !to) return
    const color = colors[idx % colors.length]
    const fromSection = from.sectionIdx
    const toSection = to.sectionIdx
    const isCrossColumn = fromSection !== toSection
    let fromSide, toSide
    if (isCrossColumn) {
      fromSide = fromSection < toSection ? 'right' : 'left'
      toSide = fromSection < toSection ? 'left' : 'right'
    } else {
      const secKey = String(fromSection)
      sectionRelCount[secKey] = (sectionRelCount[secKey] || 0)
      const relIdx = sectionRelCount[secKey]++
      const side = relIdx % 2 === 0 ? 'left' : 'right'
      fromSide = side
      toSide = side
    }
    const dotOffset = 6 // 圆点距离片段边缘的距离
    const dotRadius = 4
    const fromX = fromSide === 'right' ? from.x + from.width + dotOffset : from.x - dotOffset
    const fromY = from.centerY
    const toX = toSide === 'right' ? to.x + to.width + dotOffset : to.x - dotOffset
    const toY = to.centerY
    let offset = 0
    if (!isCrossColumn) {
      const secKey = String(fromSection)
      const relIdx = (sectionRelCount[secKey] || 1) - 1
      const offsetAmount = 30 + Math.floor(relIdx / 2) * 4
      offset = fromSide === 'left' ? -offsetAmount : offsetAmount
    }
    const midX = isCrossColumn ? (fromX + toX) / 2 : fromX + offset
    const path = document.createElementNS('http://www.w3.org/2000/svg', 'path')
    const d = `M ${fromX} ${fromY} L ${midX} ${fromY} L ${midX} ${toY} L ${toX} ${toY}`
    path.setAttribute('d', d)
    path.setAttribute('stroke', color)
    path.setAttribute('stroke-width', '2.5')
    path.setAttribute('fill', 'none')
    path.style.cursor = 'pointer'
    path.classList.add('overlay-elem')
    path.onclick = (ev) => { ev.stopPropagation(); openRelationDialog(rel) }
    svg.appendChild(path)
    // 起始点圆点
    const fromDot = document.createElementNS('http://www.w3.org/2000/svg', 'circle')
    fromDot.setAttribute('cx', fromX)
    fromDot.setAttribute('cy', fromY)
    fromDot.setAttribute('r', dotRadius)
    fromDot.setAttribute('fill', color)
    fromDot.setAttribute('stroke', '#fff')
    fromDot.setAttribute('stroke-width', '1.5')
    fromDot.style.cursor = 'pointer'
    fromDot.classList.add('overlay-elem')
    fromDot.onclick = (ev) => { ev.stopPropagation(); openRelationDialog(rel) }
    svg.appendChild(fromDot)
    // 结束点圆点
    const toDot = document.createElementNS('http://www.w3.org/2000/svg', 'circle')
    toDot.setAttribute('cx', toX)
    toDot.setAttribute('cy', toY)
    toDot.setAttribute('r', dotRadius)
    toDot.setAttribute('fill', color)
    toDot.setAttribute('stroke', '#fff')
    toDot.setAttribute('stroke-width', '1.5')
    toDot.style.cursor = 'pointer'
    toDot.classList.add('overlay-elem')
    toDot.onclick = (ev) => { ev.stopPropagation(); openRelationDialog(rel) }
    svg.appendChild(toDot)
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
const todoRows = ref([])
const guestRows = ref([])
const expandSuggestions = ref(false)

const todoPending = computed(() =>
  todoRows.value.reduce((sum, r) => sum + (r.pending || 0), 0))

const todoCount = computed(() => (isGuest.value ? guestRows.value.length : todoPending.value))


async function loadTodo() {
  if (!currentPartId.value) { todoRows.value = []; guestRows.value = []; return }
  try {
    if (isGuest.value) {
      guestRows.value = await http.get('/suggestion/list', {
        params: { partId: currentPartId.value }
      }) || []
      todoRows.value = []
    } else {
      todoRows.value = await http.get('/suggestion/summary', {
        params: { partId: currentPartId.value }
      }) || []
    }
  } catch (e) {
    todoRows.value = []
    guestRows.value = []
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
  // 找到当前片段所属的大段落
  let targetSec = null
  let targetSeg = null
  for (const sec of sections.value) {
    const seg = (sec.segments || []).find(s => s.id === segmentId)
    if (seg) { targetSec = sec; targetSeg = seg; break }
  }
  if (!targetSec || !targetSeg) return
  // 获取该大段落的所有片段，按orderNum排序
  const segs = [...(targetSec.segments || [])].sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
  const idx = segs.findIndex(s => s.id === segmentId)
  const targetIdx = idx + direction
  if (targetIdx < 0 || targetIdx >= segs.length) return
  // 交换orderNum
  const temp = segs[idx].orderNum
  segs[idx].orderNum = segs[targetIdx].orderNum
  segs[targetIdx].orderNum = temp
  // 只发送必要字段保存
  await http.put(`/novel/segment/${segs[idx].id}`, {
    id: segs[idx].id, sectionId: segs[idx].sectionId, title: segs[idx].title,
    description: segs[idx].description, backgroundStory: segs[idx].backgroundStory,
    locationId: segs[idx].locationId, orderNum: segs[idx].orderNum
  })
  await http.put(`/novel/segment/${segs[targetIdx].id}`, {
    id: segs[targetIdx].id, sectionId: segs[targetIdx].sectionId, title: segs[targetIdx].title,
    description: segs[targetIdx].description, backgroundStory: segs[targetIdx].backgroundStory,
    locationId: segs[targetIdx].locationId, orderNum: segs[targetIdx].orderNum
  })
  ElMessage.success('排序已调整')
  await refreshTimelineData()
  // 强制刷新右侧面板：先设为null再设回，触发watch重新加载
  selectedSegmentId.value = null
  await nextTick()
  selectedSegmentId.value = segmentId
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
  } else {
    relForm.id = null
    relForm.fromSegmentId = null
    relForm.toSegmentId = null
    relForm.description = ''
  }
  relDialogVisible.value = true
}
async function saveRelation() {
  if (!relForm.fromSegmentId || !relForm.toSegmentId) {
    ElMessage.warning('请选择从/到片段')
    return
  }
  if (relForm.id) {
    await http.put(`/segment/relation/${relForm.id}`, { description: relForm.description })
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
